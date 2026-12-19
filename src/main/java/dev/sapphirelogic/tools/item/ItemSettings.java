package dev.sapphirelogic.tools.item;

import java.util.ArrayList;
import java.util.List;

/** 保存一件物品单独设置的属性，留空的数值沿用游戏默认值 */
final class ItemSettings {
    Integer stackSize;
    boolean resistsFire;
    ItemDefinition.Rarity rarity;
    Boolean glint;
    boolean hideTooltip;
    final List<ItemDefinition.LoreLine> lore = new ArrayList<>();

    Integer nutrition;
    float saturationModifier;
    boolean alwaysEdible;
    boolean drink;
    Float consumeSeconds;
    Float cooldownSeconds;
    Integer villagerNutrition;

    Integer maxDamage;
    boolean unbreakable;
    Integer enchantability;
    Integer repairCost;
    Double attackDamageBonus;
    Double attackSpeedBonus;

    /** 等整件物品填写完再检查组合，避免要求用户按特定顺序调用方法 */
    void validate(String id) {
        if (maxDamage != null && stackSize != null && stackSize > 1) {
            throw new IllegalArgumentException(id + " 有耐久度，每格只能放 1 个");
        }
        if (unbreakable && maxDamage == null) {
            throw new IllegalArgumentException(id + " 启用物品耐久保护时还要设置 durability(耐久度)");
        }
        if (alwaysEdible && nutrition == null) {
            throw new IllegalArgumentException(id + " 使用 alwaysEdible() 时还要设置 food(饥饿值, 饱和度系数)");
        }
        if (consumeSeconds != null && nutrition == null && !drink) {
            throw new IllegalArgumentException(id + " 设置食用时间时还要调用 food(...) 或 drink()");
        }
    }
}
