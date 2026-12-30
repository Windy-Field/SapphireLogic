package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 早期版本要求创建物品时就绑定栏目，每个栏目独立保存图标和展示清单 */
final class CreativePlatform {
    private static final Map<CreativeCategory, CreativePlatform> TABS = createTabs();
    private final TabContents contents = new TabContents();
    private final CreativeModeTab tab;

    /** 先建空栏目，让物品构造过程可以引用它 */
    private CreativePlatform(CreativeCategory category) {
        ResourceLocation id = new ResourceLocation(SapphireLogic.MOD_ID, category.path);
        FabricItemGroupBuilder builder = FabricItemGroupBuilder.create(id);
        builder.icon(contents);
        builder.appendItems(contents);
        tab = builder.build();
    }

    /** 为原版搜索绑定实际所属的模组栏 */
    static Item.Properties properties(ItemDefinition definition) {
        return new Item.Properties().tab(TABS.get(definition.category()).tab);
    }

    /** 物品注册完成后补齐当前栏的图标和顺序 */
    static void register(CreativeCategory category, Supplier<ItemStack> icon, List<Item> items) {
        TABS.get(category).contents.load(icon, items);
    }

    /** 按声明顺序建立三个自定义栏目 */
    private static Map<CreativeCategory, CreativePlatform> createTabs() {
        Map<CreativeCategory, CreativePlatform> tabs = new EnumMap<>(CreativeCategory.class);
        for (CreativeCategory category : CreativeCategory.values()) {
            tabs.put(category, new CreativePlatform(category));
        }
        return tabs;
    }
}
