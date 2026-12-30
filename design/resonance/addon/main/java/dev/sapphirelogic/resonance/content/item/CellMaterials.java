package dev.sapphirelogic.resonance.content.item;

import dev.sapphirelogic.resonance.tools.content.ValleyMaterials;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import net.minecraft.world.item.Item;

/** 独立登记可充电物品，普通材料仍然使用原版物品工厂 */
public final class CellMaterials implements ValleyMaterials, RecipeModule {
    public static final String ID = "sapphire_cell";
    public static final String WIRE = "#sapphirelogic_resonance:power/copper_wire";

    /** 单节存放，避免一叠物品同时改变电量 */
    @Override
    public void define(ItemCatalog items) {
        var cell = items.add(ID + ".png", "蓝晶电池", "Sapphire Cell");
        cell.inSection(CreativeSection.MACHINES, 75);
        cell.stacksTo(1);
    }

    /** 铜帽夹住蓝宝石，两侧绕精铜丝 */
    @Override
    public void define(RecipeBook book) {
        var recipe = new ShapedRecipe(ID, ID, 1);
        recipe.row(" C ");
        recipe.row("WSW");
        recipe.row(" C ");
        recipe.key("C", "minecraft:copper_ingot");
        recipe.key("S", "sapphirelogic:sapphire");
        recipe.key("W", WIRE);
        book.add(recipe);
    }

    /** 在公共物品属性上补充储电行为 */
    @Override
    public Item create(Item.Properties properties) {
        return new SapphireCell(properties);
    }
}
