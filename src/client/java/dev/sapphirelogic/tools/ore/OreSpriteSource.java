package dev.sapphirelogic.tools.ore;

import com.mojang.serialization.MapCodec;
import dev.sapphirelogic.SapphireLogic;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.List;
import java.util.Optional;

/** 只在加载资源时合成两种矿石的纹理，方块和背包图标共用同一张图集 */
public final class OreSpriteSource implements SpriteSource {
    private static final Identifier TYPE = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "ore_layers");
    private static final MapCodec<OreSpriteSource> CODEC = MapCodec.unit(new OreSpriteSource());

    /** 注册到客户端图集，独立服务器不需要读取任何贴图 */
    public static void register() {
        Registry.register(BuiltInClientRegistries.SPRITE_SOURCE_TYPE, TYPE, CODEC);
    }

    /** 每种石质分别使用对应的红石矿底纹，矿点的位置仍由蓝晶矿决定 */
    @Override
    public void run(ResourceManager resources, Output output) {
        addOre(resources, output, "sapphire_ore", "redstone_ore", "stone");
        addOre(resources, output, "deepslate_sapphire_ore", "deepslate_redstone_ore", "deepslate");
    }

    /** 资源包若直接提供了蓝晶矿的替换材质，优先保留玩家的完整贴图 */
    private void addOre(ResourceManager resources, Output output, String name, String reference, String rock) {
        Identifier sprite = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "block/" + name);
        Identifier file = TEXTURE_ID_CONVERTER.idToFile(sprite);
        List<Resource> layers = resources.getResourceStack(file);
        if (layers.size() != 1) {
            return;
        }
        Optional<Resource> base = resources.getResource(texture(rock));
        Optional<Resource> ore = resources.getResource(texture(reference));
        if (base.isPresent() && ore.isPresent()) {
            output.add(sprite, new OreSprite(sprite, layers.getFirst(), ore.get(), base.get()));
        }
    }

    /** 将游戏里的岩石名称转成资源包内的文件位置 */
    private Identifier texture(String name) {
        Identifier sprite = Identifier.withDefaultNamespace("block/" + name);
        return TEXTURE_ID_CONVERTER.idToFile(sprite);
    }

    /** 让资源重载时仍能识别这一类图集来源 */
    @Override
    public MapCodec<OreSpriteSource> codec() {
        return CODEC;
    }
}
