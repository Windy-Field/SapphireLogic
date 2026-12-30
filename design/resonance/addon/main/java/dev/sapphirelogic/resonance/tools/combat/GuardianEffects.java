package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** 每种守卫提供出场和倒下时的声音、粒子与时长，伤害与掉落仍由战斗和原版实体处理 */
public abstract class GuardianEffects {
    protected static final DustParticleOptions CYAN = new DustParticleOptions(0x60ECFF, 1.3F);
    protected static final DustParticleOptions COPPER = new DustParticleOptions(0xFB9937, 1.25F);
    public final int entranceTicks;
    public final int defeatTicks;

    /** 动作时长与客户端共用，以便落锤、落盾和声音在同一刻发生 */
    protected GuardianEffects(int entranceTicks, int defeatTicks) {
        this.entranceTicks = entranceTicks;
        this.defeatTicks = defeatTicks;
    }

    /** 开战前的准备动作没有伤害 */
    public abstract void entrance(ServerLevel level, Mob guardian, int tick);

    /** 原版死亡流程开始后只演出一次，不重复结算奖励 */
    public abstract void defeat(ServerLevel level, Mob guardian, int tick);

    /** 沿水平圆周画一圈光，角度等分，半径改变时各处间隔保持均匀 */
    protected void ring(ServerLevel level, Mob guardian, double height, double radius, DustParticleOptions color) {
        int count = Math.clamp((int) (radius * 7), 12, 40);
        for (int index = 0; index < count; index = index + 1) {
            double angle = index * Math.TAU / count;
            double x = guardian.getX() + radius * Math.cos(angle);
            double z = guardian.getZ() + radius * Math.sin(angle);
            level.sendParticles(color, x, guardian.getY() + height, z, 1, 0, 0, 0, 0);
        }
    }

    /** 只在铜件撞击或断电的瞬间迸出少量火花 */
    protected void sparks(ServerLevel level, Mob guardian, double height, double width, int count) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, guardian.getX(), guardian.getY() + height,
                guardian.getZ(), count, width, 0.3, width, 0.11);
    }
}
