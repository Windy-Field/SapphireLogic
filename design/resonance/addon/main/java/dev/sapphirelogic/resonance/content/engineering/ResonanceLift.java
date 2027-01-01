package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.content.plant.Windplume;
import dev.sapphirelogic.resonance.tools.engineering.MachineEntity;
import dev.sapphirelogic.resonance.tools.engineering.MachineModule;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** 升降台的机头嵌在平台前缘，蓝色箭头朝外，轿厢在平台外侧上下运行 */
public final class ResonanceLift extends MachineModule {
    public static final String ID = "resonance_lift";

    /** 配置独立创造栏中的机型顺序 */
    public ResonanceLift() {
        super(ID, "谐振升降台", "Resonance Lift", 60);
    }

    /** 两束风羽草减振，编译码器读取四角的楼层信号 */
    @Override
    public void define(RecipeBook book) {
        var lift = new ShapedRecipe(ID, ID, 1);
        lift.row("FDF");
        lift.row("ABA");
        lift.row("CTC");
        lift.key("B", "sapphirelogic:sapphire_codec");
        lift.key("D", "sapphirelogic:sapphire_dust");
        lift.key("F", Windplume.ID);
        lift.key("A", DriveShaft.ID);
        lift.key("C", "minecraft:copper_ingot");
        lift.key("T", "sapphirelogic:sapphire_contact");
        book.add(lift);
    }

    /** 注册随行的可乘坐轿厢，乘客下车后由服务器收回 */
    @Override
    public void bind() {
        super.bind();
        LiftCar.register();
        LiftChoice.register();
    }

    /** 机头读取接线或搭乘者自己选择的楼层 */
    @Override
    protected MachineEntity createUnit(BlockPos pos, BlockState state) {
        return new LiftStation(pos, state);
    }
}
