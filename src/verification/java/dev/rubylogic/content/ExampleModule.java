package dev.rubylogic.content;

import dev.rubylogic.tools.block.BlockCatalog;
import dev.rubylogic.tools.block.BlockModule;
import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.item.ItemModule;
import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeModule;
import dev.rubylogic.tools.tag.TagCatalog;
import dev.rubylogic.tools.tag.TagModule;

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
        book.storage("sample_block", "sample");
    }
}
