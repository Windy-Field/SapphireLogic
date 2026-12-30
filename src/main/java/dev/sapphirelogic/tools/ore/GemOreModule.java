package dev.sapphirelogic.tools.ore;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagModule;

/** 普通与深层矿石共用一种宝石，矿脉分布和掉落分别配置 */
public abstract class GemOreModule implements BlockModule, TagModule {
    public final String material;
    public final String stoneOre;
    public final String deepOre;
    private final String chinese;
    private final String english;
    private final int particleColor;

    /** 统一推导两种矿石的名称，让方块、物品和世界生成使用相同的 ID */
    protected GemOreModule(String material, String chinese, String english, int particleColor) {
        this.material = material;
        this.stoneOre = material + "_ore";
        this.deepOre = "deepslate_" + stoneOre;
        this.chinese = chinese;
        this.english = english;
        this.particleColor = particleColor;
    }

    /** 普通和深层矿石在独立栏中相邻显示 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition stone = blocks.add(stoneOre + ".png", chinese + "矿石", english + " Ore");
        stone.strength(3.0F, 3.0F);
        stone.mapColor(11);
        stone.item.inSection(CreativeSection.MINERALS, 10);
        configure(stone, false);

        BlockDefinition deep = blocks.add(deepOre + ".png", "深层" + chinese + "矿石", "Deepslate " + english + " Ore");
        deep.strength(4.5F, 3.0F);
        deep.mapColor(59);
        deep.item.inSection(CreativeSection.MINERALS, 20);
        configure(deep, true);
    }

    /** 两种石质分别加入通用矿石标签，配方只使用自己的矿石组 */
    @Override
    public void define(TagCatalog tags) {
        tags.orePair(material, stoneOre, deepOre);
        tags.addBlockAndItem("c:ore_rates/singular", stoneOre);
        tags.addBlockAndItem("c:ore_rates/singular", deepOre);
    }

    /** 让原有方块工具统一处理物品登记、铁镐要求和采集标签 */
    private void configure(BlockDefinition ore, boolean deep) {
        ore.requiresIronPickaxe();
        ore.createWith(new OreFactory(deep, particleColor));
    }
}
