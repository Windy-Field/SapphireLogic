package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 大钟背面有十二条独立线路。只拨动当前时标的拉杆，传输和余亮由蓝晶电路处理 */
final class ClockDisplay {
    private static final int HOURS = 12;
    private static final double HAND_PLANE = 1.9;
    private static final int RADIUS = 10;
    private static final int DISTANCE = 21;
    private static final int HEIGHT = 20;
    private static final String HAND = "sapphirelogic.clock_hand";
    private static final String PIN = "sapphirelogic.clock_pin";
    private final BlockPos[] lamps = new BlockPos[HOURS];
    private Direction back;
    private Vec3 center;
    private int hour;
    private boolean running;
    private boolean paused;

    /** 用结构记录找大钟的正面，单独召唤的巨像不会去拨动玩家的开关 */
    void bind(ServerLevel level, BlockPos origin) {
        stop(level);
        center = null;
        var piece = ChallengeSite.clock(level, origin);
        if (piece == null) {
            return;
        }
        back = piece.getRotation().rotate(Direction.NORTH);
        BlockPos axle = origin.relative(back, DISTANCE).above(HEIGHT);
        center = Vec3.atCenterOf(axle).relative(back.getOpposite(), HAND_PLANE);
        for (int index = 0; index < HOURS; index = index + 1) {
            double angle = Math.TAU * index / HOURS;
            int across = (int) Math.round(RADIUS * Math.sin(angle));
            int rise = (int) Math.round(RADIUS * Math.cos(angle));
            lamps[index] = axle.relative(back.getClockWise(), across).above(rise);
            set(level, index, false);
        }
        hour = 0;
    }

    /** 唤醒时从十二点起步，回击成功后短暂停留在刚才的时标 */
    void show(ServerLevel level, boolean stopped) {
        if (center == null) {
            return;
        }
        running = true;
        paused = stopped;
        set(level, hour, true);
    }

    /** 只有新招起手才走一格，空拍不推进指针 */
    void advance(ServerLevel level) {
        hour = (hour + 1) % HOURS;
        show(level, false);
    }

    /** 提早撤下供电，利用原有的四刻余亮，换拍时不会有两盏灯同时亮着 */
    void tick(ServerLevel level, int time, int duration) {
        if (!running) {
            return;
        }
        if (time == duration - SapphireLamp.OFF_DELAY) {
            set(level, hour, false);
        }
        if (time == 2) {
            turnHand(level);
        }
        if (time == duration) {
            running = false;
        }
    }

    /** 战斗结束时撤掉尚未到期的输出，避免下一次唤醒时从半途开始 */
    void stop(ServerLevel level) {
        if (center != null) {
            set(level, hour, false);
        }
        running = false;
    }

    /** 从钟面往后数两根接线柱，蓝晶输出在前、输入在后，最后才是拉杆 */
    private void set(ServerLevel level, int index, boolean on) {
        BlockPos lamp = lamps[index];
        BlockPos output = lamp.relative(back);
        BlockPos input = lamp.relative(back, 2);
        BlockPos lever = lamp.relative(back, 3);
        if (!SapphireSignal.loaded(level, lamp) || !SapphireSignal.loaded(level, lever)) {
            return;
        }
        if (!(level.getBlockState(lamp).getBlock() instanceof SapphireLamp)) {
            return;
        }
        if (matches(level, output, PostMode.BLUE_OUT) && matches(level, input, PostMode.BLUE_IN)) {
            ClockStation.setLever(level, lever, on);
        }
    }

    /** 不匹配的线路保留原状，不在巨像的更新里重新生成建筑 */
    private boolean matches(ServerLevel level, BlockPos pos, PostMode mode) {
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof SignalPost && state.getValue(PostMode.MODE) == mode;
    }

    /** 灯路接通后再转动铜指针，计算沿用生成时的零件长度，不在服务器每刻创建实体 */
    private void turnHand(ServerLevel level) {
        BlockPos lamp = lamps[hour];
        if (!SapphireSignal.loaded(level, lamp)) {
            return;
        }
        var state = level.getBlockState(lamp);
        if (!(state.getBlock() instanceof SapphireLamp) || !state.getValue(BlockStateProperties.LIT)) {
            return;
        }
        AABB bearing = AABB.ofSize(center, RADIUS * 2, RADIUS * 2, RADIUS * 2);
        for (Display.BlockDisplay part : level.getEntitiesOfClass(Display.BlockDisplay.class, bearing)) {
            if (!part.entityTags().contains(HAND)) {
                continue;
            }
            rotate(part);
            if (part.entityTags().contains(PIN)) {
                if (paused) {
                    part.setBlockState(Blocks.GOLD_BLOCK.defaultBlockState());
                } else {
                    part.setBlockState(Blocks.DIAMOND_BLOCK.defaultBlockState());
                }
            }
        }
    }

    /** 展示实体的俯仰角只能转到正负九十度。零件沿自身中心对称，另一侧用等价的半圈角度 */
    private void rotate(Display.BlockDisplay part) {
        Direction right = back.getClockWise();
        Vec3 offset = part.position().subtract(center);
        double along = offset.x * right.getStepX() + offset.z * right.getStepZ();
        double depth = offset.x * back.getStepX() + offset.z * back.getStepZ();
        double distance = Math.hypot(along, offset.y);
        double angle = hour * Math.TAU / HOURS;
        Vec3 pivot = center.relative(back, depth);
        Vec3 position = pivot.relative(right, distance * Math.sin(angle)).add(0, distance * Math.cos(angle), 0);
        float tilt = (float) Math.toDegrees(angle);
        while (tilt > 90) {
            tilt = tilt - 180;
        }
        part.setPos(position.x, position.y, position.z);
        part.setYRot(right.toYRot());
        part.setXRot(tilt);
    }
}
