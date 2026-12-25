package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI 使用同一组输入、成品和工作站信息建立正反向索引 */
final class JeiCategory extends JeiDrawing {
    private final ViewerGroup group;
    private final RecipeType<ViewerRecipe> type;
    private final IDrawable background;
    private final IDrawable slotBackground;
    private final IDrawable icon;

    /** 原版物品图标和 JEI 自带槽位随资源包变化 */
    JeiCategory(ViewerGroup group, IGuiHelper gui) {
        this.group = group;
        this.type = new RecipeType<>(ViewerPlatform.id(group.path), ViewerRecipe.class);
        this.background = gui.createBlankDrawable(ViewerLayout.WIDTH, ViewerLayout.HEIGHT);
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
        output.addItemStack(page.output);
    }

    /** 使用唯一的配方编号 */
    public Identifier getRegistryName(ViewerRecipe page) {
        return ViewerPlatform.id(page.path);
    }

    /** 旧版 JEI 使用分类编号 */
    public Identifier getUid() {
        return ViewerPlatform.id(group.path);
    }

    /** 旧版 JEI 使用页面类型 */
    public Class<? extends ViewerRecipe> getRecipeClass() {
        return ViewerRecipe.class;
    }

    /** 新版 JEI 使用分类和页面类型组成的注册键 */
    @Override
    public RecipeType<ViewerRecipe> getRecipeType() {
        return type;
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

    /** 旧版使用背景确定尺寸 */
    public IDrawable getBackground() {
        return background;
    }

    /** 新版直接读取宽度 */
    public int getWidth() {
        return ViewerLayout.WIDTH;
    }

    /** 新版直接读取高度 */
    public int getHeight() {
        return ViewerLayout.HEIGHT;
    }
}
