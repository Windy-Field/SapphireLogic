package dev.sapphirelogic.resonance.tools.arena;

import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.tools.progress.CircuitProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** 一只守卫只持有自己的归属。手动生成的个体可以试打，不能取得自然场地的机关与战利品 */
public final class ArenaBinding {
    private static final int RETRY = 10;
    private static final String ROLE = "ArenaRole";
    private static final String HOME = "ArenaHome";
    private final ArenaGuardian guardian;
    private final ArenaKind kind;
    private ArenaSession session;
    private ArenaSite site;
    private BlockPos home;
    private AABB lastBox;
    private Vec3 lastSafe;
    private boolean training;
    private boolean legacy;
    private boolean suspended;
    private boolean restoring;
    private int retry;

    /** 构建阶段只记下场地种类，等实体载入服务端后再校验归属 */
    public ArenaBinding(ArenaGuardian guardian, ArenaKind kind) {
        this.guardian = guardian;
        this.kind = kind;
    }

    /** 刷怪蛋与发射器在消耗物品前检查实际碰撞箱 */
    public static boolean blocked(ServerLevel level, Entity entity) {
        if (!(entity instanceof ArenaGuardian guardian)) {
            return false;
        }
        if (guardian.binding().kind.naturalOnly) {
            return true;
        }
        if (guardian.binding().restoring) {
            return false;
        }
        return ArenaSite.overlapping(level, guardian.getBoundingBox()) != null;
    }

    /** 新加入世界的普通个体一律作为试打。区块读档和自然生成走原版的区块实体加载入口 */
    public static boolean admit(ServerLevel level, Entity entity) {
        if (!(entity instanceof ArenaGuardian guardian)) {
            return true;
        }
        if (blocked(level, guardian)) {
            return false;
        }
        ArenaBinding link = guardian.binding();
        if (!link.restoring) {
            link.practice();
        }
        return true;
    }

    /** 提示只需要场地种类，不向客户端传送场地登记表或玩家信息 */
    public ArenaKind kind() {
        return kind;
    }

    /** 仅在首次载入和位置变化时检查边界，平时直接核对本场记录 */
    public boolean update(ServerLevel level) {
        if (suspended) {
            return false;
        }
        if (session != null) {
            if (!session.current() || !session.owner.equals(guardian.getUUID())) {
                suspend();
                return false;
            }
            if (!contains(guardian.position(), guardian.getBoundingBox())) {
                returnHome();
            }
            return true;
        }
        if (training && kind.naturalOnly) {
            suspend();
            return false;
        }
        if (training) {
            return checkPractice(level);
        }
        if (retry > 0) {
            retry = retry - 1;
            return false;
        }
        return resolve(level);
    }

    /** 正式守卫才能写场地机关、产生援兵和领取本轮奖励 */
    public boolean official() {
        return session != null && session.current() && session.owner.equals(guardian.getUUID());
    }

    /** 读档时士兵可能先于巨像更新，核对身份期间保留原队伍 */
    public boolean pending() {
        return !suspended && !training && session == null;
    }

    /** 正式守卫不能离开自己的结构，场外试打也不能通过传送占用任何挑战场地 */
    public boolean allowsMove(ServerLevel level, Vec3 destination) {
        if (suspended || pending()) {
            return false;
        }
        Vec3 delta = destination.subtract(guardian.position());
        AABB target = guardian.getBoundingBox().move(delta);
        if (official()) {
            return contains(destination, target);
        }
        return training && ArenaSite.overlapping(level, target) == null;
    }

    /** 只跟踪同一座场内的玩家，场外试打不得追击已经进入其他挑战的玩家 */
    public boolean permits(ServerPlayer player) {
        if (official()) {
            return site.bounds.contains(player.position());
        }
        return training && ArenaSite.at(player.level(), player.blockPosition()) == null;
    }

    /** 骑士移动后仍要按原锻场判断控制柜，钟庭的中心也不能随传送改变 */
    public BlockPos center() {
        if (site != null) {
            return site.center;
        }
        return guardian.blockPosition();
    }

