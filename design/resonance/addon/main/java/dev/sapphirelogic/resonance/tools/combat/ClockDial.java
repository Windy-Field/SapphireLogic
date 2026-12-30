package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 每小节只接通一条对角线上的两个写入台。两个玩家同时按键也只能存一次 */
public final class ClockDial {
    private static final int MARK_RADIUS = 6;
    private static final int MARKS = 3;
    private final ClockDisplay display = new ClockDisplay();
    private final List<ClockStation> stations = new ArrayList<>();
    private BlockPos center;
    private int first = -1;
    private ClockStation saved;

    /** 读档、唤醒和结束时先清空四个台子，上一轮的高电平不能带进新挑战 */
    public void reset(ServerLevel level, BlockPos origin) {
        first = -1;
        display.bind(level, origin);
        if (!origin.equals(center)) {
            center = origin.immutable();
            stations.clear();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                stations.add(new ClockStation(center, side));
            }
        }
        silence(level);
    }

    /** 唤醒或回击时，钟面停在十二点或刚才的时标 */
    public void show(ServerLevel level, boolean stalled) {
        display.show(level, stalled);
    }

    /** 大钟和巨像使用同一个起拍时间，暂停挑战时一起撤下输出 */
    public void tick(ServerLevel level, int time, int duration) {
        display.tick(level, time, duration);
    }

    /** 首次选择离玩家最近的按钮，此后轮流切换两条对角线 */
    public void start(ServerLevel level, BlockPos player) {
        if (stations.isEmpty()) {
            return;
        }
        if (first < 0) {
            first = closest(player);
        } else {
            first = (first + 1) % stations.size();
        }
        int opposite = (first + 2) % stations.size();
        for (int index = 0; index < stations.size(); index = index + 1) {
            stations.get(index).enable(level, index == first || index == opposite);
        }
    }

    /** 同一条对角线的两个按钮都有效，按下其中任何一个都能存住下一锤 */
    public boolean capture(ServerLevel level, int elapsed) {
        if (saved != null) {
            return false;
        }
        for (ClockStation station : stations) {
            if (station.captured(level)) {
                saved = station;
                return true;
            }
            if (elapsed % 5 == 0 && station.lit(level)) {
                Vec3 spot = Vec3.atBottomCenterOf(station.button);
                level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 0.6, spot.z, 3, 0.08, 0.18, 0.08, 0.01);
            }
        }
        return false;
    }

    /** 亮灯输出从哪一角送回核心，就从哪一盏灯画出回击路径 */
    public Vec3 read(ServerLevel level) {
        if (saved != null && saved.stored(level)) {
            return Vec3.atCenterOf(saved.lamp);
        }
        return null;
    }

    /** 由两端台子的位置确定放电线，不依赖建筑是朝东还是朝北 */
    public int slope() {
        if (first < 0) {
            return 1;
        }
        BlockPos lamp = stations.get(first).lamp;
        boolean east = lamp.getX() > center.getX();
        boolean south = lamp.getZ() > center.getZ();
        if (east == south) {
            return 1;
        }
        return -1;
    }

    /** 四面各有三盏嵌地灯，前三拍依次点亮，空拍一并关闭 */
    public void mark(ServerLevel level, int count) {
        if (center == null) {
            return;
        }
        if (count > 0) {
            display.advance(level);
        } else {
            display.stop(level);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos middle = center.relative(side, MARK_RADIUS).below();
            for (int index = 0; index < MARKS; index = index + 1) {
                BlockPos lamp = middle.relative(side.getClockWise(), index - 1);
                if (SapphireSignal.loaded(level, lamp) && level.getBlockState(lamp).getBlock() instanceof SapphireLamp) {
                    ClockStation.setLever(level, lamp.below(), index < count);
                }
            }
        }
    }

    /** 空拍只保留真正存下的那一台。其余灯提前熄灭，四刻余亮不会留到下一小节 */
    public void hold(ServerLevel level) {
        if (read(level) == null) {
            saved = null;
        }
        for (ClockStation station : stations) {
            if (station != saved) {
                station.enable(level, false);
            }
        }
        mark(level, 0);
    }

    /** 回击结束或战斗重置时，把所有存储单元清零 */
    public void silence(ServerLevel level) {
        saved = null;
        if (center == null) {
            return;
        }
        for (ClockStation station : stations) {
            station.enable(level, false);
        }
        mark(level, 0);
    }

    /** 玩家从任一侧进入都能就近找到第一组按钮 */
    private int closest(BlockPos player) {
        int best = 0;
        for (int index = 1; index < stations.size(); index = index + 1) {
            if (player.distSqr(stations.get(index).button) < player.distSqr(stations.get(best).button)) {
                best = index;
            }
        }
        return best;
    }
}
