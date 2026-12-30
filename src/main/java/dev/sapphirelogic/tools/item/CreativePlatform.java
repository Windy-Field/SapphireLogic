package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** 26.4 使用新的创造栏注册接口 */
final class CreativePlatform {
    /** 注册一个独立页面，物品通过原版的输出接口同时进入搜索索引 */
    static void register(CreativeCategory category, Supplier<ItemStack> icon, List<Item> items) {
        Identifier name = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, category.path);
        CreativeModeTab.Builder tab = FabricCreativeModeTab.builder();
        tab.title(Component.translatable(category.title));
        tab.icon(icon);
        tab.displayItems(new TabContents(items));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, name, tab.build());
    }
}
