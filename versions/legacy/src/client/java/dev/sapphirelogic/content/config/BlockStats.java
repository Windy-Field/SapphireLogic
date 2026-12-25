package dev.sapphirelogic.content.config;

import dev.sapphirelogic.tools.config.TooltipFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** 只在方块物品上显示放置后的基础属性 */
public final class BlockStats implements TooltipFeature {
    /** 返回方块属性开关的配置键 */
    @Override
    public String key() {
        return "block_stats";
    }

    /** 默认不追加硬度等数据，玩家可以在配置页主动开启 */
    @Override
    public boolean defaultEnabled() {
        return false;
    }

    /** 显示默认状态的硬度、爆炸抗性和亮度，不改变服务端属性 */
    @Override
    public void append(ItemStack stack, ResourceLocation id, List<Component> lines) {
        if (!(stack.getItem() instanceof BlockItem)) {
            return;
        }
        BlockItem blockItem = (BlockItem) stack.getItem();
        Block block = blockItem.getBlock();
        float hardness = block.defaultDestroyTime();
        float resistance = block.getExplosionResistance();
        int light = block.defaultBlockState().getLightEmission();
        Component line = Component.translatable("sapphirelogic.info.block", hardness, resistance, light);
        lines.add(line.copy().withStyle(ChatFormatting.GRAY));
    }
}
