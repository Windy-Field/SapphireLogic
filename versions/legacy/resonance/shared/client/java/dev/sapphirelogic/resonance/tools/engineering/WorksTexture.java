package dev.sapphirelogic.resonance.tools.engineering;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;

/** 水轮和转轴共用一张独立材质，保留远处木板的缩小采样层 */
public final class WorksTexture extends AbstractTexture {
    public static final ResourceLocation ID = ValleyBlocks.id("textures/entity/works.png");
    static final int SIZE = 512;
    static final int COLUMNS = 4;
    static final int WIDTH = 128;
    static final int HEIGHT = 64;
    private static final int MAX_LEVEL = 4;

    /** 纹理管理器完成首次初始化后再注册 */
    public static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(WorksTexture::install);
    }

    /** 资源重载仍由原版纹理管理器调用 */
    private static void install(Minecraft game) {
        game.getTextureManager().register(ID, new WorksTexture());
    }

    /** 各层上传完就释放图片内存，旧显卡也能按实际设置减少层数 */
    @Override
    public void load(ResourceManager assets) throws IOException {
        try (var stream = assets.open(ID); var original = NativeImage.read(stream)) {
            int levels = Math.min(MAX_LEVEL, Minecraft.getInstance().options.mipmapLevels().get());
            if (original.getWidth() < SIZE || original.getHeight() < SIZE) {
                levels = 0;
            }
            NativeImage[] base = {original};
            var pyramid = MipmapGenerator.generateMipLevels(base, levels);
            try {
                TextureUtil.prepareImage(getId(), levels, original.getWidth(), original.getHeight());
                for (int level = 0; level < pyramid.length; level = level + 1) {
                    NativeImage image = pyramid[level];
                    image.upload(level, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, true, levels > 0, false);
                }
                setFilter(false, levels > 0);
            } finally {
                for (int level = 1; level < pyramid.length; level = level + 1) {
                    pyramid[level].close();
                }
            }
        }
    }
}
