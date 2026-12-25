package dev.sapphirelogic.tools.compat.recipe;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** 26.4 默认只同步配方展示信息，查看器需要实际的原料表才能判断替代材料 */
public final class ViewerRecipeSync implements ModInitializer {
    /** 仅订阅两种标准工作台配方，网络同步由 Fabric 负责 */
    @Override
    public void onInitialize() {
        RecipeSynchronization.synchronizeRecipeSerializer(ShapedRecipe.SERIALIZER);
        RecipeSynchronization.synchronizeRecipeSerializer(ShapelessRecipe.SERIALIZER);
    }
}
