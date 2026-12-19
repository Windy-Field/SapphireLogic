package dev.sapphirelogic.tools.logic;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 让不同运算的逻辑门共用同一种有朝向的薄板 */
public final class GateFactory implements PlacedBlockFactory {
    private final GateLogic logic;

    /** 保存这个门使用的运算 */
    public GateFactory(GateLogic logic) {
        this.logic = logic;
    }

    /** 复用方块清单给出的属性 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        return new GateBlock(properties, logic);
    }
}
