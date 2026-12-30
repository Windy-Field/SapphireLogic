package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 裸线、带盖线和交叉线统一使用同一组放置属性 */
public final class SapphireWireFactory implements PlacedBlockFactory {
    /** 蓝晶粉本身是可放置的物品，交叉点由盖板上的第二份粉末形成 */
    @Override
    public Block create(BlockBehaviour.Properties properties) {
        return new SapphireWireBlock(settings(properties));
    }

    /** 盖板需要承重，裸线使用空碰撞箱，两种状态都不遮光 */
    static BlockBehaviour.Properties settings(BlockBehaviour.Properties properties) {
        BlockBehaviour.Properties wire = WirePlatform.prepare(properties);
        wire.noOcclusion();
        wire.instabreak();
        wire.lightLevel(SapphireDustAppearance::light);
        return wire;
    }
}
