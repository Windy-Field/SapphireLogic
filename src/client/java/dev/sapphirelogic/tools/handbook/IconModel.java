package dev.sapphirelogic.tools.handbook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** 读取本次资源加载后的物品栏模型，不改动物品栏本身的显示 */
final class IconModel {
    /** 立体物品使用游戏计算的投影边界，普通物品按贴图可见部分定位 */
    static void measure(ItemStack stack, BookIcon.Bounds bounds) {
        Minecraft game = Minecraft.getInstance();
        var model = new ItemStackRenderState();
        game.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, game.level, null, 0);
        if (model.isEmpty()) {
            return;
        }
        if (model.usesBlockLight()) {
            var box = model.getModelBoundingBox();
            bounds.include((float) box.minX, (float) box.minY);
            bounds.include((float) box.maxX, (float) box.maxY);
            return;
        }
        var material = model.pickParticleMaterial(RandomSource.create(0));
        if (material == null) {
            return;
        }
        var sprite = material.sprite().contents();
        if (sprite.isAnimated()) {
            bounds.full();
        } else {
            bounds.sprite(sprite.width(), sprite.height(), sprite::isTransparent);
        }
    }
}
