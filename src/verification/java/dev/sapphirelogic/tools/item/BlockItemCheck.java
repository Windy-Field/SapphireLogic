package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.tools.block.BlockDefinition;

/** 在构建时检查方块物品的设置，不需要启动游戏或加载存档 */
public final class BlockItemCheck {
    /** 使用独立的样品验证背包属性，改动示例蓝宝石不会影响这些检查 */
    public static void main(String[] args) {
        checkTabPositions();
        checkMultipleTabs();
        checkInvalidAnchor();
        checkSharedOptions();
        checkSeparateBehaviors();
        checkIncompatibleSettings();
    }

    /** 没有选择创造栏时，普通物品和方块物品仍使用各自原来的位置 */
    private static void checkTabPositions() {
        ItemDefinition gem = new ItemDefinition("gem.png", "宝石", "Gem");
        BlockDefinition block = new BlockDefinition("lamp.png", "灯", "Lamp");
        TabPosition gemPosition = gem.getTabPositions().getFirst();
        TabPosition blockPosition = block.item.getTabPositions().getFirst();
        check(gemPosition.getTab() == ItemTab.INGREDIENTS, "材料默认分类错误");
        check("minecraft:diamond".equals(gemPosition.getAnchor()), "材料默认位置错误");
        check(blockPosition.getTab() == ItemTab.BUILDING_BLOCKS, "方块默认分类错误");
        check("minecraft:diamond_block".equals(blockPosition.getAnchor()), "方块默认位置错误");

        // 指定栏尾时不沿用默认的钻石或钻石块位置
        gem.inTab(ItemTab.INGREDIENTS);
        block.item.inTab(ItemTab.BUILDING_BLOCKS);
        check(gem.getTabPositions().getFirst().getAnchor() == null, "原材料栏末尾设置失效");
        check(block.item.getTabPositions().getFirst().getAnchor() == null, "建筑方块栏末尾设置失效");
        check(gem.getTabPositions().size() == 1, "同一个栏不应登记两次");
    }

    /** 多个栏独立设置，同一栏再次设置只替换该栏的位置 */
    private static void checkMultipleTabs() {
        BlockDefinition block = new BlockDefinition("lamp.png", "灯", "Lamp");
        ItemDefinition lamp = block.item;
        lamp.beforeItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_lamp");
        check(lamp.getTabPositions().size() == 1, "不应保留未选择的建筑方块栏");
        TabPosition first = lamp.getTabPositions().getFirst();
        check(first.getTab() == ItemTab.REDSTONE_BLOCKS && first.isBeforeAnchor(), "红石栏前置设置失效");

        lamp.afterItem(ItemTab.BUILDING_BLOCKS, "minecraft:diamond_block");
        lamp.inTab(ItemTab.REDSTONE_BLOCKS);
        lamp.afterItem(ItemTab.REDSTONE_BLOCKS, "sapphirelogic:sapphire");
        check(lamp.getTabPositions().size() == 2, "同栏设置重复或跨栏设置丢失");
        for (TabPosition position : lamp.getTabPositions()) {
            if (position.getTab() == ItemTab.REDSTONE_BLOCKS) {
                check("sapphirelogic:sapphire".equals(position.getAnchor()), "红石栏的参照物未更新");
                check(!position.isBeforeAnchor(), "最后一次设置应当排在后面");
            } else {
                check(position.getTab() == ItemTab.BUILDING_BLOCKS, "建筑方块栏丢失");
                check("minecraft:diamond_block".equals(position.getAnchor()), "其他栏的位置被覆盖");
            }
        }
        check(lamp.getSettings() == null, "调整位置不应改变物品属性");
    }

    /** 无效的参照物不能覆盖上一次正确的设置 */
    private static void checkInvalidAnchor() {
        ItemDefinition wire = new ItemDefinition("wire.png", "线", "Wire");
        wire.inTab(ItemTab.REDSTONE_BLOCKS);
        try {
            wire.afterItem(ItemTab.REDSTONE_BLOCKS, "红石粉");
        } catch (IllegalArgumentException error) {
            check(wire.getTabPositions().getFirst().getAnchor() == null, "错误输入不应改变位置");
            return;
        }
        throw new AssertionError("没有拒绝错误的物品 ID");
    }

    /** 核对普通物品和方块物品都能配置堆叠、闪光、稀有度、防火和说明 */
    private static void checkSharedOptions() {
        ItemDefinition gem = new ItemDefinition("gem.png", "宝石", "Gem");
        BlockDefinition block = new BlockDefinition("gem_block.png", "宝石块", "Gem Block");
        BlockDefinition plain = new BlockDefinition("plain.png", "普通块", "Plain");
        gem.stacksTo(32);
        block.item.stacksTo(16);
        block.item.fireResistant();
        block.item.glint(true);
        block.item.rarity(ItemDefinition.Rarity.EPIC);
        block.item.lore("中文说明", "English description");
        block.item.validate();

        ItemSettings options = block.item.getSettings();
        check(options.stackSize == 16, "方块物品的堆叠上限丢失");
        check(options.resistsFire && options.glint, "方块物品的防火或闪光设置丢失");
        check(options.rarity == ItemDefinition.Rarity.EPIC, "稀有度丢失");
        check(block.id.equals(block.item.id), "方块和物品的 ID 不一致");
        check(block.item.modelTexture().equals("block/gem_block"), "方块物品错误地使用了普通物品贴图");
        ItemDefinition.LoreLine description = block.item.getLore().getFirst();
        check(description.chinese.equals("中文说明"), "中文说明丢失");
        check(description.english.equals("English description"), "英文说明丢失");
        check(gem.getSettings().stackSize == 32, "普通物品被方块的设置影响");
        check(plain.item.getSettings() == null, "默认方块继承了其他方块的设置");
    }

    /** 世界里的不可挖掘与背包里的耐久保护相互独立 */
    private static void checkSeparateBehaviors() {
        BlockDefinition block = new BlockDefinition("solid.png", "坚固块", "Solid");
        block.unbreakable();
        check(block.item.getSettings() == null, "世界属性不应更改背包物品");
        block.stacksTo(8);
        check(block.item.getSettings().stackSize == 8, "堆叠简写未作用于背包物品");
    }

    /** 确保方块物品也会拒绝同时设置耐久和多件堆叠 */
    private static void checkIncompatibleSettings() {
        BlockDefinition block = new BlockDefinition("invalid.png", "测试块", "Test");
        block.item.durability(100);
        block.item.stacksTo(16);
        try {
            block.item.validate();
        } catch (IllegalArgumentException error) {
            check(error.getMessage().contains(block.id), "属性错误没有提示具体方块");
            return;
        }
        throw new AssertionError("没有发现耐久与堆叠设置冲突");
    }

    /** 检查不通过时停止构建，指出丢失的功能 */
    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
