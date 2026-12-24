package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import dev.sapphirelogic.tools.port.Socket;
import dev.sapphirelogic.tools.port.SocketDevice;
import java.util.List;
import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 直接使用原有蓝宝石块作为恒定电源，六个面都输出 1 */
public final class SapphireSource extends Block implements WirePort, SocketDevice {
    /** 保留原有材料的硬度、亮度和采集条件 */
    private SapphireSource(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 蓝宝石块无需开关 */
    @Override
    public boolean outputs(BlockState state, Direction face) {
        return true;
    }

    /** 保留接线功能，瞄准蓝宝石块时不显示白框和电平提示 */
    @Override
    public boolean showSocketHint() {
        return false;
    }

    /** 顶面中心是单比特接线口，四周保留普通交互空间 */
    @Override
    public List<Socket> sockets(BlockState state) {
        return List.of(Socket.bit("Y", false, true, null, Socket.top(Direction.NORTH, 8, 16, 8)));
    }

    /** 让已有的蓝宝石块登记类复用原先的 ID */
    public static final class Factory implements PlacedBlockFactory {
        /** 根据清单中的属性创建电源 */
        @Override
        public Block create(BlockBehaviour.Properties properties) {
            return new SapphireSource(properties);
        }
    }
}
