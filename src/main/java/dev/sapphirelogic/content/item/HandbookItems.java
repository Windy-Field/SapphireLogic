package dev.sapphirelogic.content.item;

import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemModule;

/** 两个版别共用一本手册，阅读时才按已安装的内容选择章节 */
public final class HandbookItems implements ItemModule {
    public static final String ID = "handbook";

    /** 手册放在功能机械栏开头，玩家无需先找到装配台 */
    @Override
    public void define(ItemCatalog items) {
        var handbook = items.add(ID + ".png", "蓝晶逻辑手册", "SapphireLogic Field Guide");
        handbook.inSection(CreativeSection.MACHINES, 0);
        handbook.stacksTo(1);
    }
}
