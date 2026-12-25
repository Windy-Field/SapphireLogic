package dev.sapphirelogic.tools.ore;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FastColor.ABGR32;
import net.minecraft.server.packs.resources.ResourceMetadata;

import java.io.IOException;
import java.io.InputStream;

/** 在客户端合并晶粒和岩石，只把合成结果交给游戏，不导出原版素材 */
final class OreSprite implements SpriteSource.SpriteSupplier {
    private static final int BLUE_CONTRAST = 40;
    private static final int RED_CONTRAST = 10;
    private final ResourceLocation sprite;
    private final Resource crystals;
    private final Resource reference;
    private final Resource rock;

    /** 保存本次资源加载使用的三层材质 */
    OreSprite(ResourceLocation sprite, Resource crystals, Resource reference, Resource rock) {
        this.sprite = sprite;
        this.crystals = crystals;
        this.reference = reference;
        this.rock = rock;
    }

    /** 使用当前资源包的分辨率，遇到无法读取的岩石材质时退回模组自带的完整贴图 */
    @Override
    public SpriteContents apply(SpriteResourceLoader loader) {
        try (NativeImage blue = read(crystals);
             NativeImage red = read(reference);
             NativeImage base = read(rock)) {
            int size = Math.max(blue.getWidth(), base.getWidth());
            size = Math.max(size, red.getWidth());
            NativeImage result = new NativeImage(size, size, false);
            boolean matchingPack = reference.sourcePackId().equals(rock.sourcePackId());
            for (int row = 0; row < size; row = row + 1) {
                for (int column = 0; column < size; column = column + 1) {
                    int color = sample(blue, column, row, size);
                    if (ABGR32.blue(color) - ABGR32.red(color) < BLUE_CONTRAST) {
                        color = sample(red, column, row, size);
                        // 红石晶粒的位置用岩石补齐，避免蓝色矿点之间残留红点
                        if (!matchingPack || ABGR32.red(color) - ABGR32.blue(color) >= RED_CONTRAST) {
                            color = sample(base, column, row, size);
                        }
                    }
                    result.setPixelRGBA(column, row, color);
                }
            }
            return new SpriteContents(sprite, new FrameSize(size, size), result, ResourceMetadata.EMPTY);
        } catch (IOException error) {
            return loader.loadSprite(sprite, crystals);
        }
    }

    /** 读完立刻关闭资源流，像素数据在合成完成后统一释放 */
    private NativeImage read(Resource resource) throws IOException {
        try (InputStream stream = resource.open()) {
            return NativeImage.read(stream);
        }
    }

    /** 按像素格对齐不同尺寸的贴图，保留矿点边缘 */
    private int sample(NativeImage image, int column, int row, int size) {
        int x = column * image.getWidth() / size;
        int y = row * Math.min(image.getWidth(), image.getHeight()) / size;
        return image.getPixelRGBA(x, y);
    }
}
