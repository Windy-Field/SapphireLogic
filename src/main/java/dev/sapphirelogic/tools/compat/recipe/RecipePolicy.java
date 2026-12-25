package dev.sapphirelogic.tools.compat.recipe;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** 整合包可以关闭后备匹配，或按模组、配方、产物逐项排除 */
final class RecipePolicy {
    private static final String FILE = "sapphirelogic-recipes.json";
    private static final Logger LOGGER = LoggerFactory.getLogger("sapphirelogic");
    private boolean enabled = true;
    private Set<String> excludedNamespaces = Set.of();
    private Set<String> excludedRecipes = Set.of();
    private Set<String> excludedOutputs = Set.of();

    /** 未配置时启用默认规则，配置损坏时保留原配方并停用自动替换 */
    static RecipePolicy load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE);
        if (!Files.exists(path)) {
            return new RecipePolicy();
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            RecipePolicy policy = new Gson().fromJson(reader, RecipePolicy.class);
            if (policy == null || policy.excludedNamespaces == null
                    || policy.excludedRecipes == null || policy.excludedOutputs == null) {
                throw new IllegalArgumentException("配方配置和排除清单不能为空");
            }
            return policy;
        } catch (IOException | RuntimeException error) {
            LOGGER.warn("无法读取 {}，已关闭跨模组配方替换", path, error);
            RecipePolicy disabled = new RecipePolicy();
            disabled.enabled = false;
            return disabled;
        }
    }

    /** 兼顾配方所在的命名空间和实际产物所属的模组 */
    boolean allows(String recipeId, String outputId) {
        if (!enabled) {
            return false;
        }
        String owner = recipeId.substring(0, recipeId.indexOf(':'));
        String target = outputId.substring(0, outputId.indexOf(':'));
        if (excludedNamespaces.contains(owner) || excludedNamespaces.contains(target)) {
            return false;
        }
        return !excludedRecipes.contains(recipeId) && !excludedOutputs.contains(outputId);
    }
}
