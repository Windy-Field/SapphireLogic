package dev.sapphirelogic.tools.port;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.data.AtlasIds;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

/** 使用玩家当前资源包的红石粉图集，沿支撑面绘制单层彩色粉末 */
final class DustMesh implements SubmitNodeCollector.CustomGeometryRenderer {
    private static final Identifier DOT = Identifier.withDefaultNamespace("block/redstone_dust_dot");
    private static final Identifier LINE = Identifier.withDefaultNamespace("block/redstone_dust_line0");
    private static final Identifier ACROSS = Identifier.withDefaultNamespace("block/redstone_dust_line1");
    private static final double HALF_WIDTH = 3.0 / 16;
    private static final float LEFT = 5.0F / 16;
    private static final float RIGHT = 11.0F / 16;
    private static final int FULL_LIGHT = 0xF000F0;
    // 不同方向和位宽各占一层，避免交叉时两个面争用同一深度
    private static final double LINE_HEIGHT = 0.018;
    private static final double LAYER_STEP = 0.003;
    private static final double NODE_HEIGHT = 0.031;
    private final Set<Vec3> nodes = new HashSet<>();
    private final List<Face> faces = new ArrayList<>();
    private final Vec3 camera;
    private final TextureAtlasSprite dot;
    private final TextureAtlasSprite line;
    private final TextureAtlasSprite across;

    /** 每帧从方块图集获取一次，重新加载资源后不会引用旧贴图 */
    DustMesh(Vec3 camera) {
        this.camera = camera;
        AtlasManager manager = Minecraft.getInstance().getAtlasManager();
        TextureAtlas atlas = manager.getAtlasOrThrow(AtlasIds.BLOCKS);
        dot = atlas.getSprite(DOT);
        line = atlas.getSprite(LINE);
        across = atlas.getSprite(ACROSS);
    }

    /** 用粉末结点标记端点和弯角，贴着墙时将结点转到墙面 */
    void node(Vec3 point, Direction normal, int color, double size) {
        // 分支共享的端点和悬停提示只绘制一次
        if (!nodes.add(point)) {
            return;
        }
        Vec3 center = point.subtract(camera).relative(normal, NODE_HEIGHT);
        Vec3 right = new Vec3(size, 0, 0);
        Vec3 down = new Vec3(0, 0, size);
        if (normal.getAxis().isHorizontal()) {
            Direction side = normal.getClockWise();
            right = new Vec3(side.getStepX() * size, 0, side.getStepZ() * size);
            down = new Vec3(0, -size, 0);
        }
        Vec3 start = center.subtract(down);
        Vec3 end = center.add(down);
        faces.add(new Face(start, end, right, normal, color, dot, 0.25F, 0.75F, 0.25F, 0.75F));
    }

    /** 每段以所在格的局部坐标取样，让同一直线跨格时纹理连续 */
    void trace(Vec3 from, Vec3 to, Direction normal, int color, int width) {
        boolean vertical = from.y != to.y;
        boolean alongX = from.x != to.x;
        double begin = from.z;
        double end = to.z;
        TextureAtlasSprite sprite = line;
        Vec3 sideways = new Vec3(HALF_WIDTH, 0, 0);
        double lift = LINE_HEIGHT;
        if (vertical) {
            begin = -from.y;
            end = -to.y;
            sprite = across;
            if (normal.getAxis() == Direction.Axis.X) {
                sideways = new Vec3(0, 0, HALF_WIDTH);
            }
        } else if (alongX) {
            begin = from.x;
            end = to.x;
            sprite = across;
            sideways = new Vec3(0, 0, HALF_WIDTH);
            lift = lift + LAYER_STEP;
        }
        if (width == Socket.BUS) {
            lift = lift + 2 * LAYER_STEP;
        }
        Vec3 startPoint = from.subtract(camera).relative(normal, lift);
        Vec3 endPoint = to.subtract(camera).relative(normal, lift);
        // 固定沿世界坐标取样，交换起点和终点不会把纹理左右翻转
        if (begin > end) {
            double previous = begin;
            begin = end;
            end = previous;
            Vec3 previousPoint = startPoint;
            startPoint = endPoint;
            endPoint = previousPoint;
        }
        double base = Math.floor(begin);
        float top = (float) (begin - base);
        float bottom = (float) (end - base);
        faces.add(new Face(startPoint, endPoint, sideways, normal, color, sprite, LEFT, RIGHT, top, bottom));
    }

    /** 绞线的每一面也使用方块图集，和粉末一起提交 */
    void strand(Vec3 start, Vec3 end, Vec3 offset, Direction face, int color,
                TextureAtlasSprite texture, boolean copper, float length) {
        float u = 0;
        if (copper) {
            u = 0.5F;
        }
        Vec3 from = start.subtract(camera);
        Vec3 to = end.subtract(camera);
        faces.add(new Face(from, to, offset, face, color, texture, u + 0.01F, u + 0.49F, 0, length));
    }

    /** 所有带贴图的面片一次提交 */
    void submit(LevelSubmitContext context) {
        if (!faces.isEmpty()) {
            // 像素贴图只需透明裁切，写入深度后不再随视角重新排序
            RenderType type = RenderTypes.entityCutout(dot.atlasLocation(), false);
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), type, this);
        }
    }

    /** 渲染时只使用已经提取好的顶点和贴图坐标 */
    @Override
    public void render(PoseStack.Pose pose, VertexConsumer buffer) {
        for (Face face : faces) {
            face.draw(pose, buffer);
        }
    }

    /** 单个粉末面片，四个顶点沿线段的两侧展开 */
    private static final class Face {
        private final Vec3 start;
        private final Vec3 end;
        private final Vec3 offset;
        private final Direction normal;
        private final int color;
        private final float left;
        private final float right;
        private final float top;
        private final float bottom;

        /** 取样范围限制在当前精灵内，避免边缘混入旁边的纹理 */
        private Face(Vec3 start, Vec3 end, Vec3 offset, Direction normal, int color,
                     TextureAtlasSprite sprite, float u0, float u1, float v0, float v1) {
            this.start = start;
            this.end = end;
            // 反向走线时也让正面朝外，避免同色线段一侧明显偏暗
            Vec3 along = end.subtract(start);
            Vec3 outward = along.cross(offset);
            Vec3 expected = new Vec3(normal.getStepX(), normal.getStepY(), normal.getStepZ());
            if (outward.dot(expected) < 0) {
                this.offset = offset.reverse();
            } else {
                this.offset = offset;
            }
            this.normal = normal;
            this.color = color;
            left = sprite.getU(u0);
            right = sprite.getU(u1);
            top = sprite.getV(Math.clamp(v0, 0.001F, 0.999F));
            bottom = sprite.getV(Math.clamp(v1, 0.001F, 0.999F));
        }

        /** 一面只画一次，线条和结点使用不同的贴面高度 */
        private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
            vertex(pose, buffer, start.subtract(offset), left, top);
            vertex(pose, buffer, end.subtract(offset), left, bottom);
            vertex(pose, buffer, end.add(offset), right, bottom);
            vertex(pose, buffer, start.add(offset), right, top);
        }

        /** 使用方块图集的纹理坐标和蓝晶线路的颜色 */
        private void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 point, float u, float v) {
            buffer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z);
            buffer.setColor(color);
            buffer.setUv(u, v);
            buffer.setOverlay(OverlayTexture.NO_OVERLAY);
            buffer.setLight(FULL_LIGHT);
            buffer.setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }
}
