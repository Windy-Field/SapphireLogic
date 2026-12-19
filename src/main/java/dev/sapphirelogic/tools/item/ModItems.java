package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 【可复用】把 content/item 下各模块的配置交给游戏 */
public final class ModItems {
    /** 先注册物品，再把每件物品的创造栏类型和位置交给共用的清单 */
    public static void initialize(CreativeTabOrder tabs) {
        ItemCatalog catalog = ItemCatalog.load();
        for (ItemDefinition definition : catalog.getAll()) {
            Item item;
            ItemSettings settings = definition.getSettings();
            if (definition.getPlacement() != null) {
                item = registerPlaceable(definition);
            } else if (settings == null) {
                item = registerItem(definition.id);
            } else {
                Item.Properties properties = ItemPropertyFactory.create(definition);
                item = registerItem(definition.id, properties);
            }
            tabs.add(definition, item);
        }
    }

    /** 可铺设的材料只注册一次物品，破坏地上的方块后仍得到原来的材料 */
    private static Item registerPlaceable(ItemDefinition definition) {
        Identifier id = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, definition.id);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        BlockBehaviour.Properties blockProperties = BlockBehaviour.Properties.of();
        blockProperties.setId(blockKey);
        blockProperties.overrideDescription(id.toLanguageKey("item"));
        PlacedBlockFactory factory = definition.getPlacement();
        Block block = factory.create(blockProperties);
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        // 保留原材料的翻译键和物品组件，老存档和旧配方继续使用同一个 ID
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item.Properties properties = ItemPropertyFactory.create(definition);
        properties.setId(itemKey);
        BlockItem item = new BlockItem(block, properties);
        item.registerBlocks(Item.BY_BLOCK, item);
        return Registry.register(BuiltInRegistries.ITEM, itemKey, item);
    }

    /** 【可复用】只传物品名时，注册默认每组 64 个的普通材料 */
    private static Item registerItem(String path) {
        Item.Properties properties = new Item.Properties();
        return registerItem(path, properties);
    }

    /** 【可复用】用物品名和该物品专用的属性创建物品，返回注册好的对象 */
    private static Item registerItem(String path, Item.Properties properties) {
        // 将贴图文件名去掉扩展名后得到的物品名与模组 ID 组合
        Identifier id = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);

        // 物品在构造时需要用这个键确定默认的翻译键和模型标识
        properties.setId(key);
        Item item = new Item(properties);

        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
