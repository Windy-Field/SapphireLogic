package dev.sapphirelogic.resonance.check;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 沿用原版游戏测试的内存连接，让每个测试玩家有独立的背包、菜单、血条和进度 */
final class TrialPlayer implements AutoCloseable, ClientboundBossEventPacket.Handler {
    ServerPlayer actor;
    private final EmbeddedChannel channel;
    private final Map<UUID, Float> bars = new HashMap<>();
    private boolean closed;

    /** 从服务器正常登录入口加入测试世界，不连接外部服务器 */
    TrialPlayer(ServerLevel level, String name, GameType mode, BlockPos feet) {
        this(level, name, UUID.randomUUID(), mode, feet);
    }

    /** 重连测试复用同一账号，但服务器应当分配新的实体和窗口 */
    TrialPlayer(ServerLevel level, String name, UUID account, GameType mode, BlockPos feet) {
        var server = level.getServer();
        var profile = new GameProfile(account, name);
        var cookie = CommonListenerCookie.createInitial(profile, false);
        actor = new ServerPlayer(server, level, profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        restore();
        actor.setPos(Vec3.atBottomCenterOf(feet));
        server.getPlayerList().placeNewPlayer(connection, actor, cookie);
        // 原版客户端在地形加载完毕后会回执，否则刚进服的玩家会暂时免疫伤害
        actor.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        actor.setGameMode(mode);
        actor.setNoGravity(true);
        receive();
        stand(feet);
    }

    /** 26.4 在放入在线名单前读取角色存档。重连要保留物品、入口标签和个人选层 */
    private void restore() {
        var server = actor.level().getServer();
        var saved = server.getPlayerList().loadPlayerData(actor.nameAndId());
        if (saved.isEmpty()) {
            return;
        }
        var problems = new ProblemReporter.Collector();
        actor.load(TagValueInput.create(problems, server.registryAccess(), saved.get()));
        if (problems.hasErrors()) {
            throw new IllegalStateException(problems.getReport());
        }
    }

    /** 走原版死亡和重生流程，同一账号和实体编号会指向新的玩家对象 */
    void respawn() {
        ServerLevel level = actor.level();
        BlockPos feet = actor.blockPosition();
        ServerPlayer previous = actor;
        var mode = actor.gameMode.getGameModeForPlayer();
        previous.kill(level);
        var request = new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN);
        previous.connection.handleClientCommand(request);
        actor = level.getServer().getPlayerList().getPlayer(previous.getUUID());
        if (actor == null || actor == previous || actor.getId() != previous.getId()) {
            throw new IllegalStateException("没有复现原版重生时复用实体编号的情况");
        }
        // 同一刻回到原位置，单独检查换人是否会打断旧攻击，排除距离变化的影响
        Vec3 point = Vec3.atBottomCenterOf(feet);
        actor.teleportTo(level, point.x, point.y, point.z, Set.of(), 0, 0, true);
        actor.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        actor.setGameMode(mode);
        actor.setNoGravity(true);
        receive();
        stand(feet);
    }

    /** 固定脚下位置，避免没有操作键的测试连接从平台上滑走 */
    void stand(BlockPos feet) {
        stand(feet, 0);
    }

    /** 两位玩家可以分别站在门芯左右两侧，避免让两个碰撞箱重叠 */
    void stand(BlockPos feet, double east) {
        Vec3 point = Vec3.atBottomCenterOf(feet).add(east, 0, 0);
        actor.snapTo(point.x, point.y, point.z);
        actor.setDeltaMovement(Vec3.ZERO);
        actor.setOnGround(true);
        actor.resetFallDistance();
    }

    /** 每刻读走自己的消息，记录血条并像客户端一样确认传送，结束跨维度保护 */
    void receive() {
        if (closed) {
            return;
        }
        channel.runPendingTasks();
        Object packet = channel.readOutbound();
        while (packet != null) {
            if (packet instanceof ClientboundBossEventPacket bar) {
                bar.dispatch(this);
            } else if (packet instanceof ClientboundPlayerPositionPacket && actor.isChangingDimension()) {
                // 内存连接没有移动输入，收到跨维度位置后只结束服务器的换维度保护
                actor.hasChangedDimension();
            }
            ReferenceCountUtil.release(packet);
            packet = channel.readOutbound();
        }
    }

    /** 以服务器发来的编号判断是否能看到指定守卫 */
    boolean sees(UUID guardian) {
        return bars.containsKey(guardian);
    }

    /** 两个独立客户端应看到相同的血量 */
    float health(UUID guardian) {
        return bars.getOrDefault(guardian, -1.0F);
    }

    /** 从当前角色自己的进度文件中取结果 */
    boolean achieved(String name) {
        var server = actor.level().getServer();
        var entry = server.getAdvancements().get(Identifier.parse("sapphirelogic:" + name));
        if (entry == null) {
            throw new IllegalStateException("找不到测试进度 " + name);
        }
        return actor.getAdvancements().getOrStartProgress(entry).isDone();
    }

    /** 新加入场地的玩家先收到完整血条 */
    @Override
    public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color,
                    BossEvent.BossBarOverlay overlay, boolean darken, boolean music, boolean fog) {
        bars.put(id, progress);
    }

    /** 只更新已经收到过的血条 */
    @Override
    public void updateProgress(UUID id, float progress) {
        bars.replace(id, progress);
    }

    /** 转场后不能在旧客户端保留血条 */
    @Override
    public void remove(UUID id) {
        bars.remove(id);
    }

    /** 离场时走原版移除流程，最后释放这条连接里的剩余消息 */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        actor.closeContainer();
        actor.level().getServer().getPlayerList().remove(actor);
        channel.finishAndReleaseAll();
        closed = true;
    }
}
