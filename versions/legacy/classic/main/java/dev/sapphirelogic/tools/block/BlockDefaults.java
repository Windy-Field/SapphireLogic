package dev.sapphirelogic.tools.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

/** 1.19.4 及更早版本由材质决定活塞行为，必须在创建属性时选好材质 */
public final class BlockDefaults {
    /** 仅在需要覆盖原版的易燃性或替换规则时创建新材质 */
    static BlockBehaviour.Properties create(BlockDefinition block) {
        Material base = chooseMaterial(block);
        if (!block.ignitedByLava && !block.replaceable) {
            return BlockBehaviour.Properties.of(base);
        }
        Material material = new Material(
                base.getColor(),
                base.isLiquid(),
                base.isSolid(),
                base.blocksMotion(),
                base.isSolidBlocking(),
                block.ignitedByLava,
                block.replaceable,
                base.getPushReaction()
        );
        return BlockBehaviour.Properties.of(material);
    }

    /** 旧版不能更改已选的材质，铺粉前用原版红石粉的装饰材质重新创建属性 */
    public static BlockBehaviour.Properties forDust(BlockBehaviour.Properties properties) {
        return BlockBehaviour.Properties.of(Material.DECORATION);
    }

    /** 重金属无法推动，装饰物被推时破坏，石头可以正常推拉 */
    private static Material chooseMaterial(BlockDefinition block) {
        if (block.piston == BlockDefinition.Piston.IMMOVEABLE) {
            return Material.HEAVY_METAL;
        }
        if (block.piston == BlockDefinition.Piston.POPPED) {
            return Material.DECORATION;
        }
        return Material.STONE;
    }
}
