package dev.sapphirelogic.tools.item;

/** 每个分组只属于一个模组栏，声明顺序决定同一栏内各组的先后 */
public enum CreativeSection {
    SIGNALS(CreativeCategory.CIRCUITS),
    TIMING(CreativeCategory.CIRCUITS),
    GATES(CreativeCategory.CIRCUITS),
    CONNECTIONS(CreativeCategory.CIRCUITS),
    MATERIALS(CreativeCategory.CIRCUITS),

    MACHINES(CreativeCategory.MACHINES),

    MINERALS(CreativeCategory.NATURE),
    PROCESSING(CreativeCategory.NATURE),
    PLANTS(CreativeCategory.NATURE),
    RELICS(CreativeCategory.NATURE);

    final CreativeCategory category;

    /** 内容模块只设置分组，所属栏目在这里统一调整 */
    CreativeSection(CreativeCategory category) {
        this.category = category;
    }
}
