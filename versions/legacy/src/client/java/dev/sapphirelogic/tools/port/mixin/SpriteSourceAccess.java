package dev.sapphirelogic.tools.port.mixin;

import com.google.common.collect.BiMap;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 访问旧版独立的图集来源表，运行时由 Mixin 提供访问方法 */
@Mixin(SpriteSources.class)
public interface SpriteSourceAccess {
    /** 为本模组注册矿石图层，保持其他图集来源不变 */
    @Accessor("TYPES")
    static BiMap<ResourceLocation, SpriteSourceType> sources() {
        throw new AssertionError("图集访问器没有加载");
    }
}
