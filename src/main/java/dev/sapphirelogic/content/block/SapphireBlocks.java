package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.signal.SapphireSource;

/**
 * 蓝宝石块配置，新增其他方块时可以复制这个类并改名
 */
public final class SapphireBlocks implements BlockModule {
    /**
     * 【接口固定】同时设置放置后的方块和背包物品，贴图放在 textures/block 下
     */
    @Override
    public void define(BlockCatalog blocks) {
        // 【蓝宝石块】一条记录同时设置背包物品和世界方块
        BlockDefinition sapphireBlock = blocks.add("sapphire_block.png", "蓝宝石块", "Block of Sapphire");

        // 【创造栏】建筑方块栏跟在钻石块后面，红石栏跟在红石块后面
        sapphireBlock.item.afterItem(ItemTab.BUILDING_BLOCKS, "minecraft:diamond_block");
        sapphireBlock.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_block");

        // 【背包里的方块】修改下面的 64 即可改变每组数量
        sapphireBlock.item.stacksTo(64);
        // sapphireBlock.item.fireResistant();
        // sapphireBlock.item.glint(true);
        // sapphireBlock.item.rarity(ItemDefinition.Rarity.EPIC);
        // sapphireBlock.item.lore("由九颗蓝宝石合成", "Made from nine sapphires");

        // 【放在地上的方块】硬度和爆炸抗性与原版钻石块相同
        sapphireBlock.strength(5.0F, 6.0F);
        sapphireBlock.mapColor(25); // 原版地图上的蓝色
        sapphireBlock.metalSound();
        sapphireBlock.requiresIronPickaxe();
        // 原来的蓝宝石块同时是常开电源，不需要另做一个电源物品
        sapphireBlock.createWith(new SapphireSource.Factory());

        // 合成蓝宝石块看 SapphireBlockRecipes，拆回蓝宝石看 SapphireRecipes
        // 需要组合反弹和摔落保护时，去掉下面两行开头的两个斜杠
        // sapphireBlock.bounceRestitution(1.0F);
        // sapphireBlock.fallDistanceReduction(1.0F);

        // 下面两行可以单独试，第一行让地面像冰一样滑，第二行禁止活塞推动
        // sapphireBlock.friction(0.98F);
        // sapphireBlock.pistonProof();

        // 亮度范围为 0 至 15
        sapphireBlock.lightLevel(7);
    }
}
