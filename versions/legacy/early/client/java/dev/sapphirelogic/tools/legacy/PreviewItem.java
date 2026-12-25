package dev.sapphirelogic.tools.legacy;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** 1.18.2 和 1.19.2 的物品预览使用全局的模型矩阵 */
final class PreviewItem {
    /** 临时应用界面缩放，绘制后恢复原有坐标 */
    static void draw(PoseStack pose, ItemStack stack, int x, int y) {
        PoseStack matrix = RenderSystem.getModelViewStack();
        matrix.pushPose();
        try {
            matrix.mulPoseMatrix(pose.last().pose());
            RenderSystem.applyModelViewMatrix();
            Minecraft game = Minecraft.getInstance();
            game.getItemRenderer().renderAndDecorateFakeItem(stack, x, y);
        } finally {
            matrix.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
