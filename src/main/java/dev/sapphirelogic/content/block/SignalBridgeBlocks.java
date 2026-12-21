package dev.sapphirelogic.content.block;

import dev.sapphirelogic.content.converter.SignalBridge;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;

/** 在比较器旁边展示单比特红蓝转换器 */
public final class SignalBridgeBlocks implements BlockModule {
    public static final String ID = "signal_bridge";

    /** 为薄板配置物品说明和放置行为 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition bridge = blocks.add(ID + ".png", "红蓝转换器", "Signal Bridge");
        bridge.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:comparator");
        bridge.item.lore("前接蓝晶，后接红石，右键换向", "Sapphire in front, redstone behind. Use to reverse.");
        bridge.item.lore("红石 1～15 转为 1，蓝晶 1 转为 15", "Redstone 1–15 becomes 1. Sapphire 1 becomes 15.");
        bridge.strength(0.2F, 0.5F);
        bridge.noOcclusion();
        bridge.noRedstoneConduction();
        bridge.breaksWhenPushed();
        bridge.createWith(new SignalBridge.Factory());
    }
}
