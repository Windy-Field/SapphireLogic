package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Flight;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 逐光鳐绕着出生时的泊位滑翔，看到亮起的蓝晶指示灯会游过去 */
public final class BeaconRay extends ValeAnimal {
    private static final Family FAMILY = new Family("beacon_ray", 1.15F, 0.56F, 0.35F);
    private static final double CRUISE_RADIUS = 2.05;
    private static final int SEARCH_RANGE = 8;
    private static final int SEARCH_INTERVAL = 60;
    private static final int MAX_LAMPS = 16;
    private static final int AFTERGLOW = 20;
    private final Flight flight = new Flight(this, 0.17);
    private final List<BlockPos> lamps = new ArrayList<>();
    private BlockPos berth;
    private BlockPos beacon;
    private int searchAt;
    private int fadeAt;

    /** 碰撞箱只包住躯干，柔软的鳍可以从绳缆旁滑过 */
    public BeaconRay(EntityType<BeaconRay> type, Level level) {
        super(type, level);
    }

    /** 野外只由浮空栈台安置，不向林地或村庄添加随机出生点 */
    public static void register() {
        FAMILY.register(BeaconRay::new, 14, 0.18);
    }

    /** 灯灭后保留一秒余光，短脉冲也能看清，换边亮灯则直接转向 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (berth == null) {
            berth = blockPosition().immutable();
        }
        if (tickCount >= searchAt) {
            findLamps(level);
            searchAt = tickCount + SEARCH_INTERVAL;
        }
        BlockPos lit = litLamp(level);
        if (lit != null) {
            if (!lit.equals(beacon)) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 1.45F);
            }
            beacon = lit;
            fadeAt = tickCount + AFTERGLOW;
        } else if (tickCount >= fadeAt) {
            beacon = null;
        }
        setBright(beacon != null);
        glide(level);
    }

    /** 以泊位为中心缓慢绕行，亮灯时缩小转弯半径，在灯上方划出一圈光点 */
    private void glide(ServerLevel level) {
        Vec3 center = Vec3.atCenterOf(berth);
        // 泊位在四条缆索的正中，转弯时给身体和翼根留出余量
        double radius = CRUISE_RADIUS;
        double angle = tickCount * 0.048;
        double height = 0.42 * Math.sin(tickCount * 0.083);
        if (beacon != null && SapphireSignal.loaded(level, beacon)) {
            center = Vec3.atCenterOf(beacon).add(0, 1.7, 0);
            radius = 0.92;
            angle = tickCount * 0.095;
            height = 0.18 * Math.sin(tickCount * 0.14);
            if (tickCount % 5 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 1, 0.18, 0.02, 0.18, 0);
            }
        }
        Vec3 point = center.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
        if (horizontalCollision) {
            point = point.add(0, 1.15, 0);
        }
        if (SapphireSignal.loaded(level, BlockPos.containing(point))) {
            flight.approach(point, 0.19);
        } else {
            flight.steer(Vec3.ZERO);
        }
    }

    /** 每三秒重找一次附近的灯，平时只读这几处，不沿线路加载新区块 */
    private void findLamps(ServerLevel level) {
        lamps.clear();
        for (var column : BlockPos.spiralAround(berth, SEARCH_RANGE, Direction.EAST, Direction.SOUTH)) {
            if (!SapphireSignal.loaded(level, column)) {
                continue;
            }
            for (int depth = 0; depth <= 4; depth = depth + 1) {
                var point = column.below(depth);
                if (level.getBlockState(point).getBlock() instanceof SapphireLamp) {
                    lamps.add(point.immutable());
                    if (lamps.size() >= MAX_LAMPS) {
                        return;
                    }
                }
            }
        }
    }

    /** 优先选离原泊位近的蓝晶灯，熄灭或被挖走的灯不能留住逐光鳐 */
    private BlockPos litLamp(ServerLevel level) {
        for (BlockPos point : lamps) {
            if (!SapphireSignal.loaded(level, point)) {
                continue;
            }
            var state = level.getBlockState(point);
            if (state.getBlock() instanceof SapphireLamp && state.getValue(BlockStateProperties.LIT)) {
                if (level.isEmptyBlock(point.above()) && level.isEmptyBlock(point.above(2))) {
                    return point;
                }
            }
        }
        return null;
    }

    /** 保存最初的泊位，防止反复读档让逐光鳐逐渐远离栈台 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("Berth", BlockPos.CODEC, berth);
    }

    /** 重新检查世界中的灯，旧的发光状态不跨存档延续 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        berth = input.read("Berth", BlockPos.CODEC).orElse(null);
        searchAt = 0;
        fadeAt = 0;
        beacon = null;
    }
}
