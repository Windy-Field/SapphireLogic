package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.travel.SafeLanding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** 升降机使用原版乘客系统。轿厢逐刻移动，乘客不需要逐帧接收传送命令 */
public final class LiftCar extends Entity {
    public static final String ID = "lift_car";
    private static final int MIN_DURATION = 36;
    private static final int RAMP = 12;
    private static final double MAX_SPEED = 0.55;
    private static final int BOARDING_GRACE = 10;
    private static final EntityDataAccessor<Integer> UPPER_FLOOR =
            SynchedEntityData.defineId(LiftCar.class, EntityDataSerializers.INT);
    private static EntityType<LiftCar> type;
    private BlockPos origin;
    private BlockPos destination;
    private Direction front = Direction.NORTH;
    private int elapsed;
    private int duration;
    private boolean arrived;

    /** 可存档的载具才能承载玩家，空车会自行离场 */
    private LiftCar(EntityType<LiftCar> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** 注册一辆由站台管理的单人轿厢，世界里没有可重复获得的载具物品 */
    public static void register() {
        var key = ResourceKey.create(Registries.ENTITY_TYPE, ValleyBlocks.id(ID));
        var builder = EntityType.Builder.of(LiftCar::new, MobCategory.MISC);
        builder.sized(1.8F, 0.25F);
        builder.clientTrackingRange(12);
        builder.updateInterval(1);
        builder.noSummon();
        builder.noLootTable();
        type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    /** 出发前原子地完成装车，失败时立即收走空车 */
    public static int launch(ServerLevel level, BlockPos start, BlockPos end, Direction facing, Player rider) {
        LiftCar car = new LiftCar(type, level);
        car.origin = start.immutable();
        car.destination = end.immutable();
        car.front = facing;
        car.recordAnchor();
        car.duration = travelTime(end.getY() - start.getY());
        Vec3 point = LiftRoute.berth(start, facing);
        car.snapTo(point.x, point.y, point.z, facing.toYRot(), 0);
        if (!level.addFreshEntity(car)) {
            return 0;
        }
        if (!rider.startRiding(car)) {
            car.discard();
            return 0;
        }
        level.playSound(null, start, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.7F, 0.9F);
        return car.duration;
    }

    /** 起步与到站各保留十二刻平滑加减速，长途限制最高速度 */
    public static int travelTime(int distance) {
        int cruise = (int) Math.ceil(Math.abs(distance) / MAX_SPEED);
        return Math.max(MIN_DURATION, cruise + RAMP);
    }

    /** 加速段和减速段对称，巡航速度由站间距离和总时长共同决定 */
    public static double positionAt(int time, int total) {
        double effective = total - RAMP;
        double passed = Math.clamp(time, 0, total);
        if (passed < RAMP) {
            return passed * passed / (2 * RAMP * effective);
        }
        if (passed > total - RAMP) {
            double left = total - passed;
            return 1 - left * left / (2 * RAMP * effective);
        }
        return (passed - RAMP * 0.5) / effective;
    }

    /** 每一段都复核前方净空，途中有人封井或拆站则停止并返回出发层 */
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (origin == null || destination == null || duration < MIN_DURATION) {
            discard();
            return;
        }
        if (getPassengers().isEmpty()) {
            if (tickCount > BOARDING_GRACE) {
                finish(server, false);
            }
            return;
        }
        elapsed = elapsed + 1;
        Vec3 from = LiftRoute.berth(origin, front);
        Vec3 to = LiftRoute.berth(destination, front);
        Vec3 next = from.lerp(to, positionAt(elapsed, duration));
        if (!LiftRoute.clear(server, position(), next)) {
            finish(server, false);
            return;
        }
        setPos(next.x, next.y, next.z);
        for (Entity passenger : getPassengers()) {
            positionRider(passenger);
            passenger.resetFallDistance();
        }
        if (elapsed >= duration) {
            boolean safe = LiftRoute.complete(server, destination, front);
            finish(server, safe && LiftRoute.exit(server, destination, front) != null);
        }
    }

    /** 完成移动后再下车，确保原版下车查询还能访问两个端点 */
    private void finish(ServerLevel level, boolean reached) {
        arrived = reached;
        stopWinch(level, origin);
        stopWinch(level, destination);
        ejectPassengers();
        if (reached) {
            level.playSound(null, destination, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.5F);
        }
        discard();
    }

    /** 提前下车或行程结束时两端同步停转，拆掉的机头无需恢复 */
    private void stopWinch(ServerLevel level, BlockPos station) {
        if (level.getBlockEntity(station) instanceof LiftStation winch) {
            winch.wind(level, 0, 0);
        }
    }

    /** 主动中断优先回出发层，双端均受损时只找附近安全地面，不清除玩家建筑 */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (level() instanceof ServerLevel server && origin != null && destination != null) {
            BlockPos endpoint = origin;
            if (arrived) {
                endpoint = destination;
            }
            BlockPos site = LiftRoute.exit(server, endpoint, front);
            if (site == null) {
                site = SafeLanding.find(server, endpoint.above());
            }
            passenger.resetFallDistance();
            if (site != null) {
                return Vec3.atBottomCenterOf(site);
            }
            passenger.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0, false, false));
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    /** 轿厢顶面正好高出底部四个像素 */
    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        return position().add(0, 0.25, 0);
    }

    /** 使用原版的载具位置插值，平滑客户端收到的移动包 */
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, 2);
    }

    /** 轿厢没有独立掉落物，玩家可以通过原版下车操作中断 */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    /** 绳索上端固定在较高一层的卷扬机，客户端只需要接收一次高度 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(UPPER_FLOOR, 0);
    }

    /** 搭乘与中途读档都以同一对端点恢复吊绳锚点 */
    private void recordAnchor() {
        if (origin != null && destination != null) {
            entityData.set(UPPER_FLOOR, Math.max(origin.getY(), destination.getY()));
        }
    }

    /** 返回上端卷筒所在高度，吊篮位置由原版插值处理 */
    public double drumHeight() {
        return entityData.get(UPPER_FLOOR) + 0.5;
    }

    /** 保存两站和已走过的时间，允许玩家带着载具保存退出 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("Origin", BlockPos.CODEC, origin);
        output.storeNullable("Destination", BlockPos.CODEC, destination);
        output.putInt("Elapsed", elapsed);
        output.putInt("Duration", duration);
        output.putString("Front", front.getName());
    }

    /** 从已通过的刻数继续，避免服务器关闭期间发生离线位移 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        origin = input.read("Origin", BlockPos.CODEC).orElse(null);
        destination = input.read("Destination", BlockPos.CODEC).orElse(null);
        recordAnchor();
        duration = input.getIntOr("Duration", 0);
        elapsed = Math.clamp(input.getIntOr("Elapsed", 0), 0, Math.max(0, duration));
        var saved = Direction.byName(input.getStringOr("Front", "north"));
        if (saved != null && saved.getAxis().isHorizontal()) {
            front = saved;
        }
    }
}
