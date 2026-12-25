package dev.sapphirelogic.tools.compat.recipe.mixin;

import dev.sapphirelogic.tools.compat.recipe.CircuitMaterials;
import dev.sapphirelogic.tools.compat.recipe.RecipeIndex;
import dev.sapphirelogic.tools.compat.recipe.RecipePlatform;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 让游戏和其他模组先匹配，只有普通合成没找到结果时才检查蓝晶材料 */
@Mixin(RecipeManager.class)
abstract class CraftingFallback {
    @Unique
    private RecipeIndex<Recipe<?>> sapphirelogicIndex;

    /** 原始配方优先，不改动输入格和输出物品 */
    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;"
            + "Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
            at = @At("RETURN"), cancellable = true)
    private void sapphirelogicFind(RecipeType<?> type, Container input, Level level,
                                   CallbackInfoReturnable<Optional<Recipe<?>>> callback) {
        if (callback.getReturnValue().isPresent() || type != RecipeType.CRAFTING || !(input instanceof CraftingContainer)) {
            return;
        }
        CraftingContainer grid = (CraftingContainer) input;
        boolean hasBlue = false;
        for (int slot = 0; slot < grid.getContainerSize(); slot = slot + 1) {
            if (CircuitMaterials.isAlternative(grid.getItem(slot))) {
                hasBlue = true;
                break;
            }
        }
        if (!hasBlue) {
            return;
        }

        // 首次需要时才建立索引，后续只比较非空格数相同的候选
        if (sapphirelogicIndex == null) {
            RecipeManager manager = (RecipeManager) (Object) this;
            sapphirelogicIndex = RecipePlatform.build(manager, level);
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < grid.getContainerSize(); slot = slot + 1) {
            stacks.add(grid.getItem(slot));
        }
        Optional<Recipe<?>> found = sapphirelogicIndex.find(stacks, grid.getWidth(), grid.getHeight());
        if (found.isPresent()) {
            callback.setReturnValue(found);
        }
    }

    /** 数据包或整合包脚本替换配方后，丢弃上一轮的索引 */
    @Inject(method = {"apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
            + "Lnet/minecraft/util/profiling/ProfilerFiller;)V", "replaceRecipes"}, at = @At("RETURN"))
    private void sapphirelogicReset(CallbackInfo callback) {
        sapphirelogicIndex = null;
    }
}
