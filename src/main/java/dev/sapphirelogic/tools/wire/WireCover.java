package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 管理盖板本身的厚度和材料，铺上层粉线时仍使用同一块板面 */
public final class WireCover {
    // 模型坐标每格分成十六份，实体移动则以完整的方块为单位
    static final int THICKNESS = 2;
    public static final double HEIGHT = THICKNESS / 16.0;
    static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, THICKNESS, 16);
    private static final String ITEM = "sapphirelogic:insulating_cover";
    private static final float VOLUME = 0.6F;
    private static final float PITCH = 1.25F;
    private static final int FRAGMENT_COUNT = 16;
    private static final double SPREAD = 0.2;
    private static final double SPEED = 0.08;

    /** 刚装好的盖板和拆过上层粉的交叉点都可以中键选取 */
    static boolean present(BlockState state) {
        return state.getBlock() instanceof CrossingBlock || state.getValue(SapphireWireBlock.COVERED);
    }

    /** 只在玩家拿着盖板时接管裸线上的右键，其他物品保留自己的用法 */
    static boolean matches(ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        return ITEM.equals(BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
    }

    /** 安装时只增高碰撞箱，已有的四个接头和电平保持不变 */
    static boolean install(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack held) {
        BlockState updated = state.setValue(SapphireWireBlock.COVERED, true);
        // 原地铺板时把站在线上的生物抬到板面，避免脚陷进碰撞箱
        Block.pushEntitiesUp(state, updated, level, pos);
        if (!level.setBlock(pos, updated, Block.UPDATE_CLIENTS)) {
            return false;
        }
        if (!player.isCreative()) {
            held.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, VOLUME, PITCH);
        return true;
    }

    /** 普通粉线空手拆盖和锻场敲盖共用这一步，失败时不掉物品也不播放碎屑 */
    public static boolean remove(ServerLevel level, BlockPos pos, Player player, boolean collect) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SapphireWireBlock) || !state.getValue(SapphireWireBlock.COVERED)) {
            return false;
        }
        BlockState wire = state.setValue(SapphireWireBlock.COVERED, false);
        if (!level.setBlock(pos, wire, Block.UPDATE_CLIENTS)) {
            return false;
        }
        removed(level, pos, player, item(), collect);
        return true;
    }

    /** 交叉线和普通粉线应当返还同一件盖板 */
    static ItemStack item() {
        return WorkbenchMenu.stack(ITEM, 1);
    }

    /** 只让取下的材料在板面碎开。客户端不必先把整格删掉，旁观者也能看到同一层碎屑 */
    static void removed(ServerLevel level, BlockPos pos, Player player, ItemStack stack, boolean collect) {
        double top = pos.getY() + HEIGHT + 0.05;
        level.sendParticles(WirePlatform.fragments(stack), pos.getX() + 0.5, top, pos.getZ() + 0.5,
                FRAGMENT_COUNT, SPREAD, 0.03, SPREAD, SPEED);
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, VOLUME, PITCH);
        // 放进背包可能清空物品栈，先用它确定碎屑材质，再处理返还
        if (player.isCreative()) {
            return;
        }
        if (!collect || !player.getInventory().add(stack)) {
            Block.popResource(level, pos, stack);
        }
    }
}
