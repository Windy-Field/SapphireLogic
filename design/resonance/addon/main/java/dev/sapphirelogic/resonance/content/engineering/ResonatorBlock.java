package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 正面留给取料口，上下面留给漏斗，蓝晶线只连接左右两枚触点 */
public final class ResonatorBlock extends MachineBlock {
    /** 使用同一模块注册机身和库存 */
    ResonatorBlock(CrystalResonator module, BlockBehaviour.Properties properties) {
        super(module, properties);
    }

    /** 两侧触点与正面垂直，旋转机身时一起改变朝向 */
    @Override
    public boolean connects(BlockState state, Direction side) {
        Direction front = state.getValue(FRONT);
        return side.getAxis() == front.getClockWise().getAxis();
    }
}
