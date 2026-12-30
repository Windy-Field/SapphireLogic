package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.engineering.DrivenUnit;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 直线传动轴，轴端沿玩家放置方向延伸 */
public final class DriveShaft extends MachineModule {
    public static final String ID = "drive_shaft";

    /** 在机器组里先列出基础传动零件 */
    public DriveShaft() {
        super(ID, "传动轴", "Drive Shaft", 10);
    }

    /** 两头用铜包住木芯，做出四根轴 */
    @Override
    public void define(RecipeBook book) {
        var shaft = new ShapedRecipe(ID, ID, 4);
        shaft.row("CWC");
        shaft.key("C", "minecraft:copper_ingot");
        shaft.key("W", "#minecraft:planks");
        book.add(shaft);
    }

    /** 轴心从前后两面伸出 */
    @Override
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new AxleBlock(this, properties, AxleBlock.Coupling.SHAFT);
    }

    /** 直线上的每一段都能独立检查是否断开 */
    @Override
    protected DrivenUnit createUnit(BlockPos pos, BlockState state) {
        return new DrivenUnit(pos, state);
    }
}
