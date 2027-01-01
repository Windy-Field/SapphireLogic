package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 原版展示实体的方块类型由私有方法更新，钟盘停摆时需要切换表针材质 */
@Mixin(Display.BlockDisplay.class)
public interface ClockHandAccess {
    /** 通过原版同步字段把新的表针颜色送到客户端 */
    @Invoker("setBlockState")
    void sapphirelogicBlock(BlockState state);
}
