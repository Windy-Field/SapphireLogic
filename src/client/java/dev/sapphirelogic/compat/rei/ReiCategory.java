package dev.sapphirelogic.compat.rei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** 使用 REI 原生槽位、箭头和主题颜色呈现配方 */
final class ReiCategory implements DisplayCategory<ReiPage> {
    private final ViewerGroup group;

    /** 分类图标和标题都来自工作站配置 */
    ReiCategory(ViewerGroup group) {
        this.group = group;
    }

    /** 内容区相对整个 REI 面板水平居中 */
    @Override
    public List<Widget> setupDisplay(ReiPage display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int left = bounds.getCenterX() - ViewerLayout.WIDTH / 2;
        int top = bounds.y + 4;
        for (int slot = 0; slot < display.page.inputs.size(); slot = slot + 1) {
            ViewerRecipe.Input input = display.page.inputs.get(slot);
            int x = left + ViewerLayout.left(input);
            int y = top + ViewerLayout.top(input);
            Slot widget = Widgets.createSlot(new Point(x, y));
            widget.entries(display.getInputEntries().get(slot));
            widgets.add(widget.markInput());
        }
        Point arrow = new Point(left + ViewerLayout.ARROW_X, top + ViewerLayout.ARROW_Y);
        widgets.add(Widgets.createArrow(arrow));
        Point output = new Point(left + ViewerLayout.OUTPUT_X, top + ViewerLayout.OUTPUT_Y);
        Slot product = Widgets.createSlot(output);
        product.entries(display.getOutputEntries().get(0));
        widgets.add(product.markOutput());
        Point label = new Point(bounds.getCenterX(), top + ViewerLayout.LABEL_Y);
        widgets.add(Widgets.createLabel(label, display.page.instruction).noShadow()
                .color(ViewerLayout.TEXT_COLOR, ViewerLayout.LIGHT_TEXT));
        return widgets;
    }

    /** 注册、工作站和配方都使用相同的分类编号 */
    @Override
    public CategoryIdentifier<ReiPage> getCategoryIdentifier() {
        return CategoryIdentifier.of(ViewerPlatform.id(group.path));
    }

    /** 分类名使用游戏语言 */
    @Override
    public Component getTitle() {
        return group.title();
    }

    /** 用工作站物品作为页签 */
    @Override
    public Renderer getIcon() {
        return EntryStacks.of(group.workstation());
    }

    /** 额外留出上下边框 */
    @Override
    public int getDisplayHeight() {
        return ViewerLayout.HEIGHT + 8;
    }

    /** 额外留出左右边框 */
    @Override
    public int getDisplayWidth(ReiPage display) {
        return ViewerLayout.WIDTH + 8;
    }
}
