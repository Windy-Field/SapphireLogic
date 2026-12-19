package dev.sapphirelogic.content;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.StorageRecipes;
import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 测试用模块，同时实现四个接口，只参加构建检查 */
public final class ExampleModule implements ItemModule, BlockModule, RecipeModule, TagModule {
    /** 贡献一个普通物品，供拆解配方使用 */
    @Override
    public void define(ItemCatalog items) {
        items.add("sample.png", "测试材料");
    }

    /** 贡献一个方块，背包形态由框架负责 */
    @Override
    public void define(BlockCatalog blocks) {
        blocks.add("sample_block.png", "测试方块", "Sample Block");
    }

    /** 同时登记材料、背包中的储存块和放置后的方块 */
    @Override
    public void define(TagCatalog tags) {
        tags.gem("sample", "sample");
        tags.storageBlock("sample", "sample_block");
    }

    /** 使用上面登记的内容验证跨类别配方 */
    @Override
    public void define(RecipeBook book) {
        StorageRecipes.addTo(book, "sample_block", "sample");
    }
}
