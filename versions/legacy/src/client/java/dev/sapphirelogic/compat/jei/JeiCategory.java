package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

/** 旧版 JEI 依靠分类编号、页面类型和背景图来识别一页配方 */
final class JeiCategory extends JeiLayout {
    private final RecipeType<ViewerRecipe> type;
    private final IDrawable background;

    /** 旧接口要求提供具有实际宽高的背景图 */
    JeiCategory(ViewerGroup group, IGuiHelper gui) {
        super(group, gui);
        type = new RecipeType<>(ViewerPlatform.id(group.path), ViewerRecipe.class);
        background = gui.createBlankDrawable(ViewerLayout.WIDTH, ViewerLayout.HEIGHT);
    }

    /** 旧版 JEI 的工作站注册顺序是物品在前，分类在后 */
    void registerStation(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(group.workstation(), type);
    }

    /** 为旧版查找原料和成品提供页面编号 */
    public ResourceLocation getRegistryName(ViewerRecipe page) {
        return ViewerPlatform.id(page.path);
    }

    /** 1.18.2 的 JEI 单独读取分类注册名 */
    public ResourceLocation getUid() {
        return ViewerPlatform.id(group.path);
    }

    /** 1.18.2 的 JEI 还需要确认页面类型 */
    public Class<? extends ViewerRecipe> getRecipeClass() {
        return ViewerRecipe.class;
    }

    /** 返回登记配方和填料使用的同一分类 */
    @Override
    public RecipeType<ViewerRecipe> getRecipeType() {
        return type;
    }

    /** 保留旧版 JEI 的尺寸查询入口 */
    public IDrawable getBackground() {
        return background;
    }
}
