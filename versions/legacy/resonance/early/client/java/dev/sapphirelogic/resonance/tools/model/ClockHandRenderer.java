package dev.sapphirelogic.resonance.tools.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.sapphirelogic.resonance.tools.combat.ClockHand;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 用原始钟表尺寸绘制每块木板和铜片，不向场地写入临时方块 */
public final class ClockHandRenderer extends EntityRenderer<ClockHand> {
    /** 使用普通方块图集，不额外生成贴图 */
    public ClockHandRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** 只登记到没有原版展示实体的两个版本 */
    public static void register() {
        EntityRendererRegistry.register(ClockHand.type, ClockHandRenderer::new);
    }

    /** 材质由零件对应的原版方块决定 */
    @Override
    public ResourceLocation getTextureLocation(ClockHand part) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** 零件绕自身中心转动，原版插值负责两刻之间的过渡 */
    @Override
    public void render(ClockHand part, float yaw, float delta, PoseStack pose, MultiBufferSource buffers, int light) {
        var size = part.size();
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(-yaw));
        pose.mulPose(Vector3f.XP.rotationDegrees(Mth.rotLerp(delta, part.xRotO, part.getXRot())));
        pose.scale(size.getX(), size.getY(), size.getZ());
        pose.translate(-0.5, -0.5, -0.5);
        var blocks = Minecraft.getInstance().getBlockRenderer();
        blocks.renderSingleBlock(part.material(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
