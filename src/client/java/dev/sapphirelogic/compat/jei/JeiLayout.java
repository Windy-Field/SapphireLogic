package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;

import java.util.List;

/** JEI 使用同一组输入、成品和工作站信息建立正反向索引 */
abstract class JeiLayout extends JeiDrawing {
    protected final ViewerGroup group;
    private final IDrawable slotBackground;
    private final IDrawable icon;

    /** 原版物品图标和 JEI 自带槽位随资源包变化 */
    JeiLayout(ViewerGroup group, IGuiHelper gui) {
        this.group = group;
        this.slotBackground = gui.getSlotDrawable();
        this.icon = gui.createDrawableItemStack(group.workstation());
    }

    /** 让 JEI 轮换槽位内的所有合法材料 */
    @Override
    public void setRecipe(IRecipeLayoutBuilder layout, ViewerRecipe page, IFocusGroup focus) {
        for (ViewerRecipe.Input input : page.inputs) {
            int left = ViewerLayout.left(input);
            int top = ViewerLayout.top(input);
            IRecipeSlotBuilder slot = layout.addSlot(RecipeIngredientRole.INPUT, left, top);
            slot.setBackground(slotBackground, -1, -1);
            slot.addItemStacks(input.choices);
        }
        IRecipeSlotBuilder output = layout.addSlot(RecipeIngredientRole.OUTPUT,
                ViewerLayout.OUTPUT_X, ViewerLayout.OUTPUT_Y);
        output.setBackground(slotBackground, -1, -1);
        output.addItemStacks(List.of(page.output));
    }

    /** 本地化的工作站名称 */
    @Override
    public Component getTitle() {
        return group.title();
    }

    /** 工作站物品图标 */
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    /** 内容区的宽度 */
    public int getWidth() {
        return ViewerLayout.WIDTH;
    }

    /** 内容区的高度 */
    public int getHeight() {
        return ViewerLayout.HEIGHT;
    }
}
