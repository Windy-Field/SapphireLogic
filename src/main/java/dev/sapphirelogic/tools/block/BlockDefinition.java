package dev.sapphirelogic.tools.block;

import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;

/** 一份方块配置包含一个背包物品，世界里的方块和背包物品共用 ID */
public final class BlockDefinition {
    private static final int MAX_LIGHT = 15;
    private static final int LAST_MAP_COLOR = 61;
    public final String id;
    public final ItemDefinition item; //  体现聚合关系
    int mapColor = 11; // 石头的地图颜色
    float hardness = 1.5F;
    float resistance = 6.0F;
    int light;
    float friction = 0.6F;
    float speed = 1.0F;
    float jump = 1.0F;
    float bounce;
    float cushioning;
    boolean falling;
    PlacedBlockFactory factory;
    boolean noCollision;
    boolean noOcclusion;
    boolean noParticles;
    boolean replaceable;
    boolean ignitedByLava;
    boolean noSpawning;
    boolean noConduction;
    Sound sound = Sound.STONE;
    Piston piston = Piston.PUSH_PULL;
    private Pickaxe pickaxe = Pickaxe.NONE;
    private boolean noDrops;
    private String materialId;

    /** 对应原版的方块音效组，SILENT 表示不使用方块音效 */
    public enum Sound {
        STONE, METAL, WOOD, GLASS, GRASS, WOOL, SAND, SNOW, SLIME_BLOCK, HONEY_BLOCK, COPPER, SILENT
    }

    /** 活塞可推拉、不可移动和被推时破坏三种行为 */
    enum Piston {
        PUSH_PULL, IMMOVEABLE, POPPED
    }

    /** 采集等级同时决定游戏里的工具要求和生成的挖掘标签 */
    public enum Pickaxe {
        NONE(null),
        STONE("minecraft:needs_stone_tool"),
        IRON("minecraft:needs_iron_tool"),
        DIAMOND("minecraft:needs_diamond_tool");

        public final String tag;

        /** 未指定最低采集等级时，不额外添加工具等级标签 */
        Pickaxe(String tag) {
            this.tag = tag;
        }
    }

    /** 使用方块贴图的相对路径和显示名称创建独立的设置 */
    public BlockDefinition(String path, String chinese, String english) {
        item = ItemDefinition.forBlock(path, chinese, english);
        id = item.id;
    }

    /** 设置每格最多放几个，与 item.stacksTo 使用同一份配置 */
    public void stacksTo(int count) {
        item.stacksTo(count);
    }

    /** 设置挖掘硬度和爆炸抗性，数值越大越难挖开或炸毁 */
    public void strength(float hardness, float resistance) {
        if (!Float.isFinite(hardness) || hardness < 0 || !Float.isFinite(resistance) || resistance < 0) {
            throw new IllegalArgumentException(id + " 的硬度和爆炸抗性应为非负数");
        }
        this.hardness = hardness;
        this.resistance = resistance;
    }

    /** 填写原版地图颜色编号，例如红色为 28，蓝色为 25 */
    public void mapColor(int color) {
        if (color < 0 || color > LAST_MAP_COLOR) {
            throw new IllegalArgumentException(id + " 的地图颜色编号超出范围");
        }
        mapColor = color;
    }

    /** 使用金属方块的破坏、放置和脚步音效 */
    public void metalSound() {
        sound(Sound.METAL);
    }

    /** 选择一组脚步、挖掘和放置声音，例如 Sound.GLASS */
    public void sound(Sound value) {
        sound = value;
    }

    /** 设置滑动惯性，原版石头为 0.6，冰为 0.98 */
    public void friction(float value) {
        if (!Float.isFinite(value) || value <= 0 || value > 1) {
            throw new IllegalArgumentException(id + " 的滑动系数应大于 0 且不超过 1");
        }
        friction = value;
    }

    /** 设置脚下方块对水平运动的影响，1 为正常，0.4 接近灵魂沙 */
    public void speedFactor(float value) {
        checkNonnegative(value, "移动系数");
        speed = value;
    }

    /** 设置起跳速度的倍率，实际跳跃高度还会受到重力影响 */
    public void jumpFactor(float value) {
        checkNonnegative(value, "起跳系数");
        jump = value;
    }

    /** 设置落地反弹系数，0 不弹，1 使用黏液块的反弹系数 */
    public void bounceRestitution(float value) {
        checkFraction(value, "反弹系数");
        bounce = value;
    }

