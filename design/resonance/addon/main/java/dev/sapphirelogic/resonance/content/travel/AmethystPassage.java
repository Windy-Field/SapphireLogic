package dev.sapphirelogic.resonance.content.travel;

import dev.sapphirelogic.resonance.tools.travel.AltarLight;
import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.resonance.tools.travel.AltarSession;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.travel.PreviewLoading;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

/** 玩家站在共鸣门芯上才会检查祭坛，独立振荡器保留原有交互 */
public final class AmethystPassage implements ModInitializer,
        ServerTickEvents.EndTick, ServerLifecycleEvents.ServerStopping {
    private static final String RETURN_REQUEST = "sl_vale_return";
    private static final int VILLAGE_RETRY = 20;
    private final PreviewLoading previews = new PreviewLoading();
    private boolean checkedVillage;
    private final Map<GlobalPos, AltarSession> active = new HashMap<>();
    private final Map<ServerPlayer, GlobalPos> standing = new IdentityHashMap<>();
    private final Map<ServerPlayer, Passage> returning = new IdentityHashMap<>();

    /** 仅在组合版注册传送和个人回程数据 */
    @Override
    public void onInitialize() {
        Passage.registerOrigin();
        AltarLight.register();
        ServerTickEvents.END_SERVER_TICK.register(this);
        ServerLifecycleEvents.SERVER_STOPPING.register(this);
    }

    /** 普通玩家只检查脚下一个方块，不扫描世界中的振荡器或紫水晶 */
    @Override
    public void onEndTick(MinecraftServer server) {
        // 只在桥西区块已加载时检查旧村，不主动申请区块票
        standing.keySet().removeIf(AmethystPassage::departed);
        returning.keySet().removeIf(AmethystPassage::departed);
        if (!checkedVillage && server.getTickCount() % VILLAGE_RETRY == 0) {
            checkedVillage = Passage.checkVillage(server);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (previews.check(player)) {
                returning.remove(player);
                standing.remove(player);
            } else if (!returnByCommand(server, player)) {
                checkStep(player);
            }
        }
        Iterator<AltarSession> sessions = active.values().iterator();
        while (sessions.hasNext()) {
            if (!sessions.next().tick(server)) {
                sessions.remove();
            }
        }
    }

    /** 存档前先停止由祭坛临时开启的时钟 */
    @Override
    public void onServerStopping(MinecraftServer server) {
        for (AltarSession altar : active.values()) {
            altar.close();
        }
        active.clear();
        previews.clear();
        standing.clear();
        returning.clear();
        checkedVillage = false;
    }

    /** 旧版 leave 函数只负责发出一次请求，生存玩家仍然必须使用门芯 */
    private boolean returnByCommand(MinecraftServer server, ServerPlayer player) {
        boolean requested = player.removeTag(RETURN_REQUEST);
        if (!requested && returning.isEmpty()) {
            return false;
        }
        if (!player.isCreative() || player.level().dimension() != Passage.VALLEY) {
            returning.remove(player);
            return false;
        }
        Passage trip = returning.get(player);
        if (trip == null) {
            if (!requested) {
                return false;
            }
            // 同一名玩家不能在一次命令和一次祭坛蓄能中分别传送
            GlobalPos previous = standing.remove(player);
            if (previous != null && active.containsKey(previous)) {
                active.get(previous).leave(player);
            }
            trip = new Passage(player, server.overworld(), player.blockPosition());
            returning.put(player, trip);
        }
        if (trip.finished(server, player)) {
            returning.remove(player);
        }
        return true;
    }

    /** 同一次站立只启动一次，玩家主动关机后必须走出再走入 */
    private void checkStep(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos center = player.blockPosition().below();
        if (!allowed(level) || !AltarPattern.isCore(level, center)
                || !AltarPattern.standing(player, center)) {
            standing.remove(player);
            return;
        }
        GlobalPos key = GlobalPos.of(level.dimension(), center);
        if (key.equals(standing.get(player))) {
            return;
        }
        BlockPos clock = AltarPattern.clock(level, center);
        if (clock == null || !AltarPattern.problem(level, center).isEmpty()) {
            return;
        }
        AltarSession session = active.get(key);
        if (session == null) {
            session = new AltarSession(level, center, clock);
            active.put(key, session);
        }
        standing.put(player, key);
        session.enter(player);
    }

    /** 断线和重生都会更换玩家实体，不能让上一条连接的行程留在服务器里 */
    private static boolean departed(ServerPlayer player) {
        return player.isRemoved() || player.hasDisconnected();
    }

    /** 两个维度各自使用同一种祭坛 */
    private boolean allowed(Level level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == Passage.VALLEY;
    }
}
