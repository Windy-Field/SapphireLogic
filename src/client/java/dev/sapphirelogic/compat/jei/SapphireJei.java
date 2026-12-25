package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerBook;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 由 JEI 加载的可选插件，不在模组主入口引用查看器 */
@JeiPlugin
public final class SapphireJei implements IModPlugin {
    private final Map<ViewerGroup, JeiCategory> categories = new EnumMap<>(ViewerGroup.class);

    /** 标识插件自身，避免与分类 ID 混淆 */
    @Override
    public Identifier getPluginUid() {
        return ViewerPlatform.id("jei");
    }

    /** 保存 JEI 本轮分配的分类，后续注册配方和工作站时复用 */
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (ViewerGroup group : ViewerGroup.values()) {
            JeiCategory category = new JeiCategory(group, registration.getJeiHelpers().getGuiHelper());
            categories.put(group, category);
            registration.addRecipeCategories(category);
        }
    }

    /** 每个分类一次提交全部配方 */
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ViewerRecipe> pages = ViewerBook.load();
        for (ViewerGroup group : ViewerGroup.values()) {
            List<ViewerRecipe> matches = new ArrayList<>();
            for (ViewerRecipe page : pages) {
                if (page.group == group) {
                    matches.add(page);
                }
            }
            registration.addRecipes(categories.get(group).getRecipeType(), matches);
        }
    }

    /** 只给真实的装配配方注册填料操作 */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        JeiCategory assembly = categories.get(ViewerGroup.ASSEMBLY);
        JeiTransfer transfer = new JeiTransfer(assembly.getRecipeType(), registration.getTransferHelper());
        registration.addRecipeTransferHandler(transfer, assembly.getRecipeType());
    }

    /** 查询装配台或工作台的用途时也能看到该分类 */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ViewerGroup group : ViewerGroup.values()) {
            registration.addRecipeCatalyst(group.workstation(), categories.get(group).getRecipeType());
        }
    }
}
