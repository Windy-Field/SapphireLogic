package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 以钟庭入口为参照，独立读取四座台子。测试只按现场的按钮，不直接调用巨像的存招逻辑 */
final class ClockProbe {
    private final Expedition court;
    private final FieldVisit visit;
    private final Rotation turn;
    private final BlockPos key;
    private final BlockPos memory;
    private final BlockPos indicator;
    private final BlockPos output;

    /** 图纸上西南角的按钮朝里，其他三座按九十度的间隔旋转 */
    ClockProbe(Expedition court, Rotation turn) {
        this.court = court;
        this.visit = court.visit;
        this.turn = turn;
        key = position(-6, 9);
        memory = position(-9, 9);
        indicator = position(-8, 7);
        output = position(-9, 10);
    }

    /** 按世界里的真实结构检查朝向、支撑和盖板 */
    void check() {
        var state = visit.level.getBlockState(memory);
        Direction expected = court.turn.rotate(turn.rotate(Direction.SOUTH));
        visit.expect(state.getBlock() instanceof MemoryBoard && state.getValue(MemoryBoard.FRONT) == expected,
                "存储单元朝向异常 " + state);
        visit.expect(visit.level.getBlockState(key).getBlock() instanceof SapphireButton, "按钮丢失 " + key);
        for (int column = -11; column <= -7; column = column + 1) {
            if (column != -9) {
                var wire = visit.level.getBlockState(position(column, 9));
                visit.expect(wire.getBlock() instanceof SapphireWireBlock && wire.getValue(SapphireWireBlock.COVERED),
                        "控制线缺少盖板 " + wire);
            }
        }
        visit.expect(!lit(output) && !lit(indicator), "休眠时台上的灯没有熄灭 " + memory);
    }

    /** 非门点亮的灯告诉玩家当前可以在哪个角落存招 */
    boolean ready() {
        return lit(indicator);
    }

    /** 存下的信号必须同时出现在 Q 和实际的输出灯上 */
    boolean stored() {
        return visit.level.getBlockState(memory).getValue(MemoryBoard.OUTPUT) && lit(output);
    }

    /** 按钮弹起后，存储单元应继续保持到第四拍 */
    boolean pressed() {
        return visit.level.getBlockState(key).getValue(BlockStateProperties.POWERED);
    }

    /** 站到按钮内侧，从上方空手按下金座上的蓝晶按钮 */
    void press() {
        BlockPos spot = new BlockPos(-5, 2, 10).rotate(turn);
        BlockPos target = new BlockPos(-7, 2, 9).rotate(turn);
        court.view(spot.getX(), 2, spot.getZ(), target.getX(), 2, target.getZ());
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Vec3 point = Vec3.atBottomCenterOf(key).add(0, 0.125, 0);
        var hit = new BlockHitResult(point, Direction.UP, key, false);
        var result = player.gameMode.useItemOn(player, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        visit.expect(result.consumesAction() && pressed(), "无法按下按钮 " + key);
    }

    /** 人为提前复位一次，区分真正读取 Q 和只记住点击次数的做法 */
    void cancel() {
        var pos = position(-12, 9);
        var state = visit.level.getBlockState(pos);
        var lever = (LeverBlock) state.getBlock();
        lever.pull(state, visit.level, pos, null);
    }

    /** 输出灯和准备灯都必须是蓝晶灯 */
    private boolean lit(BlockPos pos) {
        var state = visit.level.getBlockState(pos);
        return state.getBlock() instanceof SapphireLamp && state.getValue(BlockStateProperties.LIT);
    }

    /** 先从西南角换到指定角，再按整座钟庭的实际朝向换算坐标 */
    private BlockPos position(int x, int z) {
        BlockPos local = new BlockPos(x, 2, z).rotate(turn);
        return court.at(local.getX(), 2, local.getZ());
    }
}
