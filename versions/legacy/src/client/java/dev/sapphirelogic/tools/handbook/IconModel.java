package dev.sapphirelogic.tools.handbook;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;

/** 旧版从烘焙好的模型中读取顶点，使用与背包相同的观察角度 */
final class IconModel {
    /** 普通物品只看贴图，立体物品还要考虑旋转后所在的位置 */
    static void measure(ItemStack stack, BookIcon.Bounds bounds) {
        Minecraft game = Minecraft.getInstance();
        var model = game.getItemRenderer().getModel(stack, game.level, null, 0);
        if (!model.usesBlockLight()) {
            var sprite = model.getParticleIcon().contents();
            if (sprite.getUniqueFrames().count() > 1) {
                bounds.full();
            } else {
                bounds.sprite(sprite.width(), sprite.height(), sprite::isTransparent);
            }
            return;
        }
        PoseStack pose = new PoseStack();
        model.getTransforms().gui.apply(false, pose);
        pose.translate(-0.5F, -0.5F, -0.5F);
        // 不指定方向的面片和六个朝向的面片分别存放
        includeFaces(model, pose, null, bounds);
        for (Direction face : Direction.values()) {
            includeFaces(model, pose, face, bounds);
        }
    }

    /** 面片由四个顶点组成，每个顶点的前三项存放位置 */
    private static void includeFaces(BakedModel model, PoseStack pose, Direction face, BookIcon.Bounds bounds) {
        var random = RandomSource.create(42);
        for (var quad : model.getQuads(null, face, random)) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            for (int index = 0; index < 4; index = index + 1) {
                int start = index * stride;
                float x = Float.intBitsToFloat(vertices[start]);
                float y = Float.intBitsToFloat(vertices[start + 1]);
                float z = Float.intBitsToFloat(vertices[start + 2]);
                Vector4f point = new Vector4f(x, y, z, 1);
                point.mul(pose.last().pose());
                bounds.include(point.x(), point.y());
            }
        }
    }
}
