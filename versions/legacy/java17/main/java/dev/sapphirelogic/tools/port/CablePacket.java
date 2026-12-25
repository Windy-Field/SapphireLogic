package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** 只向客户端发送可见连线和自己的接线起点，客户端不能写入世界数据 */
public final class CablePacket {
    public static final ResourceLocation TYPE = new ResourceLocation(SapphireLogic.MOD_ID, "ports");
    static final int PER_PACKET = 256;
    public final boolean reset;
    public final List<Cable> cables;
    public final Endpoint start;

    /** 首包清除上次快照，后续包只追加同一批连线 */
    CablePacket(boolean reset, List<Cable> cables, Endpoint start) {
        this.reset = reset;
        this.cables = List.copyOf(cables);
        this.start = start;
    }

    /** 仅同步端点和玩家选择，材料消耗由服务端保管 */
    FriendlyByteBuf encode() {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeBoolean(reset);
        buffer.writeBoolean(start != null);
        if (start != null) {
            buffer.writeUtf(start.save());
        }
        buffer.writeVarInt(cables.size());
        for (Cable cable : cables) {
            buffer.writeUtf(cable.source.save());
            buffer.writeUtf(cable.target.save());
        }
        return buffer;
    }

    /** 按发送顺序还原所有可见端点 */
    public static CablePacket decode(FriendlyByteBuf buffer) {
        boolean reset = buffer.readBoolean();
        Endpoint start = null;
        if (buffer.readBoolean()) {
            start = new Endpoint(buffer.readUtf());
        }
        int count = buffer.readVarInt();
        if (count < 0 || count > PER_PACKET) {
            throw new IllegalArgumentException("线缆同步数量异常");
        }
        List<Cable> cables = new ArrayList<>();
        for (int index = 0; index < count; index = index + 1) {
            Endpoint source = new Endpoint(buffer.readUtf());
            Endpoint target = new Endpoint(buffer.readUtf());
            cables.add(new Cable(source, target, CableMaterial.NONE));
        }
        return new CablePacket(reset, cables, start);
    }
}
