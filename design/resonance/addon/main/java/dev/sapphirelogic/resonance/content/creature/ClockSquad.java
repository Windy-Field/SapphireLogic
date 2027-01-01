package dev.sapphirelogic.resonance.content.creature;

import com.mojang.serialization.Codec;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 巨像每损失四分之一生命，就在下一轮的钟声里召来一队发条兵 */
final class ClockSquad {
    static final int SEGMENTS = 4;
    private static final int WAVES = SEGMENTS - 1;
    private static final int TEAM_FACTOR = 2;
    private static final int MIN_SIZE = 4;
    private static final int MAX_SIZE = 6;
    private static final int HOURS = 12;
    private static final int RADIUS = 16;
    private static final double SAFE_DISTANCE = 2.0;
    private static final String WAVE_KEY = "ClockWaves";
    private static final String KEY = "ClockSoldiers";
    private static final Codec<List<UUID>> MEMBERS = UUIDUtil.CODEC.listOf();
    private final List<UUID> recruits = new ArrayList<>();
    private final List<BlockPos> positions = new ArrayList<>();
    private int waves;
    private int factor = 1;

    /** 第一拍在十二道刻线上均匀选点，提前用火花标出发条兵的落脚处 */
    void warn(ServerLevel level, PendulumColossus boss, int participants) {
        positions.clear();
        // 以小节开始时的血量为准。即使一次跨过两条线，同一声钟也只召一队
        float threshold = boss.getMaxHealth() * (WAVES - waves) / SEGMENTS;
        if (waves >= WAVES || boss.getHealth() > threshold) {
            return;
        }
        // 在亮起预警的那一拍决定整波人数，中途加入不会让未预警的位置突然出兵
        factor = 1;
        if (participants >= 2) {
            factor = TEAM_FACTOR;
        }
        int capacity = Math.min(freeSlots(level) / factor, MAX_SIZE);
        if (capacity < MIN_SIZE) {
            return;
        }
        int count = boss.getRandom().nextIntBetweenInclusive(MIN_SIZE, capacity) * factor;
        int first = boss.getRandom().nextInt(HOURS);
        float spacing = (float) HOURS / count;
        for (int index = 0; index < count; index = index + 1) {
            int hour = first + Math.round(index * spacing);
            BlockPos pos = available(level, boss.blockPosition(), hour);
            if (pos != null) {
                positions.add(pos);
            }
        }
        // 有刻线被占用时仍按整组出兵，绝不挤进玩家或其他士兵所在的格子
        while (positions.size() % factor != 0) {
            positions.removeLast();
        }
        if (positions.size() < MIN_SIZE * factor) {
            positions.clear();
            return;
        }
        boss.playSound(SoundEvents.COPPER_BULB_TURN_ON, 1.4F, 0.65F);
        for (BlockPos pos : positions) {
            sparks(level, pos, 0.22);
        }
    }

    /** 第一声钟响后再出兵，若有人刚好走进落点，先让出那条刻线 */
    void deploy(ServerLevel level, PendulumColossus boss) {
        if (positions.isEmpty()) {
            return;
        }
        List<ClockworkSoldier> arrivals = new ArrayList<>();
        for (BlockPos pos : positions) {
            if (clear(level, pos)) {
                ClockworkSoldier soldier = ClockworkSoldier.summon(level, boss, pos);
                if (soldier != null) {
                    arrivals.add(soldier);
                }
            }
        }
        positions.clear();
        // 落点被占用或其他模组阻止生成时，没凑足一队就留到下个小节重试
        while (arrivals.size() % factor != 0) {
            arrivals.removeLast().discard();
        }
        if (arrivals.size() < MIN_SIZE * factor) {
            for (ClockworkSoldier soldier : arrivals) {
                soldier.discard();
            }
            return;
        }
        for (ClockworkSoldier soldier : arrivals) {
            recruits.add(soldier.getUUID());
            sparks(level, soldier.blockPosition(), 0.85);
        }
        waves = waves + 1;
    }

    /** 登记过的士兵才受这尊巨像指挥 */
    boolean contains(ClockworkSoldier soldier) {
        return recruits.contains(soldier.getUUID());
    }

    /** 只撤走本场召来的士兵，野外或刷怪蛋生成的个体不受影响 */
    void dismiss(ServerLevel level, PendulumColossus boss) {
        for (UUID id : recruits) {
            if (level.getEntity(id) instanceof ClockworkSoldier soldier && soldier.serves(boss)) {
                soldier.discard();
            }
        }
        clear();
    }

    /** 清空本机的名单，不移动世界中的任何实体 */
    void clear() {
        recruits.clear();
        positions.clear();
        waves = 0;
    }

    /** 波次单独保存，清完一队再读档也不会重刷同一波 */
    void save(ValueOutput output) {
        if (waves > 0) {
            output.putInt(WAVE_KEY, waves);
            output.store(KEY, MEMBERS, recruits);
        }
    }

    /** 早期存档只有第一队名单，已有名单时从第二波接着打 */
    void read(ValueInput input) {
        positions.clear();
        recruits.clear();
        recruits.addAll(input.read(KEY, MEMBERS).orElse(List.of()));
        int previous = 0;
        if (!recruits.isEmpty()) {
            previous = 1;
        }
        waves = Math.clamp(input.getIntOr(WAVE_KEY, previous), 0, WAVES);
    }

    /** 仅在准备出兵时核对记下的几名队员，不逐刻搜索周围的生物 */
    private int freeSlots(ServerLevel level) {
        for (UUID id : List.copyOf(recruits)) {
            if (!(level.getEntity(id) instanceof ClockworkSoldier soldier) || !soldier.isAlive()) {
                recruits.remove(id);
            }
        }
        // 队友退出时保留已经出场的士兵，等场上有空位再派出下一波
        return Math.max(0, MAX_SIZE * factor - recruits.size());
    }

    /** 遇到堵塞的刻线沿圆周继续找，最多走一圈 */
    private BlockPos available(ServerLevel level, BlockPos center, int first) {
        for (int step = 0; step < HOURS; step = step + 1) {
            BlockPos pos = marker(center, first + step);
            if (!positions.contains(pos) && clear(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    /** 十二条刻线相隔三十度，建筑旋转四分之一圈后落点仍在同一圈灯上 */
    private BlockPos marker(BlockPos center, int hour) {
        double angle = hour * Math.TAU / HOURS;
        int east = (int) Math.round(RADIUS * Math.sin(angle));
        int south = (int) Math.round(RADIUS * Math.cos(angle));
        return center.offset(east, 0, south);
    }

    /** 只用已加载的实心地面，不把士兵放进玩家脚下、水中或墙里 */
    private boolean clear(ServerLevel level, BlockPos pos) {
        if (!SapphireSignal.loaded(level, pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        BlockPos floor = pos.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
            return false;
        }
        AABB space = new AABB(pos).inflate(SAFE_DISTANCE);
        return level.getEntitiesOfClass(LivingEntity.class, space).isEmpty();
    }

    /** 预警火花贴着地面，发条兵出现时电火花升到胸前 */
    private void sparks(ServerLevel level, BlockPos pos, double height) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + height,
                pos.getZ() + 0.5, 20, 0.35, height * 0.5, 0.35, 0.045);
    }
}
