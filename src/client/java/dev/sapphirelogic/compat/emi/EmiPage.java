package dev.sapphirelogic.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerPlatform;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** EMI 的输入和成品同时用于画面、用途查询和配方树 */
final class EmiPage implements EmiRecipe {
    final ViewerRecipe page;
    private final EmiRecipeCategory category;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final EmiStack output;

    /** 单一原料保留堆叠数量，多选原料合并成一个循环显示的槽 */
    EmiPage(ViewerRecipe page, EmiRecipeCategory category) {
        this.page = page;
        this.category = category;
        this.output = EmiStack.of(page.output);
        for (ViewerRecipe.Input input : page.inputs) {
            List<EmiStack> choices = new ArrayList<>();
            for (ItemStack stack : input.choices) {
                choices.add(EmiStack.of(stack));
            }
            if (choices.size() == 1) {
                inputs.add(choices.get(0));
            } else {
                inputs.add(EmiIngredient.of(choices));
            }
        }
    }

    /** 将每个输入与查询索引中的同一个槽关联 */
    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int slot = 0; slot < inputs.size(); slot = slot + 1) {
            ViewerRecipe.Input input = page.inputs.get(slot);
            widgets.addSlot(inputs.get(slot), ViewerLayout.left(input), ViewerLayout.top(input));
        }
        widgets.addText(Component.literal("→"), ViewerLayout.ARROW_X + 6, ViewerLayout.ARROW_Y + 4,
                ViewerLayout.TEXT_COLOR, false);
        widgets.addSlot(output, ViewerLayout.OUTPUT_X, ViewerLayout.OUTPUT_Y).recipeContext(this);
        int width = Minecraft.getInstance().font.width(page.instruction);
        widgets.addText(page.instruction, (ViewerLayout.WIDTH - width) / 2, ViewerLayout.LABEL_Y,
                ViewerLayout.TEXT_COLOR, false);
    }

    /** 路径以斜杠开头，告诉 EMI 这是展示页，不要回到工作台查找同名配方 */
    @Override
    public Identifier getId() {
        return ViewerPlatform.id("/" + page.path);
    }

    /** 返回当前注册周期的分类 */
    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    /** 所有可替代材料都能用于反向查找 */
    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    /** 成品沿用真实数量 */
    @Override
    public List<EmiStack> getOutputs() {
        return List.of(output);
    }

    /** 预留三列和成品位置 */
    @Override
    public int getDisplayWidth() {
        return ViewerLayout.WIDTH;
    }

    /** 包含下方的操作说明 */
    @Override
    public int getDisplayHeight() {
        return ViewerLayout.HEIGHT;
    }
}
