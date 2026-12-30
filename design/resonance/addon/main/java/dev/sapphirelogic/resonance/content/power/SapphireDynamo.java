package dev.sapphirelogic.resonance.content.power;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.power.PowerModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** 正面蓝宝石晶芯记录轴是否在转，背面的铜插座给电网供电 */
public final class SapphireDynamo extends PowerModule {
    public static final String ID = "sapphire_dynamo";

    /** 发电机横向接入水轮轴 */
    public SapphireDynamo() {
        super(ID, "蓝晶发电机", "Sapphire Dynamo", 70, AxleBlock.Coupling.SIDE);
    }

    /** 上下两组精铜丝绕在蓝宝石晶芯外，左右留给传动轴 */
    @Override
    public void define(RecipeBook book) {
        var recipe = new ShapedRecipe(ID, ID, 1);
        recipe.row("IWI");
        recipe.row("ASA");
        recipe.row("WCW");
        recipe.key("I", "minecraft:iron_ingot");
        recipe.key("A", DriveShaft.ID);
        recipe.key("S", "sapphirelogic:sapphire");
        recipe.key("W", CellMaterials.WIRE);
        recipe.key("C", "minecraft:copper_ingot");
        book.add(recipe);
    }

    /** 发电进度与缓存按机身独立保存 */
    @Override
    protected DynamoUnit createUnit(BlockPos pos, BlockState state) {
        return new DynamoUnit(pos, state);
    }
}
