package dev.rubylogic.tools;

import dev.rubylogic.tools.block.BlockCatalog;
import dev.rubylogic.tools.block.BlockDefinition;
import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.item.ItemDefinition;
import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeCatalog;
import dev.rubylogic.tools.recipe.RecipeData;
import dev.rubylogic.tools.recipe.RecipeItems;
import dev.rubylogic.tools.tag.TagCatalog;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** 使用与游戏相同的自动加载入口检查模块发现，不引用任何具体模块类 */
public final class ContentCheck {
    /** 读取独立测试索引，验证各类模块都能加载 */
    public static void main(String[] args) {
        ItemCatalog items = ItemCatalog.load();
        BlockCatalog blocks = BlockCatalog.load();
        List<ItemDefinition> materials = items.getAll();
        List<BlockDefinition> cubes = blocks.getAll();
        if (materials.size() != 1 || cubes.size() != 1) {
            throw new AssertionError("没有正确加载测试物品和方块");
        }

        String itemId = materials.getFirst().id;
        String blockId = cubes.getFirst().id;
        Set<String> available = Set.of(itemId, blockId);
        RecipeItems lookup = new RecipeItems("test", available, Set.of(blockId));
        RecipeBook book = new RecipeBook(lookup);
        RecipeCatalog.define(book);
        List<RecipeData> recipes = book.getAll();
        if (recipes.size() != 2 || !recipes.getFirst().name.equals(blockId)) {
            throw new AssertionError("没有正确加载测试配方");
        }
        checkTags(available, blockId);
    }

    /** 检查自动发现、标签合并和两种形态的隔离 */
    private static void checkTags(Set<String> available, String blockId) {
        TagCatalog tags = new TagCatalog("test", available, Set.of(blockId));
        tags.loadModules();
        Map<String, Set<String>> entries = tags.entries();
        Map<String, String> names = tags.translations();
        if (!"item.test.sample".equals(names.get("tag.item.c.gems.sample"))) {
            throw new AssertionError("宝石标签没有复用材料的名称");
        }
        if (!"block.test.sample_block".equals(names.get("tag.item.c.storage_blocks.sample"))) {
            throw new AssertionError("储存块物品标签没有复用方块的名称");
        }
        Set<String> storage = Set.of("test:sample_block");
        if (!storage.equals(entries.get("c/tags/block/storage_blocks/sample.json"))) {
            throw new AssertionError("未找到放置后的储存块标签");
        }
        if (!storage.equals(entries.get("c/tags/item/storage_blocks/sample.json"))) {
            throw new AssertionError("未找到背包中的储存块标签");
        }
        tags.item("c:gems/sample", "sample");
        tags.item("c:gems/sample", blockId);
        Set<String> combined = Set.of("test:sample", "test:sample_block");
        if (!combined.equals(tags.entries().get("c/tags/item/gems/sample.json"))) {
            throw new AssertionError("同名标签没有合并");
        }
        try {
            tags.block("c:gems/sample", "sample");
            throw new AssertionError("普通材料不能加入方块标签");
        } catch (IllegalArgumentException expected) {
            // 材料只登记在物品清单中，加入方块标签时应当失败
        }
    }
}
