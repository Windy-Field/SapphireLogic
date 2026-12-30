package dev.sapphirelogic.resonance.content.power;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.item.CellMaterials;
import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.power.PowerModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** 远离水源的磨坊可以由电动机带动，也能接入其他模组的电网 */
public final class SapphireMotor extends PowerModule {
    public static final String ID = "sapphire_motor";

    /** 电动机从两侧向外带动转轴 */
    public SapphireMotor() {
        super(ID, "蓝晶电动机", "Sapphire Motor", 80, AxleBlock.Coupling.SIDE_DRIVER);
    }

    /** 触点做开关，线圈与晶芯位置和发电机区分开 */
    @Override
    public void define(RecipeBook book) {
        var recipe = new ShapedRecipe(ID, ID, 1);
        recipe.row("WSW");
        recipe.row("ACA");
        recipe.row("ITI");
        recipe.key("W", CellMaterials.WIRE);
        recipe.key("S", "sapphirelogic:sapphire");
        recipe.key("A", DriveShaft.ID);
        recipe.key("C", "minecraft:copper_ingot");
        recipe.key("I", "minecraft:iron_ingot");
        recipe.key("T", "sapphirelogic:sapphire_contact");
        book.add(recipe);
    }

    /** 每个电动机分别保存储电量和开停状态 */
    @Override
    protected MotorUnit createUnit(BlockPos pos, BlockState state) {
        return new MotorUnit(pos, state);
    }
}
