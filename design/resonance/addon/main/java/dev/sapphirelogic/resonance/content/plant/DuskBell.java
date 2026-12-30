package dev.sapphirelogic.resonance.content.plant;

import dev.sapphirelogic.resonance.tools.plant.PlantModule;
import dev.sapphirelogic.resonance.tools.plant.WildCrop;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 暮铃花喜欢树荫，盛开时能照亮林间小径 */
public final class DuskBell extends PlantModule {
    public static final String ID = "dusk_bell";

    /** 设置背包名称和分组顺序 */
    public DuskBell() {
        super(ID, "暮铃花", "Dusk Bell", 10);
    }

    /** 花瓣可制成紫色染料 */
    @Override
    public void define(RecipeBook book) {
        var dye = new ShapelessRecipe("purple_dye_from_dusk_bell", "minecraft:purple_dye", 1);
        dye.add(name);
        book.add(dye);
    }

    /** 在暗处生长较快，白天也能慢慢开花 */
    @Override
    protected int growthInterval(Level level, BlockPos pos) {
        if (level.getMaxLocalRawBrightness(pos) <= 10) {
            return 1;
        }
        return 4;
    }

    /** 开花时亮度为八，采花之后只剩叶片 */
    @Override
    protected int light(BlockState state) {
        if (state.getValue(WildCrop.AGE) == WildCrop.RIPE) {
            return 8;
        }
        return 0;
    }
}
