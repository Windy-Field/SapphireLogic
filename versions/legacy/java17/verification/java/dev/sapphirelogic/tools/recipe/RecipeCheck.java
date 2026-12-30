package dev.sapphirelogic.tools.recipe;

import dev.sapphirelogic.content.recipe.CopperWireRecipes;
import dev.sapphirelogic.content.recipe.SapphireContactRecipes;
import dev.sapphirelogic.tools.recipe.cooking.SmeltingRecipe;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** 用测试材料检查新旧配方能否共存，样品不会打进模组 */
public final class RecipeCheck {
    /** 覆盖工作台、熔炉、自动拆装和错误输入 */
    public static void main(String[] args) {
        checkCircuitParts();
        checkExtension();
        checkStorage();
        checkTags();
        checkInvalidInputs();
    }

    /** 精铜丝只允许横放两块铜锭，触点仍用原来的竖向配方 */
    private static void checkCircuitParts() {
        Set<String> parts = Set.of("sapphire_dust", "copper_wire", "sapphire_contact");
        RecipeBook book = new RecipeBook("sapphirelogic", parts);
        new CopperWireRecipes().define(book);
        new SapphireContactRecipes().define(book);
        List<RecipeData> recipes = book.getAll();
        check(recipes.size() == 2, "两种零件应各有一条配方");

        RecipeData wire = recipes.get(0);
        check("copper_wire".equals(wire.name), "保留精铜丝配方 ID");
        check(List.of("CC").equals(wire.fields.get("pattern")), "两块铜锭必须横向相邻");
        check(Map.of("C", "minecraft:copper_ingot").equals(wire.fields.get("key")), "精铜丝只用铜锭");
        Map<String, Object> output = Map.of("id", "sapphirelogic:copper_wire", "count", 4);
        check(output.equals(wire.fields.get("result")), "每次制作四卷精铜丝");
        Map<?, ?> product = (Map<?, ?>) wire.fields.get("result");
        List<?> order = List.copyOf(product.keySet());
        check(order.equals(List.of("id", "count")), "先写产物 ID，再写数量");
        check("minecraft:copper_ingot".equals(wire.unlockItem), "拿到铜锭后解锁配方");

        RecipeData contact = recipes.get(recipes.size() - 1);
        check(List.of("D", "W").equals(contact.fields.get("pattern")), "触点应只占背包一列");
    }

    /** 用同一方块作为产物，验证不同设备都能选择正确的分类 */
    private static void checkExtension() {
        RecipeBook book = createBook();
        ShapedRecipe pack = new ShapedRecipe("pack", "gem_block", 1);
        pack.row("GG");
        pack.row("GG");
        pack.key("G", "gem");
        book.add(pack);

        SmeltingRecipe smelt = new SmeltingRecipe("smelt", "gem_block", 1);
        smelt.ingredient("minecraft:stone");
        smelt.cookingTime(120);
        smelt.experience(0.5F);
        book.add(smelt);

        List<RecipeData> results = book.getAll();
        RecipeData crafting = results.get(0);
        RecipeData furnace = results.get(1);
        check("building".equals(crafting.fields.get("category")), "工作台分类");
        check("sample:gem".equals(crafting.unlockItem), "本地物品 ID");
        check("blocks".equals(furnace.fields.get("category")), "熔炉分类");
        check("minecraft:smelting".equals(furnace.fields.get("type")), "烧炼类型");
        check("minecraft:stone".equals(furnace.fields.get("ingredient")), "烧炼材料");
        check(Integer.valueOf(120).equals(furnace.fields.get("cookingtime")), "烧炼时间");
        check(Float.valueOf(0.5F).equals(furnace.fields.get("experience")), "烧炼经验");
    }

