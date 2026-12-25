package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.api.ModInitializer;
import dev.sapphirelogic.tools.recipe.mixin.PotionMix;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;

/** 物品注册后，再把蓝晶粉作为独立试剂交给旧版酿造配方表 */
abstract class BrewingAdapter implements ModInitializer {
    private Item dust;

    /** 共享清单只描述药水之间的变化 */
    protected abstract void registerRecipes();

    /** 这里必须晚于模组的物品注册入口 */
    @Override
    public void onInitialize() {
        ResourceLocation id = new ResourceLocation(SapphireLogic.MOD_ID, "sapphire_dust");
        dust = BuiltInRegistries.ITEM.get(id);
        registerRecipes();
    }

    /** 用蓝晶粉实现一条药水转换，不修改原来的红石配方 */
    protected void add(Potion input, Potion output) {
        PotionMix.sapphirelogicAdd(input, dust, output);
    }
}
