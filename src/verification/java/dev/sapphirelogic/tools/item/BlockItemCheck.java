package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.tools.block.BlockDefinition;

/** 在构建时检查方块物品的设置，不需要启动游戏或加载存档 */
public final class BlockItemCheck {
    /** 使用独立的样品验证背包属性，改动示例蓝宝石不会影响这些检查 */
    public static void main(String[] args) {
        checkCreativeSection();
        checkGroups();
        checkSharedOptions();
        checkSeparateBehaviors();
        checkIncompatibleSettings();
    }

    /** 两版共用的分组规则要覆盖独立物品和方块物品 */
    private static void checkGroups() {
        BlockDefinition delay = new BlockDefinition("delay.png", "延时器", "Delay");
        ItemDefinition flour = new ItemDefinition("flour.png", "小麦粉", "Wheat Flour");
        delay.item.inSection(CreativeSection.TIMING);
        flour.inSection(CreativeSection.PLANTS);
        check(delay.item.category() == CreativeCategory.CIRCUITS, "节拍元件应在电路栏");
        check(flour.category() == CreativeCategory.NATURE, "小麦粉应在自然与装饰栏");
        check(CreativeSection.PROCESSING.category == CreativeCategory.NATURE, "晶体材料应在自然与装饰栏");
        check(CreativeSection.RELICS.category == CreativeCategory.NATURE, "遗迹材料应在自然与装饰栏");
    }

    /** 同一个分组能同时排列物品和方块，同序号保持登记顺序 */
    private static void checkCreativeSection() {
        ItemDefinition gem = new ItemDefinition("gem.png", "宝石", "Gem");
        BlockDefinition lamp = new BlockDefinition("lamp.png", "灯", "Lamp");
        ItemDefinition wire = new ItemDefinition("wire.png", "线", "Wire");
        check(gem.comparePosition(lamp.item) == 0, "未配置的物品应保留登记顺序");
        lamp.item.inSection(CreativeSection.SIGNALS, 10);
        gem.inSection(CreativeSection.MINERALS, 30);
        wire.inSection(CreativeSection.SIGNALS, 5);
        check(gem.category() == CreativeCategory.NATURE, "矿石应独立进入自然与装饰栏");
        check(wire.category() == CreativeCategory.CIRCUITS, "线路必须进入蓝晶电路栏");
        ItemDefinition bench = new ItemDefinition("bench.png", "装配台", "Bench");
        bench.inSection(CreativeSection.MACHINES);
        check(bench.category() == CreativeCategory.MACHINES, "装配台应进入功能机械栏");
        ItemDefinition gate = new ItemDefinition("gate.png", "逻辑门", "Gate");
        gate.inSection(CreativeSection.GATES, 1);
        check(wire.comparePosition(gate) < 0, "同一栏内分组应优先于序号");
        check(wire.comparePosition(lamp.item) < 0, "同组物品的序号没有生效");
        wire.inSection(CreativeSection.SIGNALS);
        check(wire.comparePosition(lamp.item) > 0, "省略序号应追加到组尾");
        try {
            wire.inSection(CreativeSection.SIGNALS, -1);
            throw new AssertionError("负序号必须被拒绝");
        } catch (IllegalArgumentException expected) {
            check(wire.comparePosition(lamp.item) > 0, "错误输入不应污染原分组");
        }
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
        ItemDefinition.LoreLine description = block.item.getLore().get(0);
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
