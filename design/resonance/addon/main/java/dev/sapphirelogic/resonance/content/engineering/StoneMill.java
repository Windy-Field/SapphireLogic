package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.tools.engineering.AxleBlock;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.resonance.tools.engineering.Processor;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 机械磨坊处理农作物、砂石和天然晶体 */
public final class StoneMill extends ProcessingModule {
    public static final String ID = "stone_mill";

    /** 机器放在水轮后面，方便从同一页取用 */
    public StoneMill() {
        super(ID, "机械磨坊", "Rotary Mill", 30);
    }

    /** 两片磨石夹住木轴，铜圈保护两端 */
    @Override
    public void define(RecipeBook book) {
        var mill = new ShapedRecipe(ID, ID, 1);
        mill.row(" S ");
        mill.row("CAC");
        mill.row("SSS");
        mill.key("S", "minecraft:stone");
        mill.key("C", "minecraft:copper_ingot");
        mill.key("A", DriveShaft.ID);
        book.add(mill);
    }

    /** 蓝宝石投入机械磨坊比手工研磨多出两份粉，不能把粉压回宝石 */
    @Override
    protected void processing(ProcessTable table) {
        table.add("mill/grain", WorkshopMaterials.FLOUR, 1, 40);
        table.add("mill/sapphire", "sapphirelogic:sapphire_dust", 6, 100);
        table.add("mill/cobblestone", "minecraft:gravel", 1, 50);
        table.add("mill/gravel", "minecraft:sand", 1, 50);
        table.add("mill/reeds", "minecraft:string", 1, 30);
    }

    /** 磨盘两侧的轴承可以接入同一根轴 */
    @Override
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new AxleBlock(this, properties, AxleBlock.Coupling.SIDE);
    }

    /** 每个磨坊单独记录停机状态和磨制进度 */
    @Override
    protected Processor createUnit(BlockPos pos, BlockState state) {
        return new Processor(pos, state, processes);
    }
}
