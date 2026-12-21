package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.workbench.WorkbenchFactory;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;

/** 蓝晶装配台的外观、放置属性和装配清单 */
public final class AssemblyBenchBlocks implements BlockModule {
    public static final String ID = "assembly_bench";

    /** 默认显示与门，三个拉杆的位置决定双输入门的种类 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition bench = blocks.add(ID + ".png", "蓝晶装配台", "Sapphire Assembly Bench");
        bench.item.afterItem(ItemTab.FUNCTIONAL_BLOCKS, "minecraft:crafting_table");
        bench.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:crafter");
        bench.strength(2.5F, 6.0F);
        bench.metalSound();
        bench.pistonProof();
        bench.createWith(new WorkbenchFactory(bench.id, AssemblyRecipe.load(), GatePrograms.DEFAULT));
    }
}
