package dev.sapphirelogic.content.config;

import dev.sapphirelogic.tools.config.TooltipFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 方便玩家抄写命令或查询配方使用的完整物品 ID */
public final class ItemId implements TooltipFeature {
    /** 返回物品 ID 开关的配置键 */
    @Override
    public String key() {
        return "item_id";
    }

    /** 默认隐藏技术信息 */
    @Override
    public boolean defaultEnabled() {
        return false;
    }

    /** 已有相同 ID 时无需再次追加，例如玩家打开了高级提示 */
    @Override
    public void append(ItemStack stack, ResourceLocation id, List<Component> lines) {
        String text = id.toString();
        for (Component line : lines) {
            if (text.equals(line.getString())) {
                return;
            }
        }
        lines.add(Component.literal(text).withStyle(ChatFormatting.DARK_GRAY));
    }
}
