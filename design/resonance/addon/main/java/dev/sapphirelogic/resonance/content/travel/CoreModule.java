package dev.sapphirelogic.resonance.content.travel;

import dev.sapphirelogic.resonance.content.item.CoreFragment;
import dev.sapphirelogic.resonance.tools.content.ValleyModule;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;

/** 只有组合版登记门芯，主世界就能取得首次传送所需的全部材料 */
public final class CoreModule implements ValleyModule {
    public static final String ID = "resonance_core";

    /** 门芯本身有微光，必须留在祭坛中心，不能被活塞推出 */
    @Override
    public void define(BlockCatalog catalog) {
        BlockDefinition core = catalog.add(ID + ".png", "共鸣门芯", "Resonance Core");
        core.item.inSection(CreativeSection.RELICS, 20);
        core.strength(3.0F, 6.0F);
        core.lightLevel(7);
        core.sound(BlockDefinition.Sound.COPPER);
        core.noMobSpawning();
        core.noRedstoneConduction();
        core.pistonProof();
        core.createWith(ResonanceCore::new);
    }

    /** 四颗蓝宝石固定在角上，紫水晶和蓝晶触点夹住唯一的遗迹碎片 */
    @Override
    public void define(RecipeBook book) {
        ShapedRecipe core = new ShapedRecipe(ID, ID, 1);
        core.row("SAS");
        core.row("CFC");
        core.row("SAS");
        // 配方书在拾取碎片后解锁
        core.key("F", CoreFragment.ID);
        core.key("S", "sapphirelogic:sapphire");
        core.key("A", "minecraft:amethyst_shard");
        core.key("C", "sapphirelogic:sapphire_contact");
        book.add(core);
    }
}
