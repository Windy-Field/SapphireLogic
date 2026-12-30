package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.content.item.WorkshopMaterials;
import dev.sapphirelogic.resonance.content.plant.DuskBell;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 晶体谐振器只读取两侧的蓝晶波形，接振荡器或读带机都能工作 */
public final class CrystalResonator extends ProcessingModule {
    // 沿用旧炉子的方块、物品和方块实体编号，升级时保留原位和库存
    public static final String ID = "resonance_kiln";

    /** 在机械磨坊后面展示 */
    public CrystalResonator() {
        super(ID, "晶体谐振器", "Crystal Resonator", 40);
    }

    /** 在玩家放下机器前提示接线方向和第一种材料 */
    @Override
    protected void describeItem(ItemDefinition item) {
        item.lore("左右两侧接蓝晶线，空手右键取成品", "Connect sapphire wire on either side · Use empty-handed to collect");
        item.lore("先试紫水晶碎片和默认档振荡器", "Try an amethyst shard with the default oscillator");
    }

    /** 铜架托起紫晶，两枚蓝晶触点分别装在左右两侧 */
    @Override
    public void define(RecipeBook book) {
        var resonator = new ShapedRecipe(ID, ID, 1);
        resonator.row("CFC");
        resonator.row("TAT");
        resonator.row("DSD");
        resonator.key("C", "minecraft:copper_ingot");
        resonator.key("F", DuskBell.ID);
        resonator.key("T", "sapphirelogic:sapphire_contact");
        resonator.key("A", "minecraft:amethyst_shard");
        resonator.key("D", "minecraft:polished_deepslate");
        resonator.key("S", "sapphirelogic:sapphire");
        book.add(resonator);
    }

    /** 前两种原料接等长方波，玻璃板需要亮三拍、灭一拍 */
    @Override
    protected void processing(ProcessTable table) {
        table.addPulse("resonator/amethyst", WorkshopMaterials.WAFER, 10, 10);
        table.addPulse("resonator/sapphire", WorkshopMaterials.GEM, 5, 5);
        table.addPulse("resonator/glass", WorkshopMaterials.LENS, 30, 10);
    }

    /** 接线方向跟随方块朝向，不接入机械轴 */
    @Override
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new ResonatorBlock(this, properties);
    }

    /** 每台谐振器独立记录接收到的波形 */
    @Override
    protected ResonatorUnit createUnit(BlockPos pos, BlockState state) {
        return new ResonatorUnit(pos, state, processes);
    }
}
