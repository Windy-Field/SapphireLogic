package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.content.plant.DuskBell;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Flight;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import dev.sapphirelogic.resonance.tools.plant.WildCrop;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.gamerules.GameRules;

/** 暮铃雀穿梭于暮铃花间，短暂停留后为花苞授粉 */
public final class Bellfinch extends ValeAnimal {
    private static final Family FAMILY = new Family("bellfinch", 0.44F, 0.46F, 0.32F);
    private static final int VISIT_TICKS = 26;
    private static final int COOLDOWN = 240;
    private static final int SEARCH_RADIUS = 5;
    private final Flight flight = new Flight(this, 0.16);
    private BlockPos flower;
    private int searchAt;
    private int leavingAt;
    private int feeding;

    /** 保留原版的生命值、碰撞箱和伤害处理 */
    public Bellfinch(EntityType<Bellfinch> type, Level level) {
        super(type, level);
    }

    /** 鸟群只在群系刷怪表指定的明亮草地起飞 */
    public static void register() {
        FAMILY.register(Bellfinch::new, 6, 0.22);
    }

    /** 尝试接近花朵，飞不到或花朵已被挖走时另找目标 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (flower == null && tickCount >= searchAt) {
            flower = findBell(level);
            searchAt = tickCount + 60;
            leavingAt = tickCount + 120;
        }
        if (flower == null) {
            flight.wander(level, 2);
            return;
        }
        if (tickCount >= leavingAt || !SapphireSignal.loaded(level, flower)) {
            leave();
            return;
        }
        var state = level.getBlockState(flower);
        var bell = BuiltInRegistries.BLOCK.getValue(ValleyBlocks.id(DuskBell.ID));
        if (!state.is(bell) || !(state.getBlock() instanceof WildCrop crop)) {
            leave();
            return;
        }
        var destination = Vec3.atCenterOf(flower).add(0, 0.55, 0);
        flight.approach(destination, 0.19);
        if (position().distanceToSqr(destination) > 0.48) {
            setBright(false);
            feeding = 0;
            return;
        }
        setBright(true);
        feeding = feeding + 1;
        if (feeding == VISIT_TICKS) {
            if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
                crop.advance(level, flower, state);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(), getZ(), 4, 0.19, 0.08, 0.19, 0);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.34F, 1.75F);
            searchAt = tickCount + COOLDOWN;
            leave();
        }
    }

    /** 优先选择近处未开的花，成熟的花也能提供短暂停留的位置 */
    private BlockPos findBell(ServerLevel level) {
        var bell = BuiltInRegistries.BLOCK.getValue(ValleyBlocks.id(DuskBell.ID));
        BlockPos resting = null;
        for (var column : BlockPos.spiralAround(blockPosition(), SEARCH_RADIUS, Direction.EAST, Direction.SOUTH)) {
            if (!SapphireSignal.loaded(level, column)) {
                continue;
            }
            for (int rise = -4; rise <= 1; rise = rise + 1) {
                var point = column.above(rise);
                var plant = level.getBlockState(point);
                if (plant.is(bell) && level.isEmptyBlock(point.above())) {
                    if (plant.getValue(WildCrop.AGE) < WildCrop.RIPE) {
                        return point.immutable();
                    }
                    if (resting == null) {
                        resting = point.immutable();
                    }
                }
            }
        }
        return resting;
    }

    /** 一次访问结束后收起发光的胸羽 */
    private void leave() {
        setBright(false);
        feeding = 0;
        flower = null;
    }
}
