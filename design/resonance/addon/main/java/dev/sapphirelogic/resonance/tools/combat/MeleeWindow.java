package dev.sapphirelogic.resonance.tools.combat;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Arrays;

/** 同一尊巨像面对所有玩家共用一份近战记录，任意连续二十刻内最多损失十五点 */
public final class MeleeWindow {
    public static final float LIMIT = 15;
    public static final int TICKS = 20;
    private final long[] times = new long[TICKS];
    private final float[] losses = new float[TICKS];

    /** 只在有人出手时计算剩余额度，跨过整秒边界也不能再打满一次 */
    public float remaining(long now) {
        float total = 0;
        for (int index = 0; index < TICKS; index = index + 1) {
            long age = now - times[index];
            if (age >= 0 && age < TICKS) {
                total = total + losses[index];
            }
        }
        return Math.max(0, LIMIT - total);
    }

    /** 只记录原版实际扣掉的生命值，同一游戏刻命中的多次攻击合并到同一个位置 */
    public void record(long now, float lost) {
        if (lost <= 0) {
            return;
        }
        int index = Math.floorMod(now, TICKS);
        if (times[index] != now) {
            times[index] = now;
            losses[index] = 0;
        }
        losses[index] = losses[index] + lost;
    }

    /** 一场挑战完整结束后清空记录，机关回击从来不进入这份记录 */
    public void clear() {
        Arrays.fill(losses, 0);
    }

    /** 只保存还在生效的几次命中，重进世界不刷新近战额度 */
    public void save(ValueOutput output, long now) {
        for (int index = 0; index < TICKS; index = index + 1) {
            long age = now - times[index];
            if (losses[index] > 0 && age >= 0 && age < TICKS) {
                ValueOutput hit = output.child("Hit" + index);
                hit.putLong("Tick", times[index]);
                hit.putFloat("Lost", losses[index]);
            }
        }
    }

    /** 旧存档没有近战记录，从零开始计算 */
    public void read(ValueInput input) {
        clear();
        for (int index = 0; index < TICKS; index = index + 1) {
            ValueInput hit = input.childOrEmpty("Hit" + index);
            times[index] = hit.getLongOr("Tick", 0);
            losses[index] = hit.getFloatOr("Lost", 0);
        }
    }
}
