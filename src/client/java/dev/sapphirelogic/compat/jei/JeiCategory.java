package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.Identifier;

/** 26.4 使用 JEI 的分类工厂，绘制和槽位布局仍与旧版共用 */
final class JeiCategory extends JeiLayout {
    private final IRecipeType<ViewerRecipe> type;

    /** 分类编号只创建一次，填料和工作站复用同一类型 */
    JeiCategory(ViewerGroup group, IGuiHelper gui) {
        super(group, gui);
        type = IRecipeType.create(ViewerPlatform.id(group.path), ViewerRecipe.class);
    }

    /** 查询工作站用途时显示当前分类 */
    void registerStation(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(type, group.workstation());
    }

    /** 每页使用同一个稳定的配方编号 */
    @Override
    public Identifier getIdentifier(ViewerRecipe page) {
        return ViewerPlatform.id(page.path);
    }

    /** 向 JEI 返回注册时的类型 */
    @Override
    public IRecipeType<ViewerRecipe> getRecipeType() {
        return type;
    }
}
