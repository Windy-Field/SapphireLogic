package dev.rubylogic.compat;

import dev.rubylogic.RubyLogic;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 配方书记录的是配方名称，物品和方块的注册表别名不会处理这些名称 */
public final class LegacyRecipes {
    private static final Set<String> OLD_RECIPES = Set.of(
            "ruby_block", "ruby_from_ruby_block", "ruby_dust",
            "ruby_dust_from_amethyst", "copper_wire", "ruby_contact"
    );

    /** 保留玩家的配方书设置，同时迁移已解锁和待显示的配方 */
    public static ServerRecipeBook.Packed update(ServerRecipeBook.Packed saved) {
        if (FabricLoader.getInstance().isModLoaded(LegacyContent.OLD_ID)) {
            return saved;
        }
        List<ResourceKey<Recipe<?>>> known = updateNames(saved.known());
        List<ResourceKey<Recipe<?>>> highlight = updateNames(saved.highlight());
        if (known == saved.known() && highlight == saved.highlight()) {
            return saved;
        }
        return new ServerRecipeBook.Packed(saved.settings(), known, highlight);
    }

    /** 只在遇到本模组旧版的六条配方时才复制列表，其他模组的记录原样保留 */
    private static List<ResourceKey<Recipe<?>>> updateNames(List<ResourceKey<Recipe<?>>> names) {
        List<ResourceKey<Recipe<?>>> result = names;
        for (int index = 0; index < names.size(); index = index + 1) {
            Identifier id = names.get(index).identifier();
            if (!id.getNamespace().equals(LegacyContent.OLD_ID) || !OLD_RECIPES.contains(id.getPath())) {
                continue;
            }
            if (result == names) {
                result = new ArrayList<>(names);
            }
            Identifier current = Identifier.fromNamespaceAndPath(RubyLogic.MOD_ID, id.getPath());
            result.set(index, ResourceKey.create(Registries.RECIPE, current));
        }
        return result;
    }
}
