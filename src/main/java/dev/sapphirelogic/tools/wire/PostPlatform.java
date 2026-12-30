package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** 只在普通粉线输入端监听邻居变化，柱子之间的传输由整个连通段统一处理 */
public abstract class PostPlatform extends Block implements WirePort {
    /** 接线柱的采集属性由清单提供 */
    protected PostPlatform(BlockBehaviour.Properties settings) {
        super(settings);
    }

    /** 红石和蓝晶粉都会发出邻居通知，等同一刻的变化到齐后再更新一次 */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                Orientation orientation, boolean moved) {
        if (state.getValue(PostMode.MODE).input) {
            WireNetwork.mark(level, pos);
        }
    }
}
