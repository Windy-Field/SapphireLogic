package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 像红石一样掉粉的矿物。每种材料只需提供名称、粉末和颜色 */
public abstract class DustOreModule implements BlockModule, TagModule {
    public final String material;
    public final String stoneOre;
    public final String deepOre;
    public final String dust;
    private final String chinese;
    private final String english;
    private final int particleColor;

    /** 统一推导两种矿石的名称，让方块、物品和世界生成使用相同的 ID */
    protected DustOreModule(String material, String chinese, String english, String dust, int particleColor) {
        this.material = material;
        this.stoneOre = material + "_ore";
        this.deepOre = "deepslate_" + stoneOre;
        this.dust = dust;
        this.chinese = chinese;
        this.english = english;
        this.particleColor = particleColor;
    }

    /** 两种矿石都排在自然方块栏的红石矿石组之后 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition stone = blocks.add(stoneOre + ".png", chinese + "矿石", english + " Ore");
        stone.strength(3.0F, 3.0F);
        stone.mapColor(11);
        stone.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_ore");
        configure(stone, false);

        BlockDefinition deep = blocks.add(deepOre + ".png", "深层" + chinese + "矿石", "Deepslate " + english + " Ore");
        deep.strength(4.5F, 3.0F);
        deep.mapColor(59);
        configure(deep, true);
    }

    /** 两种石质分别加入通用矿石标签，配方只使用自己的矿石组 */
    @Override
    public void define(TagCatalog tags) {
        tags.orePair(material, stoneOre, deepOre);
        tags.addBlockAndItem("c:ore_rates/dense", stoneOre);
        tags.addBlockAndItem("c:ore_rates/dense", deepOre);
    }

    /** 让原有方块工具统一处理物品登记、铁镐要求和采集标签 */
    private void configure(BlockDefinition ore, boolean deep) {
        ore.requiresIronPickaxe();
        ore.item.afterItem(ItemTab.NATURAL_BLOCKS, "minecraft:deepslate_redstone_ore");
        ore.createWith(new OreFactory(deep, particleColor));
    }
}
