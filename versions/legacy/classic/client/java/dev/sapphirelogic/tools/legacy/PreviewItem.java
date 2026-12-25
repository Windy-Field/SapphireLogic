package dev.sapphirelogic.tools.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** 1.19.4 的物品渲染器直接接收矩阵栈 */
final class PreviewItem {
    /** 按界面当前的平移和缩放绘制物品 */
    static void draw(PoseStack pose, ItemStack stack, int x, int y) {
        Minecraft game = Minecraft.getInstance();
        game.getItemRenderer().renderAndDecorateFakeItem(pose, stack, x, y);
    }
}
