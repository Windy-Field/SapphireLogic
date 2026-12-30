package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerBook;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 将查看器中已登记的页面与本轮游戏的装配清单和加工原料比对 */
final class ViewerCatalogCheck {
    private final ViewerProbe viewer;
    private final boolean combined;
    private final boolean techReborn;

    /** 未安装查看器时仍核对页面数据和工作站隔离 */
    ViewerCatalogCheck(ViewerProbe viewer, boolean combined) {
        this.viewer = viewer;
        this.combined = combined;
        techReborn = FabricLoader.getInstance().isModLoaded("techreborn");
    }

    /** 每个查看器独立计数，机器和替代合成不能调用装配台填料 */
    void verify(WorkbenchMenu menu) {
        Set<String> stations = new HashSet<>();
        for (ViewerGroup group : ViewerBook.groups()) {
            require(stations.add(group.path), "重名分类 " + group.path);
            List<ViewerRecipe> pages = ViewerBook.load(group);
            if (viewer != null) {
                int actual = viewer.count(group.path);
                require(actual == pages.size(), "登记数量错误 " + group.path + " " + actual + "/" + pages.size());
            }
            checkLabels(group, pages);
            if (group.path.equals(SampleStation.NAME)) {
                require(pages.size() == 1, "测试扩展的配方没有正确去重");
            }
            if (group == ViewerGroup.ASSEMBLY) {
                checkAssembly(pages);
            } else if (!pages.isEmpty()) {
                var problem = ViewerTransfer.request(menu, pages.getFirst(), false);
                require(problem != null, "非装配页可填料 " + group.path);
            }
            if (group.path.equals("stone_mill")) {
                checkMill(pages);
            }
            if (group.path.equals("resonance_kiln")) {
                checkPulses(pages);
            }
        }
        require(stations.contains("assembly") && stations.contains("alternatives"), "缺少本体分类");
        require(stations.contains(SampleStation.NAME) == SampleStation.enabled(), "测试扩展与预期不符");
        require(!stations.contains(SampleStation.MISSING), "展示了无法取得的工作站");
        require(stations.contains("stone_mill") == combined, "磨坊分类与版别不符");
        require(stations.contains("resonance_kiln") == combined, "谐振器分类与版别不符");
    }

    /** 按当前语言测量每条说明，避免英文过长或直接显示未翻译的语言键 */
    private void checkLabels(ViewerGroup group, List<ViewerRecipe> pages) {
        String title = group.title().getString();
        require(!title.isBlank() && !title.startsWith("emi.category."), "分类缺少译名 " + group.path);
        int longest = 0;
        var font = Minecraft.getInstance().font;
        for (ViewerRecipe page : pages) {
            String text = page.instruction.getString();
            require(!text.isBlank() && !text.contains("sapphirelogic."), "配方说明缺少译名 " + page.path);
            int width = font.width(page.instruction);
            require(width <= ViewerLayout.WIDTH, "配方说明超宽 " + page.path + " " + text);
            longest = Math.max(width, longest);
        }
        System.out.println("COMPAT GROUP " + group.path + " pages=" + pages.size()
                + " width=" + longest + " title=" + title);
    }

    /** 备用编码只能产生一页，新增成品自动纳入对照清单 */
    private void checkAssembly(List<ViewerRecipe> pages) {
        Set<String> remaining = new HashSet<>();
        for (WorkbenchPlan plan : AssemblyRecipe.load()) {
            remaining.add(plan.result);
        }
        for (ViewerRecipe page : pages) {
            require(remaining.remove(page.name), "重复或未知的装配成品 " + page.name);
        }
        require(remaining.isEmpty(), "未展示的装配成品 " + remaining);
    }

    /** 测试数据包允许甜菜制粉，但燧石同时匹配两条规则，必须拒收 */
    private void checkMill(List<ViewerRecipe> pages) {
        boolean beetroot = false;
        boolean sixDust = false;
        for (ViewerRecipe page : pages) {
            for (ItemStack stack : page.inputs.getFirst().choices) {
                require(!stack.is(Items.FLINT), "展示了冲突原料");
                if (stack.is(Items.BEETROOT) && page.name.equals("mill/grain")) {
                    beetroot = true;
                }
            }
            if (page.name.equals("mill/sapphire")) {
                checkGem(page);
                sixDust = page.output.getCount() == 6;
            }
        }
        require(beetroot && sixDust, "磨坊的扩展标签或产量有误");
    }

    /** 逐项检查谐振器的节拍与原料 */
    private void checkPulses(List<ViewerRecipe> pages) {
        Set<String> shown = new HashSet<>();
        for (ViewerRecipe page : pages) {
            shown.add(page.name);
            String text = page.instruction.getString();
            if (page.name.equals("resonator/glass")) {
                require(text.contains("30") && text.contains("10"), "长短拍显示错误");
            }
            if (page.name.equals("resonator/sapphire")) {
                checkGem(page);
            }
            System.out.println("COMPAT PULSE " + page.name + " " + text);
        }
        var required = Set.of("resonator/amethyst", "resonator/sapphire", "resonator/glass");
        require(shown.containsAll(required), "缺少原有的谐振加工配方");
    }

    /** 两种机型都应识别本体宝石和已安装的通用蓝宝石 */
    private void checkGem(ViewerRecipe page) {
        Set<String> inputs = new HashSet<>();
        for (ItemStack stack : page.inputs.getFirst().choices) {
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            inputs.add(id.toString());
        }
        require(inputs.contains("sapphirelogic:sapphire"), "缺少默认蓝宝石");
        require(inputs.contains("techreborn:sapphire_gem") == techReborn, "蓝宝石显示与安装情况不符");
        System.out.println("COMPAT GEMS " + page.name + " " + inputs);
    }

    /** 不符合预期时，将具体错误交给测试入口记录 */
    private void require(boolean valid, String reason) {
        if (!valid) {
            throw new IllegalStateException(reason);
        }
    }
}