    /** 验证旧的九合一和无序拆解仍然生成原来的数量和材料 */
    private static void checkStorage() {
        RecipeBook book = createBook();
        StorageRecipes.addTo(book, "gem_block", "gem");
        List<RecipeData> results = book.getAll();
        RecipeData pack = results.get(0);
        RecipeData unpack = results.get(results.size() - 1);
        List<String> rows = List.of("###", "###", "###");
        check(rows.equals(pack.fields.get("pattern")), "压缩图案");
        check("minecraft:crafting_shapeless".equals(unpack.fields.get("type")), "拆解类型");
        Map<String, Object> output = Map.of("id", "sample:gem", "count", 9);
        check(output.equals(unpack.fields.get("result")), "拆解数量");
        check(!unpack.fields.containsKey("category"), "非方块产物分类");
    }

    /** 标签可以作为三种配方的原料和解锁条件，不能作为产物 */
    private static void checkTags() {
        String tag = "#c:gems/sapphire";
        RecipeBook book = createBook();
        ShapedRecipe shaped = new ShapedRecipe("tag_shape", "gem", 1);
        shaped.row("R");
        shaped.key("R", tag);
        book.add(shaped);
        ShapelessRecipe mixed = new ShapelessRecipe("tag_mix", "gem", 1);
        mixed.add(tag);
        book.add(mixed);
        SmeltingRecipe smelt = new SmeltingRecipe("tag_smelt", "gem", 1);
        smelt.ingredient(tag);
        book.add(smelt);

        List<RecipeData> results = book.getAll();
        for (RecipeData recipe : results) {
            check(tag.equals(recipe.unlockItem), "标签解锁条件");
        }
        check(Map.of("R", tag).equals(results.get(0).fields.get("key")), "有序标签");
        check(List.of(tag).equals(results.get(1).fields.get("ingredients")), "无序标签");
        check(tag.equals(results.get(2).fields.get("ingredient")), "烧炼标签");

        RecipeBook badOutput = createBook();
        ShapelessRecipe taggedResult = new ShapelessRecipe("bad_output", tag, 1);
        taggedResult.add("gem");
        badOutput.add(taggedResult);
        expectFailure(badOutput, "bad_output");
        RecipeBook badTag = createBook();
        ShapelessRecipe invalidTag = new ShapelessRecipe("bad_tag", "gem", 1);
        invalidTag.add("#c:../sapphire");
        badTag.add(invalidTag);
        expectFailure(badTag, "标签格式");
    }

    /** 确认新类型也不能占用同名配方、遗漏原料或引用未登记的物品 */
    private static void checkInvalidInputs() {
        RecipeBook book = createBook();
        ShapelessRecipe original = new ShapelessRecipe("repeated", "gem", 1);
        original.add("gem_block");
        book.add(original);
        try {
            SmeltingRecipe duplicate = new SmeltingRecipe("repeated", "gem", 1);
            book.add(duplicate);
            throw new AssertionError("没有拦截重复配方名");
        } catch (IllegalArgumentException error) {
            check(error.getMessage().contains("repeated"), "重复名称提示");
        }

        RecipeBook missing = createBook();
        SmeltingRecipe furnace = new SmeltingRecipe("missing", "gem", 1);
        missing.add(furnace);
        expectFailure(missing, "ingredient");
        furnace.ingredient("unknown");
        expectFailure(missing, "unknown");

        RecipeBook invalidPattern = createBook();
        ShapedRecipe shape = new ShapedRecipe("bad_pattern", "gem", 1);
        shape.row("A");
        invalidPattern.add(shape);
        expectFailure(invalidPattern, "bad_pattern");
    }

    /** 创建独立的测试配方书，测试不依赖玩家实际添加的物品 */
    private static RecipeBook createBook() {
        Set<String> items = Set.of("gem", "gem_block");
        RecipeItems lookup = new RecipeItems("sample", items, Set.of("gem_block"));
        return new RecipeBook(lookup);
    }

    /** 检查生成前能拦截错误并给出包含关键词的提示 */
    private static void expectFailure(RecipeBook book, String keyword) {
        try {
            book.getAll();
            throw new AssertionError("没有拦截错误：" + keyword);
        } catch (IllegalArgumentException error) {
            check(error.getMessage().contains(keyword), "错误提示缺少 " + keyword);
        }
    }

    /** 如果测试结果不符，报告具体失败项 */
    private static void check(boolean success, String description) {
        if (!success) {
            throw new AssertionError(description);
        }
    }
}
