package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;

/**
 * 【可复用】游戏启动时，把一件物品的设置转换成原版 Item.Properties
 */
public final class ItemPropertyFactory {
    /**
     * 为普通物品和方块物品分别创建独立属性，未设置的项目保留原版默认值
     */
    public static Item.Properties create(ItemDefinition definition) {
        Item.Properties properties = new Item.Properties();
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
        applyAppearance(properties, settings);
        applyUse(properties, settings);
        applyEquipment(properties, settings);
        applyAttack(properties, settings);
        return properties;
    }

    /**
     * 设置名称颜色、闪光和悬停时显示的说明
     */
    private static void applyAppearance(Item.Properties properties, ItemSettings settings) {
        if (settings.rarity != null) {
            String name = settings.rarity.name();
            properties.rarity(Rarity.valueOf(name));
        }
        if (settings.glint != null) {
            properties.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, settings.glint);
        }
        if (!settings.lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (ItemDefinition.LoreLine line : settings.lore) {
                String key = line.translationKey(SapphireLogic.MOD_ID);
                lines.add(Component.translatable(key));
            }
            properties.component(DataComponents.LORE, new ItemLore(lines));
        }
        if (settings.hideTooltip) {
            TooltipDisplay defaults = TooltipDisplay.DEFAULT;
            TooltipDisplay hidden = new TooltipDisplay(defaults.splitLines(), true, defaults.hiddenComponents());
            properties.component(DataComponents.TOOLTIP_DISPLAY, hidden);
        }
    }

    /**
     * 将冷却、村民食物点数和玩家食用效果分别写入物品
     */
    private static void applyUse(Item.Properties properties, ItemSettings settings) {
        if (settings.cooldownSeconds != null) {
            properties.useCooldown(settings.cooldownSeconds);
        }
        if (settings.villagerNutrition != null) {
            properties.villagerFood(settings.villagerNutrition);
        }
        if (settings.nutrition == null && !settings.drink) {
            return;
        }

        Consumable consumable = createConsumable(settings);
        if (settings.nutrition == null) {
            // 纯饮品也能喝，但不会恢复饥饿值
            properties.component(DataComponents.CONSUMABLE, consumable);
            return;
        }
        FoodProperties.Builder food = new FoodProperties.Builder();
        food.nutrition(settings.nutrition);
        food.saturationModifier(settings.saturationModifier);
        if (settings.alwaysEdible) {
            food.alwaysEdible();
        }
        properties.food(food.build(), consumable);
    }

    /**
     * 复用原版吃东西或喝水的动作和声音，只有指定时间时才改变时长
     */
    private static Consumable createConsumable(ItemSettings settings) {
        Consumable.Builder builder;
        if (settings.drink) {
            builder = Consumables.defaultDrink();
        } else {
            builder = Consumables.defaultFood();
        }
        if (settings.consumeSeconds != null) {
            builder.consumeSeconds(settings.consumeSeconds);
        }
        return builder.build();
    }

    /**
     * 设置耐久、不可损坏、附魔能力和铁砧初始额外费用
     */
    private static void applyEquipment(Item.Properties properties, ItemSettings settings) {
        if (settings.maxDamage != null) {
            properties.durability(settings.maxDamage);
        }
        if (settings.unbreakable) {
            properties.component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        }
        if (settings.enchantability != null) {
            properties.enchantable(settings.enchantability);
        }
        if (settings.repairCost != null) {
            properties.component(DataComponents.REPAIR_COST, settings.repairCost);
        }
    }

    /**
     * 伤害和速度共用一个组件，先收集两项加成再一起写入，避免互相覆盖
     */
    private static void applyAttack(Item.Properties properties, ItemSettings settings) {
        if (settings.attackDamageBonus == null && settings.attackSpeedBonus == null) {
            return;
        }
        ItemAttributeModifiers.Builder attributes = ItemAttributeModifiers.builder();
        if (settings.attackDamageBonus != null) {
            AttributeModifier damage = new AttributeModifier(
                    Item.BASE_ATTACK_DAMAGE_ID, settings.attackDamageBonus, AttributeModifier.Operation.ADD_VALUE);
            attributes.add(Attributes.ATTACK_DAMAGE, damage, EquipmentSlotGroup.MAINHAND);
        }
        if (settings.attackSpeedBonus != null) {
            AttributeModifier speed = new AttributeModifier(
                    Item.BASE_ATTACK_SPEED_ID, settings.attackSpeedBonus, AttributeModifier.Operation.ADD_VALUE);
            attributes.add(Attributes.ATTACK_SPEED, speed, EquipmentSlotGroup.MAINHAND);
        }
        properties.attributes(attributes.build());
    }
}
