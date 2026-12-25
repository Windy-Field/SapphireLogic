package dev.sapphirelogic.tools.item;

import dev.sapphirelogic.tools.TextureDefinition;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 每次 add 都创建一份独立的物品设置，生成 JSON 时无需启动 Minecraft
 */
/* 与原版代码的结合在 ItemPropertyFactory.java 中：
    Item.Properties properties = new Item.Properties();
    ItemSettings settings = definition.getSettings(); // 这里得到的就是同一 definition 的共同实例 settings
 */
public final class ItemDefinition extends TextureDefinition {
    private static final int MAX_STACK_SIZE = 99;
    private static final int MAX_LORE_LINES = 256;
    private static final float ONE_TICK_SECONDS = 0.05F;
    private static final TabPosition DEFAULT_ITEM = TabPosition.after(ItemTab.INGREDIENTS, "minecraft:diamond");
    private static final TabPosition DEFAULT_BLOCK = TabPosition.after(ItemTab.BUILDING_BLOCKS, "minecraft:diamond_block");
    private final String folder;
    private final TabPosition defaultPosition;
    private final Map<ItemTab, TabPosition> positions = new EnumMap<>(ItemTab.class);

    /**
     * 四种名称与游戏里的稀有度一一对应
     */
    public enum Rarity {
        COMMON, UNCOMMON, RARE, EPIC
    }

    // 只写 add 的物品不需要额外设置，第一次修改属性时再创建
    private ItemSettings settings;
    private PlacedBlockFactory placement;

    /**
     * 传入贴图路径和两种语言的名称，没填的名称会自动补全
     */
    public ItemDefinition(String path, String chinese, String english) {
        this(path, chinese, english, "item", DEFAULT_ITEM);
    }

    /**
     * 方块物品与放置后的方块共用一张方块贴图
     */
    public static ItemDefinition forBlock(String path, String chinese, String english) {
        return new ItemDefinition(path, chinese, english, "block", DEFAULT_BLOCK);
    }

    /** 默认位置只在完全没有填写创造栏时生效 */
    private ItemDefinition(String path, String chinese, String english, String folder, TabPosition defaultPosition) {
        super(path, chinese, english);
        this.folder = folder;
        this.defaultPosition = defaultPosition;
    }

    /** 将物品放到指定栏的末尾 */
    public void inTab(ItemTab tab) {
        positions.put(tab, TabPosition.atEnd(tab));
    }

    /** 在指定栏中排到参照物之前，参照物填完整 ID */
    public void beforeItem(ItemTab tab, String itemId) {
        positions.put(tab, TabPosition.before(tab, itemId));
    }

    /** 在指定栏中排到参照物之后，参照物填完整 ID */
    public void afterItem(ItemTab tab, String itemId) {
        positions.put(tab, TabPosition.after(tab, itemId));
    }

    /**
     * 指定用这件物品右键地面时放置的方块，普通材料不用调用
     */
    public void placeAs(PlacedBlockFactory factory) {
        if (!folder.equals("item") || placement != null) {
            throw new IllegalArgumentException(id + " 已有对应的方块");
        }
        placement = factory;
    }

    /**
     * 注册时读取放置方式，没有指定时保留普通物品的行为
     */
    public PlacedBlockFactory getPlacement() {
        return placement;
    }

    /**
     * 设置一格背包最多放几个，普通物品不填时为 64
     */
    public void stacksTo(int count) {
        if (count < 1 || count > MAX_STACK_SIZE) {
            throw new IllegalArgumentException(id + " 的堆叠上限应在 1 到 " + MAX_STACK_SIZE + " 之间");
        }
        edit().stackSize = count;
    }

    /**
     * 让掉在地上的物品能抵抗火焰和岩浆
     */
    public void fireResistant() {
        edit().resistsFire = true;
    }

    /**
     * 设置稀有度，例如 EPIC 会让普通物品名显示为浅紫色
     */
    public void rarity(Rarity value) {
        edit().rarity = value;
    }

    /**
     * true 显示附魔闪光，false 隐藏闪光，不会增加或删除真实附魔
     */
    public void glint(boolean visible) {
        edit().glint = visible;
    }

    /**
     * 在物品提示里追加一行说明，所有语言使用相同的文字
     */
    public void lore(String text) {
        lore(text, text);
    }

    /**
     * 分别填写一行中文和英文说明，多次调用就能显示多行
     */
    public void lore(String chinese, String english) {
        ItemSettings options = edit();
        if (options.lore.size() >= MAX_LORE_LINES) {
            throw new IllegalArgumentException(id + " 的说明最多 " + MAX_LORE_LINES + " 行");
        }
        int number = options.lore.size() + 1;
        LoreLine line = new LoreLine(id, number, chinese, english);
        options.lore.add(line);
    }

    /**
     * 隐藏整个悬停提示，包括物品名和 lore 添加的说明
     */
    public void hideTooltip() {
        edit().hideTooltip = true;
    }

