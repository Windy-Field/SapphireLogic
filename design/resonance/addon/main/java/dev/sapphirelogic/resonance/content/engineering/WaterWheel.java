package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.content.plant.AmberReed;
import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 水轮由木斗、两道琥珀芦绑带和铜包轴心组成 */
public class WaterWheel extends MachineModule {
    public static final String ID = "water_wheel";

    /** 在创造栏中与轴杆相邻 */
    public WaterWheel() {
        this(ID, "水轮机", "Water Wheel", 20);
    }

    /** 大水轮只改变扫过范围、材料和转速比 */
    protected WaterWheel(String id, String chinese, String english, int order) {
        super(id, chinese, english, order);
    }

    /** 对称的三排配方同时表现轮缘与中轴 */
    @Override
    public void define(RecipeBook book) {
        var wheel = new ShapedRecipe(ID, ID, 1);
        wheel.row("WPW");
        wheel.row("WSW");
        wheel.row("WPW");
        wheel.key("W", "#minecraft:planks");
        wheel.key("P", AmberReed.ID);
        wheel.key("S", DriveShaft.ID);
        book.add(wheel);
    }

    /** 水轮从中轴的任一端供给动力 */
    @Override
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new AxleBlock(this, properties, AxleBlock.Coupling.DRIVER);
    }

    /** 读取水流方向的逻辑只在水轮机上运行 */
    @Override
    protected WheelHub createUnit(BlockPos pos, BlockState state) {
        return new WheelHub(pos, state, WheelChannel.SMALL);
    }
}
