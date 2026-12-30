package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** 1.20.1 和 1.21.1 的创造栏共用同一个注册接口 */
final class CreativePlatform {
    /** 新版由展示回调维护栏目，创建物品时无需绑定 */
    static Item.Properties properties(ItemDefinition definition) {
        return new Item.Properties();
    }

    /** 使用两个版本都认识的注册名解析方法 */
    static void register(CreativeCategory category, Supplier<ItemStack> icon, List<Item> items) {
        ResourceLocation name = ResourceLocation.tryParse(SapphireLogic.MOD_ID + ":" + category.path);
        CreativeModeTab.Builder tab = FabricItemGroup.builder();
        tab.title(Component.translatable(category.title));
        tab.icon(icon);
        tab.displayItems(new TabContents(items));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, name, tab.build());
    }
}
