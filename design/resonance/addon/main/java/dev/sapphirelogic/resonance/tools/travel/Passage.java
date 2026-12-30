package dev.sapphirelogic.resonance.tools.travel;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

/** 每次往返单独等候目的地区块，只有全部就绪后才移动玩家 */
public final class Passage {
    public static final ResourceKey<Level> VALLEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.parse("sapphirelogic:resonance"));
    private static final Identifier INSTALL = Identifier.parse("sapphirelogic:resonance/echo_vale/altar");
    private static final BlockPos ALTAR = new BlockPos(-20, 66, 11);
    private static final Identifier PREPARE = Identifier.parse("sapphirelogic:resonance/echo_vale/prepare");
    private static final Identifier VILLAGE = Identifier.parse("sapphirelogic:echo_vale");
    private static AttachmentType<BlockPos> origin;
    private static final BlockPos ARRIVAL = new BlockPos(-14, 68, 10);
    private static final int TIMEOUT = 240;
    private final ServerLevel source;
    private final ServerLevel target;
    private final BlockPos gate;
    private Stop stop;
    private BlockPos destination;
    private CompletableFuture<?> chunks;
    private long expires;

    /** 只有返回主世界时才允许选择备用落点 */
    private enum Stop {
        VILLAGE, ENTRANCE, PERSONAL_SPAWN, WORLD_SPAWN
    }

    /** 等待期间保留蓄能状态，成功或受阻后再关闭本次行程 */
    private enum Result {
        WAITING, ARRIVED, RESPAWNED, BLOCKED
    }

    /** 启动时登记玩家数据，确保读档时已经认识返程坐标 */
    public static void registerOrigin() {
        Identifier key = Identifier.parse("sapphirelogic_resonance:origin");
        origin = AttachmentRegistry.create(key, Passage::saveOrigin);
    }

    /** 保留原来的坐标格式和死亡后继承规则 */
    private static void saveOrigin(AttachmentRegistry.Builder<BlockPos> builder) {
        builder.persistent(BlockPos.CODEC);
        builder.copyOnDeath();
    }

    /** 去程前往回声谷，回程优先加载玩家自己的入口 */
    public Passage(ServerPlayer player, ServerLevel destinationLevel, BlockPos platform) {
        source = player.level();
        gate = platform.immutable();
        target = destinationLevel;
        if (target.dimension() == VALLEY) {
            load(Stop.VILLAGE, ARRIVAL, new ChunkPos(0, 0), 3);
            return;
        }
        BlockPos home = player.getAttached(origin);
        if (home != null && target.getWorldBorder().isWithinBounds(home)) {
            load(Stop.ENTRANCE, home, ChunkPos.containing(home), 1);
        } else {
            loadSpawn(player);
        }
    }

    /** 祭坛和创造模式回程命令共用同一次落点判断，只有等候时还需要下一次更新 */
    public boolean finished(MinecraftServer server, ServerPlayer player) {
        if (!player.isAlive() || player.isPassenger() || player.level() != source) {
            AltarEffects.tell(player, "cancelled");
            return true;
        }
        Result result = advance(server, player);
        if (result == Result.WAITING) {
            return false;
        }
        if (result == Result.BLOCKED) {
            AltarEffects.tell(player, "obstructed");
        } else {
            AltarEffects.arrive(player, result == Result.RESPAWNED);
        }
        return true;
    }

    /** 每处落点单独等待，加载失败、超时或目标受阻时自动尝试下一处 */
    private Result advance(MinecraftServer server, ServerPlayer player) {
        if (!chunks.isDone() && source.getGameTime() < expires) {
            return Result.WAITING;
        }
        if (chunks.isDone() && !chunks.isCompletedExceptionally() && target.isLoaded(destination)) {
            TeleportTransition transition = landing(server, player);
            if (transition != null && player.teleport(transition) != null) {
                if (stop == Stop.VILLAGE) {
                    player.setAttached(origin, gate);
                }
                if (stop == Stop.PERSONAL_SPAWN || stop == Stop.WORLD_SPAWN) {
                    return Result.RESPAWNED;
                }
                return Result.ARRIVED;
            }
        }
        if (stop == Stop.ENTRANCE) {
            loadSpawn(player);
            return Result.WAITING;
        }
        if (stop == Stop.PERSONAL_SPAWN) {
            loadWorldSpawn();
            return Result.WAITING;
        }
        return Result.BLOCKED;
    }

    /** 谐振界的床不能把回程玩家再次送回谐振界 */
    private void loadSpawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config != null && config.respawnData().dimension() == Level.OVERWORLD) {
            BlockPos bed = config.respawnData().pos();
            if (target.getWorldBorder().isWithinBounds(bed)) {
                load(Stop.PERSONAL_SPAWN, bed, ChunkPos.containing(bed), 1);
                return;
            }
        }
        loadWorldSpawn();
    }

    /** 没有有效个人记录时，使用存档当前的主世界出生点 */
    private void loadWorldSpawn() {
        BlockPos spawn = target.getRespawnData().pos();
        load(Stop.WORLD_SPAWN, spawn, ChunkPos.containing(spawn), 1);
    }

    /** 原版区块票会自行到期，不加入常加载区块 */
    private void load(Stop next, BlockPos point, ChunkPos center, int radius) {
        stop = next;
        destination = point.immutable();
        expires = source.getGameTime() + TIMEOUT;
        chunks = target.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL, center, radius);
    }

    /** 等目标区块就绪后再验证入口和重生点，不会把尚未加载的门芯当成空气 */
    private TeleportTransition landing(MinecraftServer server, ServerPlayer player) {
        if (stop == Stop.PERSONAL_SPAWN) {
            return personalSpawn(player);
        }
        if (stop == Stop.ENTRANCE) {
            if (!AltarPattern.problem(target, destination).isEmpty()) {
                return null;
            }
            return onGround(SafeLanding.near(target, destination), player.getYRot());
        }
        if (stop == Stop.VILLAGE) {
            if (!prepare(server)) {
                return null;
            }
            return onGround(SafeLanding.find(target, destination), -143);
        }
        float yaw = target.getRespawnData().yaw();
        Vec3 spawn = SafeLanding.spawn(target, destination);
        if (spawn == null) {
            return onGround(SafeLanding.find(target, destination), yaw);
        }
        return new TeleportTransition(target, spawn, Vec3.ZERO, yaw, 0.0F, TeleportTransition.PLACE_PORTAL_TICKET);
    }

    /** 只有找到安全地面才创建传送记录，行程中不继承起点的下落速度 */
    private TeleportTransition onGround(BlockPos feet, float yaw) {
        if (feet == null) {
            return null;
        }
        return new TeleportTransition(target, Vec3.atBottomCenterOf(feet), Vec3.ZERO,
                yaw, 0.0F, TeleportTransition.PLACE_PORTAL_TICKET);
    }

    /** 让原版校验床和指定出生点，不消耗重生锚，也不修改玩家的重生记录 */
    private TeleportTransition personalSpawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config == null || config.respawnData().dimension() != Level.OVERWORLD
                || !config.respawnData().pos().equals(destination)) {
            return null;
        }
        TeleportTransition spawn = player.findRespawnPositionAndUseSpawnBlock(
                false, TeleportTransition.PLACE_PORTAL_TICKET);
        if (spawn.missingRespawnBlock() || spawn.newLevel() != target) {
            return null;
        }
        BlockPos point = BlockPos.containing(spawn.position());
        Vec3 exact = SafeLanding.spawn(target, point);
        if (exact != null) {
            return spawn.withPosition(exact);
        }
        BlockPos feet = SafeLanding.near(target, point);
        if (feet == null) {
            return null;
        }
        return spawn.withPosition(Vec3.atBottomCenterOf(feet));
    }

    /** 升级时已有玩家可能在谷内，未走主世界入口也应能找到回程祭坛 */
    public static boolean checkVillage(MinecraftServer server) {
        ServerLevel valley = server.getLevel(VALLEY);
        if (valley == null || !valley.isLoaded(ALTAR)) {
            return false;
        }
        var state = server.getCommandStorage().get(VILLAGE);
        if (state.getBooleanOr("sanctum_checked", false)) {
            return true;
        }
        if (!state.getBooleanOr("ready", false)) {
            return false;
        }
        return runFunction(server, valley, INSTALL);
    }

    /** 同一座村庄沿用首次建造记录，不会因第二位玩家到达而再次放置 */
    private boolean prepare(MinecraftServer server) {
        return runFunction(server, target, PREPARE)
                && server.getCommandStorage().get(VILLAGE).getBooleanOr("ready", false);
    }

    /** 建村与补建均在目标维度执行，由数据包决定是否允许改动目标位置 */
    private static boolean runFunction(MinecraftServer server, ServerLevel level, Identifier name) {
        var functions = server.getFunctions();
        var entry = functions.get(name);
        if (entry.isEmpty()) {
            return false;
        }
        var sender = functions.getGameLoopSender().withLevel(level).withPosition(Vec3.atCenterOf(ARRIVAL));
        ServerFunctionManager.execute(entry.get(), sender);
        return true;
    }
}
