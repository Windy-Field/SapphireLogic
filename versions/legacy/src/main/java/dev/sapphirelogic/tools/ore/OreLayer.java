package dev.sapphirelogic.tools.ore;

/** 蓝晶矿石沿用红石矿的两层分布，注册与生成数据共用这些名称 */
public enum OreLayer {
    NORMAL("ore_", false),
    LOWER("ore_", true);

    private final String prefix;
    public final boolean lower;

    /** 前缀决定地形，深层额外使用一组高度分布 */
    OreLayer(String prefix, boolean lower) {
        this.prefix = prefix;
        this.lower = lower;
    }

    /** 同一种地形的两层分布使用相同的矿脉形状 */
    public String feature(String material) {
        return prefix + material;
    }

    /** 每层都需要独立的放置规则，避免重复注入相同的矿脉 */
    public String placement(String material) {
        String name = feature(material);
        if (lower) {
            return name + "_lower";
        }
        return name;
    }
}
