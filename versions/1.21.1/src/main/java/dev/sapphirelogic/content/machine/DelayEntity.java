package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.signal.DelayLine;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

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
        return FabricBlockEntityTypeBuilder.create(DelayEntity::new, block).build();
    }

    /** 保存移位到一半的脉冲 */
    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        output.putInt(SAMPLES, line.saved());
    }

    /** 重进世界时从原来的位置继续输出 */
    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        int delay = getBlockState().getValue(DelayBody.DELAY);
        line.restore(input.getInt(SAMPLES), delay);
    }
}
