package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** 村庄水车和玩家自建的大轮使用同一个可拆装的轮心 */
public final class MillWheel extends WaterWheel {
    public static final String LARGE_ID = "mill_wheel";

    /** 机械组中紧跟小水轮 */
    public MillWheel() {
        super(LARGE_ID, "磨坊大水轮", "Overshot Mill Wheel", 25);
    }

    /** 给小轮加装八根原木梁，使用无需剥皮的常见木料 */
    @Override
    public void define(RecipeBook book) {
        var wheel = new ShapedRecipe(LARGE_ID, LARGE_ID, 1);
        wheel.row("LLL");
        wheel.row("LWL");
        wheel.row("LLL");
        wheel.key("W", WaterWheel.ID);
        wheel.key("L", "#minecraft:logs");
        book.add(wheel);
    }

    /** 半径六格，厚三格，中轴可以接驳普通传动轴 */
    @Override
    protected WheelHub createUnit(BlockPos pos, BlockState state) {
        return new WheelHub(pos, state, WheelChannel.LARGE);
    }
}
