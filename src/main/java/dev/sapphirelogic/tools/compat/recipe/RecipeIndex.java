package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 每个配方管理器独立建表，保留原配方对象以沿用产量、剩余物和解锁条件 */
public final class RecipeIndex<T> {
    private final Map<Integer, List<Candidate<T>>> byCount = new HashMap<>();
    private final RecipePolicy policy = RecipePolicy.load();
    private final ProtectedNames names = new ProtectedNames();
    private final RecipePreview preview;
    private final List<CraftingPattern> direct = new ArrayList<>();

    /** 实际合成使用普通索引，不生成展示数据 */
    public RecipeIndex() {
        this(null);
    }

    /** 查看器只在加载配方时传入接收器 */
    public RecipeIndex(RecipePreview preview) {
        this.preview = preview;
    }

    /** 只接入原版标准配方类，跳过带有额外条件或动态产物的派生配方 */
    static boolean supported(Recipe<?> recipe) {
        return recipe.getClass() == ShapedRecipe.class || recipe.getClass() == ShapelessRecipe.class;
    }

    /** 将各版本的配方表示转换成相同的格子规则 */
    void add(T original, String id, Recipe<?> recipe, ItemStack result, List<Ingredient> inputs) {
        if (result.isEmpty()) {
            return;
        }
        if (preview != null && preview.hasBlueInput(inputs)) {
            // 记录作者已经提供的蓝晶做法，查看器不能把同一摆法显示成另一个产物
            if (recipe instanceof ShapedRecipe) {
                ShapedRecipe shape = (ShapedRecipe) recipe;
                direct.add(new ShapedPattern(inputs, shape.getWidth(), shape.getHeight()));
            } else {
                direct.add(new ShapelessPattern(inputs));
            }
        }
        if (id.startsWith("sapphirelogic:circuit_")) {
            return;
        }
        boolean vanilla = id.startsWith("minecraft:");
        if (vanilla && (preview == null || !preview.hasVanillaAlternative(id))) {
            return;
        }
        String output = CircuitMaterials.id(result);
        if (!vanilla && !policy.allows(id, output)) {
            return;
        }
        CraftingPattern pattern;
        int width = 0;
        if (recipe instanceof ShapedRecipe) {
            ShapedRecipe shaped = (ShapedRecipe) recipe;
            width = shaped.getWidth();
            pattern = new ShapedPattern(inputs, width, shaped.getHeight());
        } else {
            pattern = new ShapelessPattern(inputs);
            if (pattern.count() != inputs.size()) {
                return;
            }
        }
        if (!pattern.canReplace() || names.contains(output, result.getItem().getDescriptionId())) {
            return;
        }
        if (ProtectedNames.mentionsMaterial(result.getHoverName().getString())) {
            return;
        }
        if (preview != null) {
            preview.accept(id, result, width, inputs);
        }
        if (vanilla) {
            return;
        }
        List<Candidate<T>> candidates = byCount.get(pattern.count());
        if (candidates == null) {
            candidates = new ArrayList<>();
            byCount.put(pattern.count(), candidates);
        }
        candidates.add(new Candidate<>(original, pattern));
    }

    /** 多个候选都能制作时不猜测玩家意图，避免加载顺序决定产物 */
    public Optional<T> find(List<ItemStack> grid, int width, int height) {
        int count = 0;
        for (ItemStack stack : grid) {
            if (!stack.isEmpty()) {
                count = count + 1;
            }
        }
        for (CraftingPattern pattern : direct) {
            if (pattern.count() == count && !pattern.canReplace() && pattern.matches(grid, width, height)) {
                return Optional.empty();
            }
        }
        T result = null;
        for (Candidate<T> candidate : byCount.getOrDefault(count, List.of())) {
            if (candidate.pattern.matches(grid, width, height)) {
                if (result != null) {
                    return Optional.empty();
                }
                result = candidate.original;
            }
        }
        return Optional.ofNullable(result);
    }

    /** 让一个配方与它的匹配方式保持对应 */
    private static final class Candidate<T> {
        private final T original;
        private final CraftingPattern pattern;

        /** 只记录引用，不复制和修改已有的配方 */
        private Candidate(T original, CraftingPattern pattern) {
            this.original = original;
            this.pattern = pattern;
        }
    }
}
