package dev.sapphirelogic.tools.item;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 让已有物品指定放置后的方块，背包名称、贴图和属性仍由物品模块设置 */
public interface PlacedBlockFactory {
    /** 根据已经填好注册 ID 的属性创建方块，注册交给公共工具完成 */
    Block create(BlockBehaviour.Properties properties);
}
