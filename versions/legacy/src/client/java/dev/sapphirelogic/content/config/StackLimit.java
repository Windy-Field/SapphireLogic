package dev.sapphirelogic.content.config;

import dev.sapphirelogic.tools.config.TooltipFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 显示手中物品在一个背包格里能放多少个 */
public final class StackLimit implements TooltipFeature {
    /** 保存配置时使用的键 */
    @Override
    public String key() {
        return "stack_limit";
    }

    /** 默认不追加堆叠上限，玩家可以在配置页主动开启 */
    @Override
    public boolean defaultEnabled() {
        return false;
    }

    /** 读取当前物品堆的实际数量限制，兼容方块物品 */
    @Override
    public void append(ItemStack stack, ResourceLocation id, List<Component> lines) {
        Component line = Component.translatable("sapphirelogic.info.stack", stack.getMaxStackSize());
        lines.add(line.copy().withStyle(ChatFormatting.GRAY));
    }
}
