package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 三个查看器共用的分类名和工作站，翻译交给语言包 */
public enum ViewerGroup {
    ASSEMBLY("assembly", "assembly_bench"),
    ALTERNATIVES("alternatives", "minecraft:crafting_table");

    public final String path;
    private final String station;

    /** 记录显示分类和负责制作的工作站 */
    ViewerGroup(String path, String station) {
        this.path = path;
        this.station = station;
    }

    /** EMI 会按同一套键名自动查找分类标题 */
    public Component title() {
        return Component.translatable("emi.category.sapphirelogic." + path);
    }

    /** 每个查看器都获得自己的物品栈，避免相互修改数量 */
    public ItemStack workstation() {
        return WorkbenchMenu.stack(station, 1);
    }
}
