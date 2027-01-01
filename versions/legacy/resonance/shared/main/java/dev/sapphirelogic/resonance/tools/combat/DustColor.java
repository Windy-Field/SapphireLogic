package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

/** 将新版使用的十六进制颜色转换成旧版粒子需要的三个颜色分量 */
public final class DustColor {
    /** 三个通道都在零到一之间，粒子大小沿用原来配置 */
    public static DustParticleOptions make(int color, float size) {
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;
        return new DustParticleOptions(new Vector3f(red, green, blue), size);
    }
}