    /** 计算摔落伤害前扣除的距离比例，1 表示完全抵消摔落距离 */
    public void fallDistanceReduction(float value) {
        checkFraction(value, "摔落距离减免");
        cushioning = value;
    }

    /** 为有交互行为的方块指定创建方式，普通方块沿用默认设置 */
    public void createWith(PlacedBlockFactory factory) {
        if (factory == null || this.factory != null || falling) {
            throw new IllegalArgumentException(id + " 只能指定一种方块创建方式");
        }
        this.factory = factory;
    }

    /** 失去下方支撑时像沙子一样下落 */
    public void falling() {
        if (factory != null) {
            throw new IllegalArgumentException(id + " 已经指定了方块创建方式");
        }
        falling = true;
    }

    /** 允许实体穿过方块，方块仍可见、可选中 */
    public void noCollision() {
        noCollision = true;
    }

    /** 不再遮挡相邻方块的面，贴图本身仍保持原样 */
    public void noOcclusion() {
        noOcclusion = true;
    }

    /** 关闭方块的地形粒子 */
    public void noTerrainParticles() {
        noParticles = true;
    }

    /** 允许玩家放置其他方块时直接替换它 */
    public void replaceable() {
        replaceable = true;
    }

    /** 允许岩浆在附近引火，不会自动设置火焰蔓延速度 */
    public void ignitedByLava() {
        ignitedByLava = true;
    }

    /** 禁止通过原版地面有效性检查的生物在这个表面生成 */
    public void noMobSpawning() {
        noSpawning = true;
    }

    /** 让方块不作为红石导体传递信号 */
    public void noRedstoneConduction() {
        noConduction = true;
    }

    /** 让活塞无法推动或拉动方块 */
    public void pistonProof() {
        piston = Piston.IMMOVEABLE;
    }

    /** 活塞推动时破坏方块 */
    public void breaksWhenPushed() {
        piston = Piston.POPPED;
    }

    /** 将硬度改为 0，保留爆炸抗性和原来的采集条件 */
    public void instabreak() {
        hardness = 0;
    }

    /** 禁止生存模式正常挖掘，背包里的耐久保护请用 item.unbreakable */
    public void unbreakable() {
        hardness = -1;
    }

    /** 破坏时不掉落任何物品 */
    public void noDrops() {
        noDrops = true;
    }

    /** 需要石镐或更高等级的镐才能采集 */
    public void requiresStonePickaxe() {
        pickaxe = Pickaxe.STONE;
    }

    /** 只有使用铁镐或更高级的合适镐才能获得掉落物 */
    public void requiresIronPickaxe() {
        pickaxe = Pickaxe.IRON;
    }

    /** 需要钻石镐或更高等级的镐才能采集 */
    public void requiresDiamondPickaxe() {
        pickaxe = Pickaxe.DIAMOND;
    }

    /** 设置方块自身发出的光照等级，0 不发光，15 最亮 */
    public void lightLevel(int level) {
        if (level < 0 || level > MAX_LIGHT) {
            throw new IllegalArgumentException(id + " 的亮度必须在 0 至 " + MAX_LIGHT + " 之间");
        }
        light = level;
    }

    /** 填写 ItemCatalog 中的材料 ID，自动生成九合一和拆回材料的配方 */
    public void storageOf(String itemId) {
        if (!itemId.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException(id + " 的合成材料只需填写物品名，例如 sapphire");
        }
        materialId = itemId;
    }

    /** 返回所需的镐等级，NONE 表示不限制采集工具 */
    public Pickaxe getPickaxe() {
        return pickaxe;
    }

    /** 告诉游戏和生成器是否需要默认的自身掉落 */
    public boolean dropsSelf() {
        return !noDrops;
    }

    /** 返回压缩配方所用的材料名，未指定时不生成配方 */
    public String getMaterialId() {
        return materialId;
    }

    /** 检查倍率，错误提示中包含方块 ID 和属性名 */
    private void checkNonnegative(float value, String name) {
        if (!Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(id + " 的" + name + "必须是非负数");
        }
    }

    /** 比例用 0 到 1 表示，例如一半写作 0.5F */
    private void checkFraction(float value, String name) {
        checkNonnegative(value, name);
        if (value > 1) {
            throw new IllegalArgumentException(id + " 的" + name + "不能超过 1");
        }
    }
}
