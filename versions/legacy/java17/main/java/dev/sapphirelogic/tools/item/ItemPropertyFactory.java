package dev.sapphirelogic.tools.item;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** Java 17 版本的物品属性由旧版构造器提供，说明文字在客户端追加 */
public final class ItemPropertyFactory {
    /** 方块物品和普通物品沿用同一份设置 */
    public static Item.Properties create(ItemDefinition definition) {
        Item.Properties properties = CreativePlatform.properties(definition);
        ItemSettings settings = definition.getSettings();
        if (settings == null) {
            return properties;
        }
        if (settings.stackSize != null) {
            properties.stacksTo(settings.stackSize);
        }
        if (settings.resistsFire) {
            properties.fireResistant();
        }
        if (settings.rarity != null) {
            properties.rarity(Rarity.valueOf(settings.rarity.name()));
        }
        if (settings.maxDamage != null) {
            properties.durability(settings.maxDamage);
        }
        if (settings.nutrition != null) {
            FoodProperties.Builder food = new FoodProperties.Builder();
            food.nutrition(settings.nutrition);
            food.saturationMod(settings.saturationModifier);
            if (settings.alwaysEdible) {
                food.alwaysEat();
            }
            properties.food(food.build());
        }
        return properties;
    }
}
