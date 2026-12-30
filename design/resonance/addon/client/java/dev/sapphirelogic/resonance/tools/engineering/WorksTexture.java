package dev.sapphirelogic.resonance.tools.engineering;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** 机械运动件共用一张纹理。近处保持方形像素，缩小时从预先过滤好的小图采样 */
public final class WorksTexture extends TextureProvider2d {
    public static final Identifier ID = ValleyBlocks.id("textures/entity/works.png");
    static final int SIZE = 512;
    static final int COLUMNS = 4;
    static final int WIDTH = 128;
    static final int HEIGHT = 64;
    private static final int MAX_LEVEL = 4;

    /** 交给原版材质管理器处理资源包重载、释放和重新上传 */
    public static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(WorksTexture::install);
    }

    /** 客户端启动完成后纹理管理器才可用，专用服务器没有这些类型 */
    private static void install(Minecraft game) {
        game.getTextureManager().registerProvider(ID, new WorksTexture());
    }

    /** 在加载时生成一次多级缩小图，近屏放大时仍按资源包的过滤偏好取色 */
    @Override
    public TextureResources createTexture(TextureContents contents, Identifier name) {
        NativeImage image = contents.image();
        int levels = Math.min(MAX_LEVEL, Minecraft.getInstance().options.mipmapLevels().get());
        if (image.getWidth() < SIZE || image.getHeight() < SIZE || levels < 1) {
            return super.createTexture(contents, name);
        }
        var base = new NativeImage[]{image};
        var pyramid = MipmapGenerator.generateMipLevels(name, base, levels, MipmapStrategy.MEAN, 0, Transparency.NONE);
        try {
            return upload(name, pyramid, contents.blur());
        } finally {
            // 第一层仍归资源管理器所有，其余小图上传完即可释放
            for (int level = 1; level < pyramid.length; level = level + 1) {
                pyramid[level].close();
            }
        }
    }

    /** 木纹缩小时做线性过滤，避免细小亮点在两个像素间来回跳动 */
    private TextureResources upload(Identifier name, NativeImage[] pyramid, boolean blur) {
        var device = RenderSystem.getDevice();
        int usage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        int width = pyramid[0].getWidth();
        int height = pyramid[0].getHeight();
        var texture = device.createTexture(name::toString, usage, GpuFormat.RGBA8_UNORM, width, height, 1, pyramid.length);
        try {
            var commands = device.createCommandEncoder();
            for (int level = 0; level < pyramid.length; level = level + 1) {
                pyramid[level].writeToGpuTexture(commands, texture, level, 0, 0, 0);
            }
            var zoom = FilterMode.NEAREST;
            if (blur) {
                zoom = FilterMode.LINEAR;
            }
            var edge = AddressMode.CLAMP_TO_EDGE;
            var sampler = RenderSystem.getSamplerCache().getSampler(edge, edge, FilterMode.LINEAR, zoom, true);
            return new TextureResources(texture, device.createTextureView(texture), sampler);
        } catch (RuntimeException failure) {
            texture.close();
            throw failure;
        }
    }
}
