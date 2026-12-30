package dev.sapphirelogic.resonance.tools.power;

import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MachineModule;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import team.reborn.energy.api.EnergyStorage;

/** 机电转换器共用接线约定，机型自己决定传动方式与工作规则 */
public abstract class PowerModule extends MachineModule {
    private final AxleBlock.Coupling bearing;

    /** 保存机型的轴承类型和创造栏位置 */
    protected PowerModule(String id, String chinese, String english, int order, AxleBlock.Coupling bearing) {
        super(id, chinese, english, order);
        this.bearing = bearing;
    }

    /** 铜接口在后面，左右接轴，顶面控制，正面输出状态 */
    @Override
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new PowerHousing(this, properties, bearing);
    }

    /** 第三方线缆直接用 Team Reborn 的标准查询发现机身的储能口 */
    @Override
    public void bind() {
        super.bind();
        EnergyStorage.SIDED.registerForBlockEntity(this::findPort, type());
    }

    /** 查询轴承、灯面或无方向时不暴露电网接口 */
    private EnergyStorage findPort(MachineEntity machine, Direction side) {
        if (machine instanceof PowerUnit unit && side == unit.front().getOpposite()) {
            return unit.buffer().socket();
        }
        return null;
    }
}
