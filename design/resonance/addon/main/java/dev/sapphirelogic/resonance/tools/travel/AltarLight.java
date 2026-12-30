package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 服务器只同步祭坛中心和已完成的拍数，客户端负责绘制连续的四束光 */
public final class AltarLight implements CustomPacketPayload {
    public static final Type<AltarLight> TYPE = new Type<>(Identifier.parse("sapphirelogic_resonance:altar_light"));
    public static final int STOP = -1;
    public static final int REFRESH = 10;
    public final BlockPos center;
    public final int beats;

    /** 坐标在消息发出后不再随方块遍历游标变化 */
    private AltarLight(BlockPos center, int beats) {
        this.center = center.immutable();
        this.beats = beats;
    }

    /** 仅允许客户端接收显示状态，激活条件始终由服务器判断 */
    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, new Format());
    }

    /** 只通知正在跟踪该区块的玩家，避免给其他维度发消息 */
    static void send(ServerLevel level, BlockPos center, int beats) {
        AltarLight light = new AltarLight(center, beats);
        for (ServerPlayer player : PlayerLookup.tracking(level, center)) {
            if (ServerPlayNetworking.canSend(player, TYPE)) {
                ServerPlayNetworking.send(player, light);
            }
        }
    }

    /** 将消息交给本模组的光束接收器 */
    @Override
    public Type<AltarLight> type() {
        return TYPE;
    }

    /** 沿用游戏的方块坐标格式，单个字节就能保存全部蓄能状态 */
    private static final class Format implements StreamCodec<RegistryFriendlyByteBuf, AltarLight> {
        /** 顺序写入中心和进度 */
        @Override
        public void encode(RegistryFriendlyByteBuf buffer, AltarLight packet) {
            buffer.writeBlockPos(packet.center);
            buffer.writeByte(packet.beats);
        }

        /** 负值表示最后一名玩家已经离开 */
        @Override
        public AltarLight decode(RegistryFriendlyByteBuf buffer) {
            return new AltarLight(buffer.readBlockPos(), buffer.readByte());
        }
    }
}
