package dev.sapphirelogic.compat.jei;

import dev.sapphirelogic.tools.viewer.ViewerLayout;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** 版本之间只有 JEI 绘制文字的接口不同 */
abstract class JeiDrawing implements IRecipeCategory<ViewerRecipe> {
    /** 按照玩家使用的字体宽度居中，不将文字烘焙进贴图 */
    @Override
    public void draw(ViewerRecipe page, IRecipeSlotsView slots, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        int left = (ViewerLayout.WIDTH - font.width(page.instruction)) / 2;
        graphics.drawString(font, "→", ViewerLayout.ARROW_X + 6, ViewerLayout.ARROW_Y + 4, ViewerLayout.TEXT_COLOR, false);
        graphics.drawString(font, page.instruction, left, ViewerLayout.LABEL_Y, ViewerLayout.TEXT_COLOR, false);
    }
}
