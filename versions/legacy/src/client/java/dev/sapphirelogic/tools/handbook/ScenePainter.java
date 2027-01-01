package dev.sapphirelogic.tools.handbook;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** 旧版在界面矩阵上绘制方块和物品，空间坐标与新版完全一致 */
public final class ScenePainter {
    public static final int LIGHT = 0xF000F0;
    private final Minecraft game = Minecraft.getInstance();
    private final MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
    private final PoseStack pose;
    private final Scene scene;

    /** 借用本帧的矩阵，只在绘制预览时启用深度 */
    ScenePainter(PoseStack pose, Scene scene) {
        this.pose = pose;
        this.scene = scene;
    }

    /** 让组合版的手册模型沿用书页坐标，不另建相机 */
    public PoseStack pose() {
        return pose;
    }

    /** 同一页的方块、生物和水面共用这一帧的绘制缓冲 */
    public MultiBufferSource buffers() {
        return buffers;
    }

    /** 展示台按白天的方块光照绘制，关闭前恢复物品栏的灯光 */
    void render(float x, float y, float scale) {
        buffers.endBatch();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderLights(Scene.FRONT_LIGHT, Scene.BACK_LIGHT);
        pose.pushPose();
        try {
            pose.translate(x, y, 120);
            pose.scale(scale, -scale, scale);
            pose.mulPose(Axis.XP.rotationDegrees(scene.pitch));
            pose.mulPose(Axis.YP.rotationDegrees(scene.yaw));
            pose.translate(0, -scene.focus, 0);
            for (Scene.Part part : scene.parts) {
                part.draw(this);
            }
            buffers.endBatch();
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
    }

    /** 从真实方块状态绘制模型和颜色 */
    void block(Scene.Cube cube) {
        pose.pushPose();
        pose.translate(cube.x, cube.y, cube.z);
        pose.scale(cube.width, cube.height, cube.depth);
        // 压低展示台时只改变高度，不能让缩放后的法线把侧面也压暗
        pose.last().normal().identity();
        pose.translate(-0.5F, 0, -0.5F);
        game.getBlockRenderer().renderSingleBlock(cube.state, pose, buffers, LIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** 让加工产物保持朝向读者 */
    void item(Scene.ModelItem item) {
        pose.pushPose();
        pose.translate(item.x, item.y, item.z);
        pose.mulPose(Axis.YP.rotationDegrees(-scene.yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-scene.pitch));
        pose.last().normal().identity();
        var model = game.getItemRenderer().getModel(item.stack, game.level, null, 0);
        if (!model.usesBlockLight()) {
            pose.last().normal().rotate(Axis.XP.rotationDegrees(-90));
        }
        pose.scale(item.size, item.size, item.size);
        game.getItemRenderer().renderStatic(item.stack, ItemDisplayContext.GUI, LIGHT,
                OverlayTexture.NO_OVERLAY, pose, buffers, game.level, 0);
        pose.popPose();
    }
}