    /** 以模板实际旋转方向还原左右报台，试打场地默认朝北 */
    public Rotation rotation() {
        if (site == null) {
            return Rotation.NONE;
        }
        return site.piece.getRotation();
    }

    /** 和平接回后保留实体及其归属，不能按普通击杀重复结算 */
    public boolean rescue() {
        return kind == ArenaKind.STATION && official() && settle(true);
    }

    /** 供控制柜核验本场守卫，旧场次不能使用新一轮按钮 */
    public ArenaSession session() {
        return session;
    }

    /** 只在确认这只守卫仍属于本场时提交结算 */
    public boolean finish(boolean victory) {
        if (!official()) {
            return false;
        }
        if (!victory) {
            return session.finish(false);
        }
        return settle(false);
    }

    /** 先记下同一场的参战者，再封存唯一结局。救援和击破都只给当前名单发一次进度 */
    private boolean settle(boolean rescued) {
        ServerLevel level = (ServerLevel) guardian.level();
        List<ServerPlayer> participants = guardian.audience().members(level);
        boolean accepted;
        if (rescued) {
            accepted = session.rescue();
        } else {
            accepted = session.finish(true);
        }
        if (!accepted) {
            return false;
        }
        for (ServerPlayer player : participants) {
            CircuitProgress.award(player, kind.guardian.getPath());
        }
        return true;
    }

    /** 记录开战和休眠，不给场外练习写世界记录 */
    public void active(boolean fighting) {
        if (official()) {
            session.active(fighting);
        }
    }

    /** 只持久化查找线索。正式资格始终要与服务器记录的 UUID 比对 */
    public void save(ValueOutput output) {
        String role = "resident";
        if (training) {
            role = "practice";
        } else if (suspended) {
            role = "held";
        } else if (legacy && session == null) {
            role = "legacy";
        }
        output.putString(ROLE, role);
        output.storeNullable(HOME, BlockPos.CODEC, home);
    }

    /** 旧档的骑士可能已经离开起点，优先使用当年存下的锻场原点 */
    public void read(ValueInput input) {
        String role = input.getStringOr(ROLE, "");
        home = input.read(HOME, BlockPos.CODEC).orElse(null);
        training = role.equals("practice");
        legacy = role.equals("legacy");
        if (role.isEmpty()) {
            if (kind == ArenaKind.FORGE) {
                home = input.read("ForgeCenter", BlockPos.CODEC).orElse(null);
                legacy = home != null;
            } else if (kind == ArenaKind.CLOCK) {
                legacy = input.getInt("ClockLocks").isPresent();
            }
        }
        if (role.equals("held")) {
            suspend();
        }
    }

    /** 管理员只能从对应建筑的同类个体中人工指定，不能把试打个体变成奖励来源 */
    boolean candidate(ArenaSite location) {
        return !kind.naturalOnly && !training && kind == location.kind && location.bounds.contains(guardian.position());
    }

    /** 只有管理员重开场次时可以临时允许明确指定的新守卫入场 */
    boolean replace(ServerLevel level, ArenaSite location) {
        restoring = true;
        try {
            if (!level.addFreshEntity(guardian)) {
                return false;
            }
            var record = ArenaRegistry.get(level).replace(location, guardian.getUUID());
            attach(location, record);
            return true;
        } finally {
            restoring = false;
        }
    }

    /** 改用管理员确认的旧守卫，继续原来的血量和攻击进度 */
    void confirm(ServerLevel level, ArenaSite location) {
        var record = ArenaRegistry.get(level).claim(location, guardian.getUUID());
        if (record.matches(location, guardian.getUUID()) && record.current()) {
            attach(location, record);
        }
    }

