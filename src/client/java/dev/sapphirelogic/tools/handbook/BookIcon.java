package dev.sapphirelogic.tools.handbook;

import net.minecraft.world.item.ItemStack;

/** 书签图标以实际可见部分为中心，上下各留两个像素 */
final class BookIcon {
    static final int HALF = 8;
    private static final int MAX_SIZE = 14;
    final ItemStack stack;
    final float scale;
    final float offsetX;
    final float offsetY;

    /** 方块和纸片物品都先换算到以物品中心为原点、向上为正的坐标系 */
    BookIcon(ItemStack stack) {
        this.stack = stack;
        Bounds bounds = new Bounds();
        IconModel.measure(stack, bounds);
        if (bounds.left >= bounds.right || bounds.bottom >= bounds.top) {
            bounds.full();
        }
        float span = Math.max(bounds.right - bounds.left, bounds.top - bounds.bottom);
        scale = Math.min(1, MAX_SIZE / (span * HALF * 2));
        offsetX = -(bounds.left + bounds.right) * HALF;
        offsetY = (bounds.bottom + bounds.top) * HALF;
    }

    /** 记录模型经过物品栏旋转、平移和缩放后占用的范围 */
    static final class Bounds {
        private float left = Float.POSITIVE_INFINITY;
        private float right = Float.NEGATIVE_INFINITY;
        private float bottom = Float.POSITIVE_INFINITY;
        private float top = Float.NEGATIVE_INFINITY;

        /** 把一个可见的点纳入范围 */
        void include(float x, float y) {
            if (Float.isFinite(x) && Float.isFinite(y)) {
                left = Math.min(left, x);
                right = Math.max(right, x);
                bottom = Math.min(bottom, y);
                top = Math.max(top, y);
            }
        }

        /** 动态贴图始终保留整格空间，以免书本开合时图标左右跳动 */
        void full() {
            left = -0.5F;
            right = 0.5F;
            bottom = -0.5F;
            top = 0.5F;
        }

        /** 静态贴图只计算非透明的像素，忽略画布上不对称的空白 */
        void sprite(int width, int height, Transparency pixels) {
            for (int row = 0; row < height; row = row + 1) {
                for (int column = 0; column < width; column = column + 1) {
                    if (!pixels.isTransparent(0, column, row)) {
                        include((float) column / width - 0.5F, 0.5F - (float) row / height);
                        include((float) (column + 1) / width - 0.5F, 0.5F - (float) (row + 1) / height);
                    }
                }
            }
        }
    }

    /** 不同游戏版本的贴图都能查询指定帧中的透明像素 */
    interface Transparency {
        /** 当前坐标完全透明时返回真 */
        boolean isTransparent(int frame, int column, int row);
    }
}
