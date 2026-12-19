package dev.rubylogic.content.block;

import dev.rubylogic.tools.block.BlockCatalog;
import dev.rubylogic.tools.block.BlockDefinition;
import dev.rubylogic.tools.block.BlockModule;
import dev.rubylogic.tools.item.ItemTab;

/** 红晶块配置，新增其他方块时可以复制这个类并改名 */
public final class RubyBlocks implements BlockModule {
    /** 【接口固定】同时设置放置后的方块和背包物品，贴图放在 textures/block 下 */
    @Override
    public void define(BlockCatalog blocks) {
        // 【红晶块】一条记录同时设置背包物品和世界方块
        BlockDefinition rubyBlock = blocks.add("ruby_block.png", "红晶块", "Ruby Crystal Block");

        // 【创造栏】建筑方块栏跟在钻石块后面，红石栏跟在红晶后面
        rubyBlock.item.afterItem(ItemTab.BUILDING_BLOCKS, "minecraft:diamond_block");
        rubyBlock.item.afterItem(ItemTab.REDSTONE_BLOCKS, "rubylogic:ruby");

        // 【背包里的方块】修改下面的 64 即可改变每组数量
        rubyBlock.item.stacksTo(64);
        // rubyBlock.item.fireResistant();
        // rubyBlock.item.glint(true);
        // rubyBlock.item.rarity(ItemDefinition.Rarity.EPIC);
        // rubyBlock.item.lore("由九颗红晶合成", "Made from nine ruby crystals");

        // 【放在地上的方块】硬度和爆炸抗性与原版钻石块相同
        rubyBlock.strength(5.0F, 6.0F);
        rubyBlock.mapColor(28); // 原版地图上的红色
        rubyBlock.metalSound();
        rubyBlock.requiresIronPickaxe();

        // 红晶块的两条合成配方在 content/recipe/RubyRecipes.java 中
        // 需要组合反弹和摔落保护时，去掉下面两行开头的两个斜杠
        // rubyBlock.bounceRestitution(1.0F);
        // rubyBlock.fallDistanceReduction(1.0F);

        // 下面两行可以单独试，第一行让地面像冰一样滑，第二行禁止活塞推动
        // rubyBlock.friction(0.98F);
        // rubyBlock.pistonProof();

        // 想让红晶块发光，去掉下一行开头的两个斜杠，亮度范围为 0 至 15
        // rubyBlock.lightLevel(12);
    }
}
