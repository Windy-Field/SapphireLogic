package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.tools.compat.recipe.RecipeIndex;
import dev.sapphirelogic.tools.compat.recipe.RecipePlatform;
import net.fabricmc.fabric.api.recipe.v1.FabricRecipeAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** 处理各版本的物品、配方注册名和同步接口 */
public final class ViewerPlatform {
    /** 不同查看器为同一页生成一致的本地标识 */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, path);
    }

    /** 使用本次进入的世界所提供的配方，主菜单尚未进入世界时跳过 */
    static List<ViewerRecipe> alternatives() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return List.of();
        }
        FabricRecipeAccess access = (FabricRecipeAccess) level.recipeAccess();
        Collection<RecipeHolder<?>> recipes = access.getSynchronizedRecipes().recipes();
        AlternativePages pages = new AlternativePages();
        for (RecipeHolder<?> entry : recipes) {
            pages.record(entry.id().identifier().toString());
        }
        RecipeIndex<RecipeHolder<?>> index = new RecipeIndex<>(pages);
        RecipePlatform.populate(index, recipes, level);
        return pages.finish(index);
    }

    /** 展开原料标签，保留原配方允许的全部选择 */
    static List<ItemStack> items(Ingredient ingredient) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Holder<Item> item : ingredient.items().toList()) {
            stacks.add(new ItemStack(item.value()));
        }
        return stacks;
    }
}
