package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 接线只保存方块坐标、设备 ID 和插口名，不保存瞬时电平 */
public final class Endpoint {
    public final BlockPos pos;
    public final ResourceLocation device;
    public final String name;

    /** 从命中的方块确定设备身份 */
    public Endpoint(BlockPos pos, BlockState state, String name) {
        this.pos = pos.immutable();
        this.device = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        this.name = name;
    }

    /** 从本模组写出的记录还原端口 */
    public Endpoint(String saved) {
        String[] fields = saved.split(",", 3);
        pos = BlockPos.of(Long.parseLong(fields[0]));
        device = ResourceLocation.parse(fields[1]);
        name = fields[2];
    }

    /** 同一方块可能有多个端口，坐标和端口名都相同才算同一个接点 */
    public boolean matches(Endpoint other) {
        return pos.equals(other.pos) && name.equals(other.name);
    }

    /** 将端口编码成存档和网络都能使用的字符串 */
    public String save() {
        return pos.asLong() + "," + device + "," + name;
    }

    /** 卸载的区块不强制加载，同位置换了设备也不继承之前的连接 */
    public Socket resolve(Level level) {
        if (!SapphireSignal.loaded(level, pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(BuiltInRegistries.BLOCK.get(device))) {
            return null;
        }
        return SocketDevice.find(state, name);
    }
}