    /**
     * 设置食物恢复的饥饿值和饱和度系数，2 点饥饿值相当于一个完整的鸡腿图标
     */
    public void food(int nutrition, float saturationModifier) {
        if (nutrition < 0 || !Float.isFinite(saturationModifier) || saturationModifier < 0) {
            throw new IllegalArgumentException(id + " 的饥饿值和饱和度系数都应为非负数");
        }
        ItemSettings options = edit();
        options.nutrition = nutrition;
        options.saturationModifier = saturationModifier;
    }

    /**
     * 搭配 food 使用，让玩家在饥饿值已满时也能吃
     */
    public void alwaysEdible() {
        edit().alwaysEdible = true;
    }

    /**
     * 使用喝水动作和声音，搭配 food 还能恢复饥饿值
     */
    public void drink() {
        edit().drink = true;
    }

    /**
     * 设置吃完或喝完需要几秒，0 表示立即完成
     */
    public void consumeSeconds(float seconds) {
        if (!Float.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException(id + " 的食用时间必须是非负数");
        }
        edit().consumeSeconds = seconds;
    }

    /**
     * 使用成功后冷却几秒，普通材料仍需搭配食用等可触发的行为
     */
    public void useCooldown(float seconds) {
        if (!Float.isFinite(seconds) || seconds < ONE_TICK_SECONDS) {
            throw new IllegalArgumentException(id + " 的冷却时间至少为一个游戏刻，即 0.05 秒");
        }
        edit().cooldownSeconds = seconds;
    }

    /**
     * 设置村民计算食物储备时每份物品的食物点数
     */
    public void villagerFood(int nutrition) {
        if (nutrition < 1) {
            throw new IllegalArgumentException(id + " 的村民食物点数必须大于 0");
        }
        edit().villagerNutrition = nutrition;
    }

    /**
     * 设置最大耐久度，带耐久的物品只能单个存放
     */
    public void durability(int value) {
        if (value < 1) {
            throw new IllegalArgumentException(id + " 的耐久度必须大于 0");
        }
        edit().maxDamage = value;
    }

    /**
     * 搭配 durability 使用，阻止物品因耐久损耗而损坏
     */
    public void unbreakable() {
        edit().unbreakable = true;
    }

    /**
     * 设置附魔能力值，能获得哪些附魔仍由游戏规则和物品标签决定
     */
    public void enchantable(int value) {
        if (value < 1) {
            throw new IllegalArgumentException(id + " 的附魔能力值必须大于 0");
        }
        edit().enchantability = value;
    }

    /**
     * 设置铁砧的初始额外费用，实际总价还与操作内容有关
     */
    public void repairCost(int levels) {
        if (levels < 0) {
            throw new IllegalArgumentException(id + " 的铁砧额外费用不能为负数");
        }
        edit().repairCost = levels;
    }

    /**
     * 设置主手攻击伤害的加减值，例如 5 表示在玩家原有伤害上再加 5 点
     */
    public void attackDamageBonus(double bonus) {
        if (!Double.isFinite(bonus)) {
            throw new IllegalArgumentException(id + " 的攻击伤害加成必须是有限数值");
        }
        edit().attackDamageBonus = bonus;
    }

    /**
     * 设置主手攻击速度的加减值，负数会降低攻击速度
     */
    public void attackSpeedBonus(double bonus) {
        if (!Double.isFinite(bonus)) {
            throw new IllegalArgumentException(id + " 的攻击速度加成必须是有限数值");
        }
        edit().attackSpeedBonus = bonus;
    }

    /**
     * 检查当前物品的属性组合，错误消息会指出具体物品
     */
    public void validate() {
        if (settings != null) {
            settings.validate(id);
        }
    }

    /**
     * 返回需要写进中英文语言文件的各行说明
     */
    public List<LoreLine> getLore() {
        if (settings == null) {
            return List.of();
        }
        return List.copyOf(settings.lore);
    }

    /**
     * 返回注册时要用的设置，普通材料没有自定义属性时返回 null
     */
    ItemSettings getSettings() {
        return settings;
    }

    /** 每个栏目只保存最后一次设置，其他栏的位置互不影响 */
    List<TabPosition> getTabPositions() {
        if (positions.isEmpty()) {
            return List.of(defaultPosition);
        }
        return List.copyOf(positions.values());
    }

    /**
     * 每件物品只创建一份设置，后面的属性都写进同一个对象
     */
    private ItemSettings edit() {
        if (settings == null) {
            settings = new ItemSettings();
        }
        return settings;
    }

    /**
     * 返回普通物品或方块物品的贴图子目录
     */
    @Override
    public String textureFolder() {
        return folder;
    }

    /**
     * 保存一行说明和它的翻译键，让游戏和资源生成器使用同一个键
     */
    public static final class LoreLine {
        public final String chinese;
        public final String english;
        private final String suffix;

        /**
         * 根据物品名和行号区分同一件物品的多行说明
         */
        private LoreLine(String id, int number, String chinese, String english) {
            this.suffix = id + ".lore." + number;
            this.chinese = chinese;
            this.english = english;
        }

        /**
         * 用模组 ID 补全翻译键，例如 item.sapphirelogic.sapphire.lore.1
         */
        public String translationKey(String namespace) {
            return "item." + namespace + "." + suffix;
        }
    }
}