    /** 先查登记表，再查区块凭据。不能仅凭一个名字或实体标签取得控制权 */
    private boolean resolve(ServerLevel level) {
        BlockPos position = guardian.blockPosition();
        ArenaSite location = ArenaSite.at(level, position);
        if (location == null) {
            if (kind.naturalOnly || home != null && !legacy || ArenaSite.overlapping(level, guardian.getBoundingBox()) != null) {
                suspend();
                return false;
            }
            practice();
            return true;
        }
        if (location.kind != kind || !BuiltInRegistries.ENTITY_TYPE.getKey(guardian.getType()).equals(kind.guardian)) {
            suspend();
            return false;
        }
        ArenaRegistry registry = ArenaRegistry.get(level);
        ArenaSession current = registry.find(location.center);
        if (current != null) {
            if (current.matches(location, guardian.getUUID()) && current.current()) {
                attach(location, current);
                return true;
            }
            suspend();
            return false;
        }
        if (!level.isPositionEntityTicking(location.center)) {
            retry = RETRY;
            return false;
        }
        UUID original = ArenaRegistry.stamp(level, location.center);
        if (original != null && original.equals(guardian.getUUID()) && position.equals(location.center)) {
            attach(location, registry.claim(location, original));
            return true;
        }
        if (original == null && !kind.naturalOnly && legacy && legacyOrigin(location)) {
            if (!location.residentsReady(level)) {
                retry = RETRY;
                return false;
            }
            if (unique(level, location)) {
                confirm(level, location);
                return official();
            }
        }
        suspend();
        return false;
    }

    /** 旧档中两只都声称来自同一个起点时都要保留，不能因为加载先后随便删掉一只 */
    private boolean unique(ServerLevel level, ArenaSite location) {
        List<ArenaGuardian> residents = level.getEntitiesOfClass(ArenaGuardian.class, location.bounds);
        for (ArenaGuardian other : residents) {
            ArenaBinding binding = other.binding();
            if (other != guardian && other.isAlive() && binding.kind == kind && !binding.training
                    && binding.legacyOrigin(location)) {
                return false;
            }
        }
        return true;
    }

    /** 固定的巨像必须位于钟盘中心，活动的骑士必须保有同一座锻场的原点 */
    private boolean legacyOrigin(ArenaSite location) {
        if (kind == ArenaKind.FORGE) {
            return location.center.equals(home);
        }
        return location.center.equals(guardian.blockPosition());
    }

    /** 同步已经确认的归属并解除旧档隔离 */
    private void attach(ArenaSite location, ArenaSession record) {
        site = location;
        home = location.center;
        session = record;
        guardian.setArenaBounds(location.piece.getBoundingBox());
        legacy = false;
        training = false;
        if (suspended) {
            suspended = false;
            guardian.resumeGuardian();
        }
    }

    /** 场外练习不继承复制来的机关原点和战利品资格 */
    private void practice() {
        home = null;
        session = null;
        site = null;
        legacy = false;
        training = true;
        guardian.beginPractice();
        lastSafe = guardian.position();
        lastBox = guardian.getBoundingBox();
    }

    /** 试打个体被拖进场地时退回上一次合法位置，丢失安全位置时保留数据并暂停 */
    private boolean checkPractice(ServerLevel level) {
        AABB box = guardian.getBoundingBox();
        if (box.equals(lastBox)) {
            return true;
        }
        if (ArenaSite.overlapping(level, box) == null) {
            lastBox = box;
            lastSafe = guardian.position();
            return true;
        }
        if (lastSafe == null || ArenaSite.overlapping(level, box.move(lastSafe.subtract(guardian.position()))) != null) {
            suspend();
            return false;
        }
        guardian.snapTo(lastSafe.x, lastSafe.y, lastSafe.z);
        guardian.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    /** 骑士可在场内冲锋，巨像的机械轴则必须始终位于中心 */
    private boolean contains(Vec3 feet, AABB body) {
        if (kind == ArenaKind.CLOCK) {
            return feet.distanceToSqr(Vec3.atBottomCenterOf(site.center)) < 0.01;
        }
        return site.bounds.contains(body.minX, body.minY, body.minZ)
                && site.bounds.contains(body.maxX, body.maxY, body.maxZ);
    }

    /** 管理员移动了守卫时只归位原实体，不创建新实体 */
    private void returnHome() {
        Vec3 point = Vec3.atBottomCenterOf(site.center);
        guardian.snapTo(point.x, point.y, point.z);
        guardian.setDeltaMovement(Vec3.ZERO);
    }

    /** 隔离保留实体和编号，不走正常死亡、掉落或机关复位流程 */
    private void suspend() {
        suspended = true;
        guardian.suspendGuardian();
    }
}
