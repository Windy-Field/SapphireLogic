package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.progress.CircuitProgress;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/** 对准盖板铺第二层粉线，拆线时每次只取走最上面一层 */
public final class WireLayers implements UseBlockCallback, PlayerBlockBreakEvents.Before {
    private static final float PLACE_VOLUME = 0.65F;
    private static final float PLACE_PITCH = 1.35F;
    private static final List<BiPredicate<ServerLevel, BlockPos>> limits = new ArrayList<>();

    /** 安装、铺粉和逐层拆卸共用同一个事件入口，一次点击只处理一层 */
    static void initialize() {
        WireLayers controls = new WireLayers();
        UseBlockCallback.EVENT.register(controls);
        PlayerBlockBreakEvents.BEFORE.register(controls);
    }

    /** 固定接线的场地可以同时禁止加装和拆走交叉线的上层 */
    public static void addPlacementRule(BiPredicate<ServerLevel, BlockPos> rule) {
        limits.add(rule);
    }

    /** 按裸线、盖板和叠线的顺序判断本次动作，客户端只判断点击是否有效 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        boolean crossing = state.getBlock() instanceof CrossingBlock;
        if (!crossing && !(state.getBlock() instanceof SapphireWireBlock)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        boolean covered = WireCover.present(state);
        boolean install = !covered && WireCover.matches(held);
        boolean remove = covered && held.isEmpty() && player.isShiftKeyDown();
        CrossingBlock.Surface material = surface(state, held);
        boolean powder = material != CrossingBlock.Surface.EMPTY;
        boolean addWire = covered && powder && hit.getDirection() == Direction.UP;
        if (!install && !remove && !addWire) {
            return InteractionResult.PASS;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (addWire && !canStack(level, pos, state)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (addWire) {
            return place(server, player, held, hit, state, material);
        }
        if (crossing) {
            return take(server, player, pos, state, true);
        }
        boolean changed;
        if (install) {
            changed = WireCover.install(server, pos, state, player, held);
        } else {
            changed = WireCover.remove(server, pos, player, true);
        }
        if (changed) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    /** 左键只拣起上层粉末，下一次取下盖板，原方块的掉落表交给失去支撑等整体破坏使用 */
    @Override
    public boolean beforeBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
        if (!(level instanceof ServerLevel server) || !(state.getBlock() instanceof CrossingBlock)) {
            return true;
        }
        if (player.mayBuild() && !player.isSpectator() && server.mayInteract(player, pos)) {
            take(server, player, pos, state, false);
        }
        return false;
    }

    /** 蓝晶粉沿用原方块的物品，红石层只接受原版红石粉 */
    private CrossingBlock.Surface surface(BlockState state, ItemStack held) {
        if (held.is(Items.REDSTONE)) {
            return CrossingBlock.Surface.REDSTONE;
        }
        if (!held.isEmpty() && held.is(state.getBlock().asItem())) {
            return CrossingBlock.Surface.SAPPHIRE;
        }
        return CrossingBlock.Surface.EMPTY;
    }

    /** 方块替换成功后才消耗手中的粉线，切换布局时重新检查旧线和新线 */
    private InteractionResult place(ServerLevel level, Player player, ItemStack held, BlockHitResult hit,
                                    BlockState state, CrossingBlock.Surface top) {
        BlockPos pos = hit.getBlockPos();
        if (!mayChangeCrossing(level, pos)) {
            return InteractionResult.FAIL;
        }
        WireRoute lower = WireRoute.chooseLower(player, hit, state);
        BlockState stack = CrossingBlock.state(lower, top);
        if (!level.setBlock(pos, stack, Block.UPDATE_ALL)) {
            return InteractionResult.FAIL;
        }
        WireNetwork.updateAround(level, pos);
        CircuitProgress.award(player, "crossing");
        if (!player.isCreative()) {
            held.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, PLACE_VOLUME, PLACE_PITCH);
        return InteractionResult.SUCCESS;
    }

    /** 拆过上层的交叉点可以重铺。普通盖板必须在平地，避免截断爬坡线 */
    private boolean canStack(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CrossingBlock) {
            return state.getValue(CrossingBlock.TOP) == CrossingBlock.Surface.EMPTY;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos other = WireLayout.wireNeighbor(level, pos, side);
            if (other != null && other.getY() != pos.getY()) {
                return false;
            }
        }
        return true;
    }

    /** 原场地的检修规则同时适用于左键拆线和右键取线 */
    private boolean mayChangeCrossing(ServerLevel level, BlockPos pos) {
        for (var rule : limits) {
            if (!rule.test(level, pos)) {
                return false;
            }
        }
        return true;
    }

    /** 上层取走后保留下层的两个端口，拆掉盖板才恢复普通粉线的自动连接 */
    private InteractionResult take(ServerLevel level, Player player, BlockPos pos, BlockState state,
                                   boolean collect) {
        if (!mayChangeCrossing(level, pos)) {
            return InteractionResult.FAIL;
        }
        CrossingBlock.Surface top = state.getValue(CrossingBlock.TOP);
        BlockState next;
        ItemStack returned;
        if (top == CrossingBlock.Surface.EMPTY) {
            CrossingBlock crossing = (CrossingBlock) state.getBlock();
            next = crossing.uncovered(level, pos);
            returned = WireCover.item();
        } else {
            next = state.setValue(CrossingBlock.TOP, CrossingBlock.Surface.EMPTY);
            next = next.setValue(CrossingBlock.POWER, 0);
            if (top == CrossingBlock.Surface.REDSTONE) {
                returned = new ItemStack(Items.REDSTONE);
            } else {
                returned = new ItemStack(state.getBlock().asItem());
            }
        }
        if (!level.setBlock(pos, next, Block.UPDATE_ALL)) {
            return InteractionResult.FAIL;
        }
        WireNetwork.updateAround(level, pos);
        WireCover.removed(level, pos, player, returned, collect);
        return InteractionResult.SUCCESS;
    }
}
