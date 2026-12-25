package dev.sapphirelogic.tools.recipe;

import net.minecraft.world.item.alchemy.Potions;

/** 旧版酿造台使用代码登记配方，同一组变化适用于普通、喷溅和滞留药水 */
public final class SapphireBrewing extends BrewingAdapter {
    /** 对齐旧版红石试剂，保留原药水容器和延长版产物 */
    @Override
    protected void registerRecipes() {
        add(Potions.WATER, Potions.MUNDANE);
        add(Potions.NIGHT_VISION, Potions.LONG_NIGHT_VISION);
        add(Potions.INVISIBILITY, Potions.LONG_INVISIBILITY);
        add(Potions.FIRE_RESISTANCE, Potions.LONG_FIRE_RESISTANCE);
        add(Potions.LEAPING, Potions.LONG_LEAPING);
        add(Potions.SLOWNESS, Potions.LONG_SLOWNESS);
        add(Potions.TURTLE_MASTER, Potions.LONG_TURTLE_MASTER);
        add(Potions.SWIFTNESS, Potions.LONG_SWIFTNESS);
        add(Potions.WATER_BREATHING, Potions.LONG_WATER_BREATHING);
        add(Potions.POISON, Potions.LONG_POISON);
        add(Potions.REGENERATION, Potions.LONG_REGENERATION);
        add(Potions.STRENGTH, Potions.LONG_STRENGTH);
        add(Potions.WEAKNESS, Potions.LONG_WEAKNESS);
        add(Potions.SLOW_FALLING, Potions.LONG_SLOW_FALLING);
    }
}
