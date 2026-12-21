package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** 仅对没有支撑面的部分绘制细绞线，连续跨格时只在两端加铜箍 */
final class BraidMesh {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "block/suspended_braid");
    private static final double BIT_RADIUS = 0.023;
    private static final double BUS_RADIUS = 0.032;
    private static final double COLLAR = 0.075;
    private final DustMesh mesh;
    private final TextureAtlasSprite braid;

    /** 绞线使用和粉末相同的图集，资源包可以单独替换 */
    BraidMesh(DustMesh mesh) {
        this.mesh = mesh;
        AtlasManager manager = Minecraft.getInstance().getAtlasManager();
        TextureAtlas atlas = manager.getAtlasOrThrow(AtlasIds.BLOCKS);
        braid = atlas.getSprite(TEXTURE);
    }

    /** 保持线芯贯通，铜箍略宽，短跨距时自动缩短铜箍 */
    void draw(Vec3 from, Vec3 to, int width, int color, boolean first, boolean last) {
        double radius = BIT_RADIUS;
        if (width == Socket.BUS) {
            radius = BUS_RADIUS;
        }
        Vec3 start = from.add(0, radius, 0);
        Vec3 end = to.add(0, radius, 0);
        Vec3 span = end.subtract(start);
        double length = span.length();
        double cuff = Math.min(COLLAR, length / 4);
        Vec3 inset = span.normalize().scale(cuff);
        tube(start, end, radius, color, false);
        if (first) {
            tube(start, start.add(inset), radius * 1.28, 0xFFFFFFFF, true);
        }
        if (last) {
            tube(end.subtract(inset), end, radius * 1.28, 0xFFFFFFFF, true);
        }
    }

    /** 选出垂直于走线方向的四个面，按线长截取绞纹 */
    private void tube(Vec3 start, Vec3 end, double radius, int color, boolean copper) {
        Vec3 axis = end.subtract(start).normalize();
        float length = (float) start.distanceTo(end);
        if (copper) {
            length = 1;
        }
        for (Direction face : Direction.values()) {
            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
            if (Math.abs(axis.dot(normal)) > 0.5) {
                continue;
            }
            Vec3 side = normal.cross(axis).scale(radius);
            Vec3 from = start.relative(face, radius);
            Vec3 to = end.relative(face, radius);
            mesh.strand(from, to, side, face, color, braid, copper, length);
        }
    }
}
