package dev.rubylogic.compat.mixin;

import dev.rubylogic.compat.LegacyRecipes;
import net.minecraft.stats.ServerRecipeBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 玩家进入世界时，在原版剔除未知配方之前转换旧版的配方书记录 */
@Mixin(ServerRecipeBook.class)
abstract class RecipeBookMixin {
    /** 只替换读取到的旧配方名，保留游戏原有的有效性检查 */
    @ModifyVariable(method = "loadUntrusted", at = @At("HEAD"), argsOnly = true)
    private ServerRecipeBook.Packed rubylogicUpdateRecipes(ServerRecipeBook.Packed saved) {
        return LegacyRecipes.update(saved);
    }
}
