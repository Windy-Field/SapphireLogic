package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.signal.DelayLine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Set;

/** 随区块保存尚未送到前端的信号，下一次预约由游戏一起保存 */
final class DelayEntity extends BlockEntity {
    private static final String SAMPLES = "samples";
    final DelayLine line = new DelayLine();

    /** 一格延时器只保留自己背面送来的输入 */
    DelayEntity(BlockPos pos, BlockState state) {
        super(DelayBody.type, pos, state);
    }

    /** 只允许在延时器方块上加载这份记录 */
    static BlockEntityType<DelayEntity> createType(DelayBlock block) {
        return new BlockEntityType<>(DelayEntity::new, Set.of(block));
    }

    /** 保存移位到一半的脉冲 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(SAMPLES, line.saved());
    }

    /** 重进世界时从原来的位置继续输出 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int delay = getBlockState().getValue(DelayBody.DELAY);
        line.restore(input.getIntOr(SAMPLES, 0), delay);
    }
}
