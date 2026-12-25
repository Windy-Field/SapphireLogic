package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** 只向客户端发送可见连线和自己的接线起点，客户端不能写入世界数据 */
public final class CablePacket implements CustomPacketPayload {
    public static final Type<CablePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, "ports"));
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

    /** 给 Fabric 确认这是端口同步消息 */
    @Override
    public Type<CablePacket> type() {
        return TYPE;
    }

    /** 每个端点和存档共用同一套格式 */
    static final class Format implements StreamCodec<RegistryFriendlyByteBuf, CablePacket> {
        /** 不发送生存模式扣料记录，这些数据只由服务端维护 */
        @Override
        public void encode(RegistryFriendlyByteBuf buffer, CablePacket packet) {
            buffer.writeBoolean(packet.reset);
            buffer.writeBoolean(packet.start != null);
            if (packet.start != null) {
                buffer.writeUtf(packet.start.save());
            }
            buffer.writeVarInt(packet.cables.size());
            for (Cable cable : packet.cables) {
                buffer.writeUtf(cable.source.save());
                buffer.writeUtf(cable.target.save());
            }
        }

        /** 按发送顺序还原所有可见端点 */
        @Override
        public CablePacket decode(RegistryFriendlyByteBuf buffer) {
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
}
