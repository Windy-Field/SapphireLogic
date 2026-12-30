package dev.sapphirelogic.resonance.content.item;

import dev.sapphirelogic.resonance.tools.content.ValleyMaterials;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.ShapedRecipe;
import dev.sapphirelogic.tools.recipe.ShapelessRecipe;

/** 水磨出面粉，晶体谐振器加工晶片、蓝宝石和镜片 */
public final class WorkshopMaterials implements ValleyMaterials, RecipeModule {
    public static final String FLOUR = "flour";
    // 沿用紫晶砂的物品编号，让旧库存直接成为可用的晶片
    public static final String WAFER = "amethyst_grit";
    public static final String GEM = "resonant_sapphire";
    public static final String LENS = "resonant_lens";

    /** 小麦粉排在植物后面，三种晶体材料紧跟矿物 */
    @Override
    public void define(ItemCatalog items) {
        var flour = items.add(FLOUR + ".png", "小麦粉", "Wheat Flour");
        flour.inSection(CreativeSection.PLANTS, 40);
        flour.lore("在熔炉或烟熏炉里烤成面包", "Bake into bread in a furnace or smoker");
        var wafer = items.add(WAFER + ".png", "谐振晶片", "Resonant Wafer");
        wafer.inSection(CreativeSection.PROCESSING, 50);
        wafer.lore("替代紫水晶碎片，一次合成两台振荡器", "Use instead of an amethyst shard to make two oscillators");
        var gem = items.add(GEM + ".png", "谐振蓝宝石", "Resonant Sapphire");
        gem.inSection(CreativeSection.PROCESSING, 55);
        gem.lore("与谐振透镜和两份荧石粉合成两盏指示灯", "Combine with a resonant lens and two glowstone dust for two lamps");
        var lens = items.add(LENS + ".png", "谐振透镜", "Resonant Lens");
        lens.inSection(CreativeSection.PROCESSING, 60);
        lens.lore("玻璃板 · 纸带 1101 1101 · 每拍 10 刻", "Glass pane · Tape 1101 1101 · 10 ticks per beat");
    }

    /** 两种原版炉子都能烤面包，烟熏炉用时减半 */
    @Override
    public void define(RecipeBook book) {
        book.add(new BreadRecipe("bread_from_flour", "minecraft:smelting"));
        book.add(new BreadRecipe("smoked_bread", "minecraft:smoking"));
        addOscillators(book);
        addLamps(book);
    }

    /** 晶片能做两台振荡器，第一台仍可用普通紫水晶碎片制作 */
    private void addOscillators(RecipeBook book) {
        var clocks = new ShapedRecipe("paired_oscillators", "sapphirelogic:amethyst_oscillator", 2);
        clocks.row(" A ");
        clocks.row("WDW");
        clocks.row("SSS");
        clocks.key("A", WAFER);
        clocks.key("W", "sapphirelogic:copper_wire");
        clocks.key("D", "sapphirelogic:sapphire_dust");
        clocks.key("S", "minecraft:stone");
        book.add(clocks);
    }

    /** 谐振透镜把两份荧石粉的光分给两盏指示灯 */
    private void addLamps(RecipeBook book) {
        var lamps = new ShapelessRecipe("focused_lamps", "sapphirelogic:sapphire_lamp", 2);
        lamps.add(LENS);
        lamps.add(GEM);
        lamps.add("minecraft:glowstone_dust", 2);
        book.add(lamps);
    }
}
