package dev.sapphirelogic.tools.block;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 1.20.1 和 1.21.1 都可以单独设置方块被活塞推动时的行为 */
public final class BlockDefaults {
    /** 按清单选择活塞行为，普通方块保留原版默认值 */
    static BlockBehaviour.Properties create(BlockDefinition block) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        if (block.replaceable) {
            properties.replaceable();
        }
        if (block.ignitedByLava) {
            properties.ignitedByLava();
        }
        if (block.piston == BlockDefinition.Piston.IMMOVEABLE) {
            properties.pushReaction(PushReaction.BLOCK);
        } else if (block.piston == BlockDefinition.Piston.POPPED) {
            properties.pushReaction(PushReaction.DESTROY);
        }
        return properties;
    }

    /** 蓝晶粉被推时像红石粉一样破坏 */
    public static BlockBehaviour.Properties forDust(BlockBehaviour.Properties properties) {
        properties.pushReaction(PushReaction.DESTROY);
        return properties;
    }
}
