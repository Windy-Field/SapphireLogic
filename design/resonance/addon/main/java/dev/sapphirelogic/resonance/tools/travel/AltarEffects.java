package dev.sapphirelogic.resonance.tools.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** 四角的蓝光沿对角线向上汇合，声音和提示只在本次蓄能中出现 */
public final class AltarEffects {
    private static final DustParticleOptions BLUE = new DustParticleOptions(0x358DFF, 1.1F);
    private static final DustParticleOptions SKY = new DustParticleOptions(0x93E8FF, 0.85F);
    private static final int[] SIDES = {-1, 1};

    /** 按实际游戏刻移动四束粒子，同一座祭坛上的多人共用一次绘制 */
    public static void gather(ServerLevel level, BlockPos center) {
        long time = level.getGameTime();
        if (time % 2 != 0) {
            return;
        }
        double progress = time % 20 / 20.0;
        double distance = 1.0 - 0.85 * progress;
        double height = center.getY() + 1.72 + progress * 1.25;
        for (int x : SIDES) {
            for (int z : SIDES) {
                double east = center.getX() + 0.5 + x * distance;
                double south = center.getZ() + 0.5 + z * distance;
                level.sendParticles(BLUE, east, height, south, 1, 0.02, 0.02, 0.02, 0);
                level.sendParticles(SKY, east, height + 0.08, south, 1, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    /** 每个完整振荡周期发出一次由低到高的紫晶声 */
    public static void beat(ServerLevel level, BlockPos center, int step) {
        float pitch = 0.7F + step * 0.17F;
        level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, pitch);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.getX() + 0.5, center.getY() + 1.2,
                center.getZ() + 0.5, 8, 0.45, 0.12, 0.45, 0.04);
    }

    /** 落地时在目标位置闪一下，方便玩家判断传送已经结束 */
    public static void arrive(ServerPlayer player, boolean atSpawn) {
        ServerLevel level = player.level();
        if (atSpawn) {
            tell(player, "spawn");
        } else if (level.dimension() == Passage.VALLEY) {
            tell(player, "valley");
        } else {
            tell(player, "home");
        }
        level.sendParticles(SKY, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.55, 0.75, 0.55, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.BLOCKS, 0.85F, 1.25F);
    }

    /** 临时提示使用原版动作栏，不在聊天记录里反复刷屏 */
    public static void tell(ServerPlayer player, String message) {
        player.sendOverlayMessage(Component.translatable("sapphirelogic_resonance.travel." + message));
    }

    /** 进度只发给正在蓄能的玩家 */
    public static void progress(ServerPlayer player, int step, int total) {
        player.sendOverlayMessage(Component.translatable("sapphirelogic_resonance.travel.progress", step, total));
    }
}
