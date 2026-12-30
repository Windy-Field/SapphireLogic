package dev.sapphirelogic.resonance.content.plant;

import dev.sapphirelogic.resonance.tools.plant.PlantModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** 风羽草长在高处，羽穗可以织成轻软的织物 */
public final class Windplume extends PlantModule {
    public static final String ID = "windplume";

    /** 设置物品名称和材料顺序 */
    public Windplume() {
        super(ID, "风羽草", "Windplume", 30);
    }

    /** 四束羽穗可在背包里压成一块白色羊毛 */
    @Override
    public void define(RecipeBook book) {
        var wool = new ShapedRecipe("wool_from_windplumes", "minecraft:white_wool", 1);
        wool.row("FF");
        wool.row("FF");
        wool.key("F", name);
        book.add(wool);
    }

    /** 露天光照充足时生长，山坡上的植株长得更快 */
    @Override
    protected int growthInterval(Level level, BlockPos pos) {
        if (level.getMaxLocalRawBrightness(pos) < 8) {
            return 0;
        }
        if (pos.getY() >= 77 && level.canSeeSky(pos)) {
            return 1;
        }
        return 3;
    }
}
