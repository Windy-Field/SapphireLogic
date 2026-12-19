package dev.sapphirelogic.tools.recipe;

/** 为储存方块创建一对工作台配方，沿用原来的配方名和解锁条件 */
public final class StorageRecipes {
    /** 传入配方书、储存方块名和单个材料名，登记压缩和拆解配方 */
    public static void addTo(RecipeBook book, String block, String material) {
        // 工作台每排填满同一材料，排数和每排格数都由工作台尺寸决定
        ShapedRecipe pack = new ShapedRecipe(block, block, 1);
        String fullRow = "#".repeat(CraftingRecipe.SIDE);
        for (int row = 0; row < CraftingRecipe.SIDE; row = row + 1) {
            pack.row(fullRow);
        }
        pack.key("#", material);
        book.add(pack);

        // 拆解数量和压缩时消耗的格数保持一致
        String name = material + "_from_" + block;
        ShapelessRecipe unpack = new ShapelessRecipe(name, material, CraftingRecipe.SLOTS);
        unpack.add(block);
        book.add(unpack);
    }
}
