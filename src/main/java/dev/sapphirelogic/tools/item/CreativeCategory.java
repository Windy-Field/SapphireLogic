package dev.sapphirelogic.tools.item;

/** 每项对应一个模组专用的创造栏，三栏共用原版的搜索索引 */
public enum CreativeCategory {
    CIRCUITS("main", "sapphire_dust"),
    MACHINES("mechanics", "assembly_bench"),
    NATURE("nature", "sapphire");

    public final String path;
    public final String title;
    final String icon;

    /** 保留原有主栏注册名，图标取自同一栏已注册的物品 */
    CreativeCategory(String path, String icon) {
        this.path = path;
        this.title = "itemGroup.sapphirelogic." + path;
        this.icon = icon;
    }
}
