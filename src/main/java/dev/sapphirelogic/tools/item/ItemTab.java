package dev.sapphirelogic.tools.item;

/** 可在登记处选择的原版创造栏类型，特殊页面由游戏自己管理 */
public enum ItemTab {
    BUILDING_BLOCKS("building_blocks"),           // 建筑方块
    COLORED_BLOCKS("colored_blocks"),             // 染色方块
    NATURAL_BLOCKS("natural_blocks"),             // 自然方块
    FUNCTIONAL_BLOCKS("functional_blocks"),       // 功能方块
    REDSTONE_BLOCKS("redstone_blocks"),           // 红石方块
    TOOLS_AND_UTILITIES("tools_and_utilities"),   // 工具与实用物品
    COMBAT("combat"),                             // 战斗用品
    FOOD_AND_DRINKS("food_and_drinks"),           // 食物与饮品
    INGREDIENTS("ingredients"),                   // 原材料
    SPAWN_EGGS("spawn_eggs");                     // 刷怪蛋

    final String path;

    /** 保存原版创造栏使用的名称 */
    ItemTab(String path) {
        this.path = path;
    }
}
