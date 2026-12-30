package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import dev.sapphirelogic.tools.workbench.GateScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.transfer.IRecipeTransferContext;
import mezz.jei.api.recipe.transfer.RecipeTransferResult;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.common.transfer.RecipeTransferContext;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.List;

/** 由 JEI 提供当前客户端的查询接口，只出现在隔离测试包里 */
@JeiPlugin
public final class JeiProbe implements IModPlugin, ViewerProbe {
    private static IJeiRuntime runtime;

    /** 测试插件与正式插件使用不同的标识 */
    @Override
    public Identifier getPluginUid() {
        return ViewerPlatform.id("viewer_test");
    }

    /** 等到 JEI 登记完成后才查询工作站 */
    @Override
    public void onRuntimeAvailable(IJeiRuntime value) {
        runtime = value;
    }

    /** 在真实的分类索引中计数 */
    @Override
    public int count(String id) {
        if (runtime == null) {
            return 0;
        }
        var type = IRecipeType.create(ViewerPlatform.id(id), ViewerRecipe.class);
        var lookup = runtime.getRecipeManager().createRecipeLookup(type);
        return (int) lookup.get().count();
    }

    /** 先按类型找到对应的装配分类，使用它在 JEI 注册的填料处理器 */
    @Override
    @SuppressWarnings("unchecked")
    public boolean transfer(GateScreen screen, String name, boolean execute) {
        var type = IRecipeType.create(ViewerPlatform.id("assembly"), ViewerRecipe.class);
        var manager = runtime.getRecipeManager();
        var categories = manager.createRecipeCategoryLookup().limitTypes(List.of(type));
        var match = categories.get().findFirst().orElseThrow();
        var category = (IRecipeCategory<ViewerRecipe>) match;
        WorkbenchMenu menu = screen.getMenu();
        var transfers = runtime.getRecipeTransferManager();
        var handler = transfers.getRecipeTransferHandler(menu, category).orElseThrow();
        var pages = manager.createRecipeLookup(type).get().toList();
        for (ViewerRecipe page : pages) {
            if (page.name.equals(name)) {
                var player = Minecraft.getInstance().player;
                var context = new RecipeTransferContext<>(page, type, screen, null, player, false, this::completed);
                return handler.transferRecipe(context, execute) == null;
            }
        }
        throw new IllegalStateException("JEI 缺少配方 " + name);
    }

    /** 记录 JEI 主动回报的异步结果，最终仍以服务端的槽位为准 */
    private void completed(IRecipeTransferContext<ViewerRecipe, WorkbenchMenu> context, RecipeTransferResult result) {
        System.out.println("COMPAT JEI transfer " + context.getTransferId() + " " + result);
    }

    /** 打开原生配方窗口，用于检查分类图标、数量和文字排版 */
    @Override
    public void show(String group) {
        var type = IRecipeType.create(ViewerPlatform.id(group), ViewerRecipe.class);
        var gui = runtime.getGuiRuntime().getRecipesGui();
        gui.showTypes(List.of(type));
    }
}
