package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.signal.SapphireSource;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireCover;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** 只限制锻场内的玩家改建，结构生成、原版时钟和导线本身的电平更新不受影响 */
public final class ForgeGuard implements ChallengeEdits.Rule {
    /** 破坏和面板按键共用同一个结构边界 */
    public static void register() {
        ChallengeEdits.add(new ForgeGuard());
    }

    /** 锻场保护的单层线路按格计数，叠线会绕过中央门电路和放线额度 */
    @Override
    public boolean canStack(ServerLevel level, BlockPos pos) {
        return ForgeArea.find(level, pos) == null;
    }

    /** 先允许单独揭盖，再按图纸保护原装线。玩家铺的粉和检修位的门仍能在断电后收回 */
    @Override
    public boolean beforeBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
        if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer user)) {
            return true;
        }
        ForgeArea forge = ForgeArea.find(level, pos);
        if (forge == null) {
            return true;
        }
        if (player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return false;
        }
        if (forge.physicalTimer && !forge.insideFloor(pos)) {
            return ChallengeEdits.reject(level, user, pos);
        }
        if (state.getBlock() instanceof SapphireWireBlock && state.getValue(SapphireWireBlock.COVERED)) {
            WireCover.remove(level, pos, player, false);
            return ChallengeEdits.reject(level, user, pos);
        }
        if (state.getBlock() instanceof SapphireWireBlock && forge.originalWire(pos)) {
            return ChallengeEdits.reject(level, user, pos);
        }
        if (!editable(forge, pos, state)) {
            return ChallengeEdits.reject(level, user, pos);
        }
        if (live(level, pos)) {
            return ChallengeEdits.reject(level, user, pos);
        }
        if (state.getBlock() instanceof SapphireWireBlock) {
            var count = forge.count();
            if (count == null || !count.allowsChange(-1)) {
                return ChallengeEdits.reject(level, user, pos);
            }
        }
        return true;
    }

    /** 先检查机柜与线路，再由按钮和存储单元驱动实际的门电路 */
    @Override
    public InteractionResult inspect(ServerLevel level, ServerPlayer player, BlockHitResult hit, ItemStack held) {
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SapphireButton)) {
            // 地面可以揭盖，机柜的端头和地下计时板不能被旋转或拆线
            ForgeArea area = ForgeArea.find(level, pos);
            if (area != null && area.physicalTimer
                    && (state.getBlock() instanceof SignalPost || pos.getY() < area.center.getY() - 1)) {
                ChallengeEdits.reject(level, player, pos);
                return InteractionResult.FAIL;
            }
            return null;
        }
        if (state.getValue(BlockStateProperties.POWERED)) {
            return null;
        }
        if (player.isShiftKeyDown() && !held.isEmpty()) {
            return null;
        }
        ForgePanels panels = ForgePanels.find(level, pos);
        if (panels == null) {
            return null;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos) || !panels.select(pos)) {
            ChallengeEdits.reject(level, player, pos);
            return InteractionResult.FAIL;
        }
        return null;
    }

    /** 只有检修区能补粉和换门，按当前方块数核对余量 */
    @Override
    public boolean canPlace(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, BlockState next) {
        ForgeArea forge = ForgeArea.find(level, pos);
        if (forge == null) {
            return true;
        }
        if (!before.isAir() || !editable(forge, pos, next)) {
            return ChallengeEdits.reject(level, player, pos);
        }
        if (live(level, pos) || next.getValue(BlockStateProperties.POWERED)) {
            return ChallengeEdits.reject(level, player, pos);
        }
        if (next.getBlock() instanceof SapphireWireBlock) {
            if (forge.joinsLanes(pos)) {
                return ChallengeEdits.reject(level, player, pos);
            }
            // 新增的粉线不能绕过与门直接接上恒定电源
            for (Direction side : Direction.values()) {
                if (level.getBlockState(pos.relative(side)).getBlock() instanceof SapphireSource) {
                    return ChallengeEdits.reject(level, player, pos);
                }
            }
            int limit = forge.limit();
            var count = forge.count();
            if (count == null || count.total >= limit) {
                return ChallengeEdits.reject(level, player, pos);
            }
            if (!count.allowsChange(1)) {
                return ChallengeEdits.reject(level, player, pos);
            }
        }
        return true;
    }

    /** 灯路的与门使用专用插槽，不允许拿粉线填住门位 */
    private static boolean editable(ForgeArea forge, BlockPos pos, BlockState state) {
        if (forge.socket(pos)) {
            return state.getBlock() instanceof GateBlock;
        }
        return state.getBlock() instanceof SapphireWireBlock && forge.serviceWire(pos);
    }

    /** 只判断本段和它紧挨的导线，其他两路通电不妨碍修理 */
    private static boolean live(ServerLevel level, BlockPos pos) {
        var block = level.getBlockState(pos);
        if (block.hasProperty(BlockStateProperties.POWERED) && block.getValue(BlockStateProperties.POWERED)) {
            return true;
        }
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (!SapphireSignal.loaded(level, neighbor)) {
                return true;
            }
            var state = level.getBlockState(neighbor);
            if (state.getBlock() instanceof SapphireWireBlock || state.getBlock() instanceof GateBlock
                    || state.getBlock() instanceof MemoryBoard) {
                if (state.getValue(BlockStateProperties.POWERED)) {
                    return true;
                }
            }
        }
        return false;
    }
}
