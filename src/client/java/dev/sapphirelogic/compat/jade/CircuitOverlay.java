package dev.sapphirelogic.compat.jade;

import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.content.machine.ReaderBlock;
import dev.sapphirelogic.tools.converter.ConverterBlock;
import dev.sapphirelogic.tools.converter.SignalBits;
import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.CrystalClock;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.SignalTable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;

/** 用各个器件自己的同步属性显示数据，不把红石和蓝晶信号接通 */
public final class CircuitOverlay implements IWailaPlugin {
    private static final String PREFIX = "sapphirelogic.jade.";

    /** 每种器件都可在 Jade 选项中单独关闭 */
    @Override
    public void registerClient(IWailaClientRegistration registry) {
        registry.registerBlockComponent(new BlockReadout("memory", this::memory), MemoryBoard.class);
        registry.registerBlockComponent(new BlockReadout("clock", this::clock), CrystalClock.class);
        registry.registerBlockComponent(new BlockReadout("delay", DelayBody::status), DelayBody.class);
        registry.registerBlockComponent(new BlockReadout("wire", this::signal), SapphireWireBlock.class);
        registry.registerBlockComponent(new BlockReadout("crossing", this::crossing), CrossingBlock.class);
        registry.registerBlockComponent(new BlockReadout("gate", this::signal), GateBlock.class);
        registry.registerBlockComponent(new BlockReadout("reader", this::reader), ReaderBlock.class);
        registry.registerBlockComponent(new BlockReadout("converter", this::converter), ConverterBlock.class);
    }

    /** 提示当前位的值、最近一次采样的时钟和能接线的位置 */
    private Component memory(BlockState state) {
        boolean left = state.getValue(MemoryBoard.LEFT);
        boolean right = state.getValue(MemoryBoard.RIGHT);
        String role = "single";
        if (left && right) {
            role = "middle";
        } else if (right) {
            role = "clock_pin";
        } else if (left) {
            role = "reset_pin";
        }
        Component pin = Component.translatable(PREFIX + role);
        String stored = SignalTable.bit(state.getValue(MemoryBoard.OUTPUT));
        String clock = SignalTable.bit(state.getValue(MemoryBoard.CLOCKED));
        return Component.translatable(PREFIX + "memory", stored, clock, pin);
    }

    /** 时钟与空手右键共用显示周期和频率的方法 */
    private Component clock(BlockState state) {
        CrystalClock oscillator = (CrystalClock) state.getBlock();
        return oscillator.status(state);
    }

    /** 分开读出两层的通断，红石层保留完整的十六档强度 */
    private Component crossing(BlockState state) {
        String lower = SignalTable.bit(state.getValue(SapphireWireBlock.POWERED));
        var surface = state.getValue(CrossingBlock.TOP);
        String upper = "–";
        if (surface == CrossingBlock.Surface.REDSTONE) {
            upper = Integer.toString(state.getValue(CrossingBlock.POWER));
        } else if (surface == CrossingBlock.Surface.SAPPHIRE) {
            upper = SignalTable.bit(CrossingBlock.exposed(state));
        }
        return Component.translatable(PREFIX + "crossing", lower, upper);
    }

    /** 粉线和逻辑门的输出都由一位电平表示 */
    private Component signal(BlockState state) {
        String value = SignalTable.bit(state.getValue(BlockStateProperties.POWERED));
        return Component.translatable(PREFIX + "signal", value);
    }

    /** 读头编号从一开始，空机不显示并不存在的第一拍 */
    private Component reader(BlockState state) {
        if (!state.getValue(ReaderBlock.LOADED)) {
            return Component.translatable(PREFIX + "no_tape");
        }
        int beat = state.getValue(ReaderBlock.HEAD) + 1;
        String value = SignalTable.bit(state.getValue(BlockStateProperties.POWERED));
        return Component.translatable(PREFIX + "reader", beat, value);
    }

    /** 四位强度按高位在前排列，便于对照编译码器的位权 */
    private Component converter(BlockState state) {
        int value = state.getValue(BlockStateProperties.POWER);
        StringBuilder bits = new StringBuilder();
        for (int weight = Integer.highestOneBit(SignalBits.MAX); weight > 0; weight = weight / 2) {
            bits.append(SignalTable.bit(SignalBits.active(value, weight)));
        }
        return Component.translatable(PREFIX + "converter", value, bits.toString());
    }
}
