package dev.sapphirelogic.content.config;

import dev.sapphirelogic.tools.config.TooltipFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 显示服务端实际同步给客户端的 c 命名空间通用材料标签 */
public final class MaterialTags implements TooltipFeature {
    /** 返回通用标签开关的配置键 */
    @Override
    public String key() {
        return "material_tags";
    }

    /** 默认隐藏标签，需要核对跨模组材料时再开启 */
    @Override
    public boolean defaultEnabled() {
        return false;
    }

    /** 每个通用标签显示一行，便于核对配方材料 */
    @Override
    public void append(ItemStack stack, ResourceLocation id, List<Component> lines) {
        List<String> tags = new ArrayList<>();
        for (TagKey<Item> tag : stack.getTags().toList()) {
            ResourceLocation location = tag.location();
            if (location.getNamespace().equals("c")) {
                tags.add("#" + location);
            }
        }
        Collections.sort(tags);
        for (String tag : tags) {
            lines.add(Component.literal(tag).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
