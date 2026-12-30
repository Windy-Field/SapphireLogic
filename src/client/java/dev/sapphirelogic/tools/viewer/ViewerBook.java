package dev.sapphirelogic.tools.viewer;

import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 三种查看器都从正在使用的装配清单和配方管理器读取数据 */
public final class ViewerBook {
    private static final Logger LOGGER = LoggerFactory.getLogger("sapphirelogic/viewer");
    private static final List<ViewerGroup> GROUPS = collectGroups();

    /** 分类实例在工作站、填料和配方注册之间保持一致 */
    public static List<ViewerGroup> groups() {
        return GROUPS;
    }

    /** 各查看器只读取当前世界的数据，不跨世界缓存物品或原料标签 */
    public static List<ViewerRecipe> load() {
        List<ViewerRecipe> pages = new ArrayList<>();
        for (ViewerGroup group : GROUPS) {
            pages.addAll(load(group));
        }
        return List.copyOf(pages);
    }

    /** 拒绝串入其他分类的页面，出错时保留其他工作站的查询功能 */
    public static List<ViewerRecipe> load(ViewerGroup group) {
        List<ViewerRecipe> pages = new ArrayList<>();
        Set<String> paths = new HashSet<>();
        try {
            for (ViewerRecipe page : group.pages()) {
                if (page.group != group || !paths.add(page.path)) {
                    LOGGER.warn("跳过分类错误或重复的配方页 {}", page.path);
                    continue;
                }
                pages.add(page);
            }
        } catch (RuntimeException | LinkageError error) {
            LOGGER.warn("读取配方分类 {} 失败", group.path, error);
        }
        return List.copyOf(pages);
    }

    /** 把同一种门的两套拉杆编码合并为一页 */
    static List<ViewerRecipe> assemblies() {
        List<ViewerRecipe> recipes = new ArrayList<>();
        Set<String> products = new HashSet<>();
        for (WorkbenchPlan plan : AssemblyRecipe.load()) {
            if (products.add(plan.result)) {
                recipes.add(assembly(plan));
            }
        }
        return recipes;
    }

    /** 先登记本体分类，只有安装了扩展的客户端才会发现额外的工作站 */
    private static List<ViewerGroup> collectGroups() {
        List<ViewerGroup> groups = new ArrayList<>();
        Set<String> names = new HashSet<>();
        register(groups, names, ViewerGroup.ASSEMBLY);
        register(groups, names, ViewerGroup.ALTERNATIVES);
        FabricLoader loader = FabricLoader.getInstance();
        var entries = loader.getEntrypointContainers(ViewerExtension.ENTRYPOINT, ViewerExtension.class);
        for (EntrypointContainer<ViewerExtension> entry : entries) {
            try {
                ViewerExtension extension = entry.getEntrypoint();
                for (ViewerGroup group : extension.groups()) {
                    register(groups, names, group);
                }
            } catch (RuntimeException | LinkageError error) {
                String owner = entry.getProvider().getMetadata().getId();
                LOGGER.warn("跳过无法加载的配方扩展 {}", owner, error);
            }
        }
        return List.copyOf(groups);
    }

    /** 先检查工作站是否真的存在，再占用分类名，后来的扩展不能覆盖已有分类 */
    private static void register(List<ViewerGroup> groups, Set<String> names, ViewerGroup group) {
        try {
            group.workstation();
        } catch (IllegalArgumentException error) {
            LOGGER.warn("工作站物品不可用，跳过分类 {}", group.path, error);
            return;
        }
        if (names.add(group.path)) {
            groups.add(group);
        } else {
            LOGGER.warn("跳过重名配方分类 {}", group.path);
        }
    }

    /** 从左到右对应装配台从上到下的三个原料槽 */
    private static ViewerRecipe assembly(WorkbenchPlan plan) {
        ItemStack product = WorkbenchMenu.product(plan);
        ViewerRecipe page = new ViewerRecipe(ViewerGroup.ASSEMBLY, plan.result, product, instruction(plan));
        int column = 0;
        for (WorkbenchPlan.Material material : plan.materials()) {
            ItemStack input = WorkbenchMenu.stack(material.item, material.count);
            page.add(column, 1, List.of(input));
            column = column + 1;
        }
        return page;
    }

    /** 双输入门显示选门拉杆的位置，其他设备使用装配台已有的操作 */
    private static Component instruction(WorkbenchPlan plan) {
        if (plan.diagram != null) {
            return Component.translatable("sapphirelogic.bench." + plan.result);
        }
        if (!(plan instanceof GatePlan)) {
            return Component.translatable("sapphirelogic.viewer.select");
        }
        GatePlan gate = (GatePlan) plan;
        if (gate.selection == GatePrograms.INVERTER) {
            return Component.translatable("sapphirelogic.bench.to_not");
        }
        boolean[] switches = GatePrograms.positions(gate.selection);
        return Component.translatable("sapphirelogic.viewer.code",
                bit(switches[0]), bit(switches[1]), bit(switches[2]));
    }

    /** 将装配台的布尔开关显示为 0 或 1 */
    private static String bit(boolean on) {
        if (on) {
            return "1";
        }
        return "0";
    }
}
