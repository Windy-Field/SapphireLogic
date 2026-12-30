package dev.sapphirelogic.resonance.content.plant;

import dev.sapphirelogic.resonance.tools.plant.PlantModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;

/** 琥珀芦在水边抽穗较快，韧皮能搓成线 */
public final class AmberReed extends PlantModule {
    public static final String ID = "amber_reed";
    private static final int WATER_RADIUS = 3;

    /** 把芦穗排在暮铃花后面 */
    public AmberReed() {
        super(ID, "琥珀芦", "Amber Reed", 20);
    }

    /** 两株芦苇可在背包搓成一根线 */
    @Override
    public void define(RecipeBook book) {
        var twist = new ShapelessRecipe("string_from_amber_reed", "minecraft:string", 1);
        twist.add(name, 2);
        book.add(twist);
    }

    /** 附近的水或雨都会加快生长，检查水源时不加载相邻区块 */
    @Override
    protected int growthInterval(Level level, BlockPos pos) {
        if (level.isRainingAt(pos)) {
            return 1;
        }
        var start = pos.offset(-WATER_RADIUS, -1, -WATER_RADIUS);
        var end = pos.offset(WATER_RADIUS, 0, WATER_RADIUS);
        for (var point : BlockPos.betweenClosed(start, end)) {
            if (SapphireSignal.loaded(level, point) && level.getFluidState(point).is(FluidTags.SUPPORTS_SUGAR_CANE_ADJACENTLY)) {
                return 1;
            }
        }
        return 4;
    }
}
