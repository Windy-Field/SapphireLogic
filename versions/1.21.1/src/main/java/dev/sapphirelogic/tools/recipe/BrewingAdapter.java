package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.SapphireLogic;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;

/** 1.21.1 每次创建酿造表都要重新登记蓝晶粉 */
abstract class BrewingAdapter implements ModInitializer, FabricBrewingRecipeRegistryBuilder.BuildCallback {
    private PotionBrewing.Builder recipes;
    private Item dust;

    /** 共享清单只描述药水之间的变化 */
    protected abstract void registerRecipes();

    /** 在物品存在后订阅酿造表构建事件 */
    @Override
    public void onInitialize() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, "sapphire_dust");
        dust = BuiltInRegistries.ITEM.get(id);
        FabricBrewingRecipeRegistryBuilder.BUILD.register(this);
    }

    /** 只在回调期间使用当前世界的构建器 */
    @Override
    public void build(PotionBrewing.Builder builder) {
        recipes = builder;
        registerRecipes();
        recipes = null;
    }

    /** 添加一条蓝晶粉配方，保留原版试剂 */
    protected void add(Holder<Potion> input, Holder<Potion> output) {
        recipes.addMix(input, dust, output);
    }
}
