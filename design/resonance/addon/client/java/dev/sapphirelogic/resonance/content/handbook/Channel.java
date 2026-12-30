package dev.sapphirelogic.resonance.content.handbook;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sapphirelogic.tools.handbook.Scene;
import dev.sapphirelogic.tools.handbook.ScenePainter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** 模型预览没有世界中的流体层，直接从游戏图集取水流动画 */
final class Channel implements Scene.Part, SubmitNodeCollector.CustomGeometryRenderer {
    private static final Identifier FLOW = Identifier.withDefaultNamespace("block/water_flow");
    private static final int COLOR = 0xDD459EDD;
    private final TextureAtlasSprite sprite;
    private final float x;
    private final float bottom;
    private final float z;
    private final int length;

    /** 一条水道宽一格，深度沿展示台的前后方向计算 */
    Channel(Scene scene, float x, float bottom, float z, int length) {
        this.x = x;
        this.bottom = bottom;
        this.z = z;
        this.length = length;
        var blocks = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        sprite = blocks.getSprite(FLOW);
        scene.add(this);
    }

    /** 每条水道只提交一次，水面和两侧使用同一帧 */
    @Override
    public void draw(ScenePainter painter) {
        var pose = painter.pose();
        pose.pushPose();
        pose.translate(x, bottom, z - length * 0.5F);
        var layer = RenderTypes.entityTranslucent(sprite.atlasLocation(), false);
        painter.collector().submitCustomGeometry(pose, layer, this);
        pose.popPose();
    }

    /** 每格水面共用相同的贴图尺寸，长水道也不会把纹理拉长 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer vertices) {
        float top = 0.7F;
        for (int row = 0; row < length; row = row + 1) {
            point(pose, vertices, Direction.UP, -0.5F, top, row, 0, 0);
            point(pose, vertices, Direction.UP, -0.5F, top, row + 1, 0, 1);
            point(pose, vertices, Direction.UP, 0.5F, top, row + 1, 1, 1);
            point(pose, vertices, Direction.UP, 0.5F, top, row, 1, 0);
            end(pose, vertices, Direction.WEST, -0.5F, row, -0.5F, row + 1, top);
            end(pose, vertices, Direction.EAST, 0.5F, row + 1, 0.5F, row, top);
        }
        end(pose, vertices, Direction.SOUTH, -0.5F, length, 0.5F, length, top);
        end(pose, vertices, Direction.NORTH, 0.5F, 0, -0.5F, 0, top);
    }

    /** 连接水面的两个端点和对应的水底端点 */
    private void end(PoseStack.Pose pose, VertexConsumer vertices, Direction face,
                     float left, float back, float right, float front, float height) {
        point(pose, vertices, face, left, height, back, 0, 0);
        point(pose, vertices, face, left, 0, back, 0, 1);
        point(pose, vertices, face, right, 0, front, 1, 1);
        point(pose, vertices, face, right, height, front, 1, 0);
    }

    /** 贴图坐标限制在水纹边界内，避免相邻方块的颜色混进来 */
    private void point(PoseStack.Pose pose, VertexConsumer vertices, Direction face,
                       float x, float y, float z, float u, float v) {
        vertices.addVertex(pose, x, y, z);
        vertices.setColor(COLOR);
        vertices.setUv(sprite.getU(0.25F + u / 2), sprite.getV(0.25F + v / 2));
        vertices.setLight(ScenePainter.LIGHT);
        vertices.setOverlay(OverlayTexture.NO_OVERLAY);
        vertices.setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }
}
