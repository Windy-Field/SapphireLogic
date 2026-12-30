package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.content.plant.AmberReed;
import dev.sapphirelogic.resonance.tools.engineering.MachineModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** 架在三格宽水道上方的卷闸机，控制器拆除时会收走它自己的挡水片 */
public final class SluiceGate extends MachineModule {
    public static final String ID = "sluice_gate";

    /** 放在水力机械和升降台之间 */
    public SluiceGate() {
        super(ID, "机械水闸", "Mechanical Sluice", 50);
    }

    /** 铜轴卷起用芦绳串联的木闸板 */
    @Override
    public void define(RecipeBook book) {
        var gate = new ShapedRecipe(ID, ID, 1);
        gate.row("CAC");
        gate.row("RWR");
        gate.row("WWW");
        gate.key("A", DriveShaft.ID);
        gate.key("W", "#minecraft:planks");
        gate.key("C", "minecraft:copper_ingot");
        gate.key("R", AmberReed.ID);
        book.add(gate);
    }

    /** 挡水片只用于水流和碰撞判定，不生成单独的物品 */
    @Override
    public void bind() {
        super.bind();
        GatePanel.register();
    }

    /** 每个控制器管理正下方三列两行的闸板 */
    @Override
    protected GateUnit createUnit(BlockPos pos, BlockState state) {
        return new GateUnit(pos, state);
    }
}
