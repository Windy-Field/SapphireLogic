package dev.rubylogic.tools.wire;

import dev.rubylogic.tools.item.PlacedBlockFactory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 红晶粉落在地面后变成可瞬间拆除的薄线路 */
public final class RubyWireFactory implements PlacedBlockFactory {
    /** 线路不阻挡行走，活塞推动时像原版红石粉一样脱落 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        properties.noCollision();
        properties.instabreak();
        properties.pushReaction(PushReaction.POPPED);
        return new RubyWireBlock(properties);
    }
}
