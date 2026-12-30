package dev.sapphirelogic.resonance.tools.viewer;

import dev.sapphirelogic.compat.jade.BlockReadout;
import dev.sapphirelogic.resonance.content.engineering.ResonatorBlock;
import dev.sapphirelogic.resonance.content.engineering.ResonatorUnit;
import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;

/** 谐振界提供自己的机器提示，不在基础版查找附加模组方块 */
public final class WorkshopOverlay implements IWailaPlugin {
    private static final String PREFIX = "works.sapphirelogic_resonance.";

    /** 动力装置和谐振器都只读取现有的外观状态 */
    @Override
    public void registerClient(IWailaClientRegistration registry) {
        registry.registerBlockComponent(new BlockReadout("drive", this::drive), AxleBlock.class);
        registry.registerBlockComponent(new BlockReadout("resonator", this::crystal), ResonatorBlock.class);
    }

    /** 说明当前传动方向，缺少结构时优先显示原因 */
    private Component drive(BlockState state) {
        int stage = state.getValue(MachineBlock.STAGE);
        if (stage == MachineBlock.INCOMPLETE) {
            return Component.translatable(PREFIX + "incomplete");
        }
        if (stage == MachineBlock.IDLE) {
            return Component.translatable(PREFIX + "idle");
        }
        if (stage == MachineBlock.BACKWARD) {
            return Component.translatable(PREFIX + "reverse");
        }
        return Component.translatable(PREFIX + "forward");
    }

    /** 区分已经对拍、正在接收和等待下一次亮起 */
    private Component crystal(BlockState state) {
        int stage = state.getValue(MachineBlock.STAGE);
        if (stage == ResonatorUnit.MATCHED) {
            return Component.translatable(PREFIX + "matched");
        }
        if (stage == ResonatorUnit.RECEIVING) {
            return Component.translatable(PREFIX + "receiving");
        }
        return Component.translatable(PREFIX + "waiting");
    }
}
