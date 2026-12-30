package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** 1.19.4 的 Fabric 在构建时自动登记创造栏 */
final class CreativePlatform {
    /** 新版由展示回调维护栏目，创建物品时无需绑定 */
    static Item.Properties properties(ItemDefinition definition) {
        return new Item.Properties();
    }

    /** 传入注册名后直接构建，避免重复注册 */
    static void register(CreativeCategory category, Supplier<ItemStack> icon, List<Item> items) {
        ResourceLocation name = new ResourceLocation(SapphireLogic.MOD_ID, category.path);
        CreativeModeTab.Builder tab = FabricItemGroup.builder(name);
        tab.title(Component.translatable(category.title));
        tab.icon(icon);
        tab.displayItems(new TabContents(items));
        tab.build();
    }
}
