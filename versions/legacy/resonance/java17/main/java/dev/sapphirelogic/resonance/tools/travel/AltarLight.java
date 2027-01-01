package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 只向正在跟踪区块的连接发送这个祭坛的蓄能拍数 */
public final class AltarLight {
    public static final ResourceLocation TYPE = new ResourceLocation("sapphirelogic_resonance", "altar_light");
    public static final int STOP = -1;
    public static final int REFRESH = 10;
    public final BlockPos center;
    public final int beats;

    /** 客户端读取完整消息后保存不可变的落点 */
    public AltarLight(BlockPos center, int beats) {
        this.center = center.immutable();
        this.beats = beats;
    }

    /** 每名玩家使用自己的消息缓冲，不共享已经发送的字节 */
    static void send(ServerLevel level, BlockPos center, int beats) {
        for (ServerPlayer player : PlayerLookup.tracking(level, center)) {
            if (ServerPlayNetworking.canSend(player, TYPE)) {
                var message = PacketByteBufs.create();
                message.writeBlockPos(center);
                message.writeByte(beats);
                ServerPlayNetworking.send(player, TYPE, message);
            }
        }
    }
}
