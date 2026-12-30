package dev.sapphirelogic.tools.block;

import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.tools.item.CreativeTabOrder;
import dev.sapphirelogic.tools.item.ItemPropertyFactory;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import java.util.function.ToIntFunction;

/** 【可复用】把 BlockCatalog 中的每条记录注册成世界方块和背包物品 */
public final class ModBlocks {
    /** 【可复用】启动时先注册方块和对应的物品，再按背包物品的设置安排创造栏 */
    public static void initialize(CreativeTabOrder tabs) {
        BlockCatalog catalog = BlockCatalog.load();
        for (BlockDefinition entry : catalog.getAll()) {
            Identifier id = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, entry.id);
            Item item = register(id, entry);
            tabs.add(entry.item, item);
        }
    }

    /** 附加模组可传入自己的注册名，沿用同一套方块和物品属性 */
    public static Item register(Identifier id, BlockDefinition entry) {
        entry.item.validate();
        Block block = registerBlock(id, entry);
        return registerBlockItem(id, block, entry);
    }

    /** 用方块 ID 和清单里的属性创建并注册世界中的方块 */
    private static Block registerBlock(Identifier id, BlockDefinition entry) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        properties.setId(key);
        properties.strength(entry.hardness, entry.resistance);
        MapColor color = MapColor.byId(entry.mapColor);
        properties.mapColor(color);
        BlockProperties.apply(properties, entry);
        if (entry.light > 0) {
            properties.lightLevel(new FixedLight(entry.light));
        }
        // 真实下落需要使用原版下落方块类，普通立方体无需安排下落检查
        Block block;
        if (entry.factory != null) {
            block = entry.factory.create(properties);
        } else if (entry.falling) {
            ColorRGBA dust = new ColorRGBA(color.col);
            block = new ColoredFallingBlock(dust, properties);
        } else {
            block = new Block(properties);
        }
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    /** 读取同一份方块设置，为背包里的方块物品指定堆叠、名称和其他属性 */
    private static Item registerBlockItem(Identifier id, Block block, BlockDefinition entry) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item.Properties properties = ItemPropertyFactory.create(entry.item);
        properties.setId(key);
        // 让背包物品和放下的方块共用方块的翻译键
        properties.useBlockDescriptionPrefix();
        BlockItem item = new BlockItem(block, properties);
        item.registerBlocks(Item.BY_BLOCK, item);
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    /** 所有朝向都使用相同的亮度 */
    private static class FixedLight implements ToIntFunction<BlockState> {
        private final int level;

        /** 保存清单中指定的亮度 */
        private FixedLight(int level) {
            this.level = level;
        }

        /** 【接口固定】游戏查询方块状态时返回发光等级 */
        @Override
        public int applyAsInt(BlockState state) {
            return level;
        }
    }
}
