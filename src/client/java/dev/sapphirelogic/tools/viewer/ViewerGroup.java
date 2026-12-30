package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** 一个配方分类只保存工作站和读取方法，页面内容在查看器重载时重新生成 */
public final class ViewerGroup {
    public static final ViewerGroup ASSEMBLY = new ViewerGroup("assembly", "assembly_bench", ViewerBook::assemblies);
    public static final ViewerGroup ALTERNATIVES = new ViewerGroup("alternatives", "minecraft:crafting_table",
            ViewerPlatform::alternatives);

    public final String path;
    private final String station;
    private final Supplier<List<ViewerRecipe>> source;

    /** 路径用于三个查看器的分类编号，工作站支持带命名空间的物品名 */
    public ViewerGroup(String path, String station, Supplier<List<ViewerRecipe>> source) {
        if (!path.matches("[a-z0-9_.-]+") || station.isBlank() || source == null) {
            throw new IllegalArgumentException("配方分类配置不完整 " + path);
        }
        this.path = path;
        this.station = station;
        this.source = source;
    }

    /** 与 EMI 自动查找的分类标题共用翻译键 */
    public Component title() {
        return Component.translatable("emi.category.sapphirelogic." + path);
    }

    /** 每次交付独立的物品栈，避免不同查看器互相改动图标 */
    public ItemStack workstation() {
        return WorkbenchMenu.stack(station, 1);
    }

    /** 只在查看器索取配方时读取原料标签和当前世界的配方 */
    List<ViewerRecipe> pages() {
        return source.get();
    }
}
