package dev.sapphirelogic.resonance.tools.arena;

import com.mojang.serialization.Codec;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.worldgen.ForgePanels;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 每个维度独立存档。生成线程只把原生编号放进自己的区块，正式登记由服务器主线程完成 */
public final class ArenaRegistry extends SavedData {
    private static final Identifier ID = Identifier.parse("sapphirelogic_resonance:arenas");
    private static final Identifier STAMP = Identifier.parse("sapphirelogic_resonance:original_guardian");
    private static final Codec<ArenaRegistry> CODEC = ArenaSession.CODEC.listOf().xmap(
            ArenaRegistry::new, ArenaRegistry::entries);
    private static final SavedDataType<ArenaRegistry> TYPE = new SavedDataType<>(ID, ArenaRegistry::new, CODEC, null);
    private static AttachmentType<UUID> original;
    private static final int RETRY_TICKS = 20;
    private final Map<BlockPos, ArenaSession> sites = new HashMap<>();
    private final Set<ArenaSession> timers = new HashSet<>();

    /** 新世界第一次进入挑战时才需要登记表 */
    private ArenaRegistry() {
    }

    /** 从世界存档恢复所有场次，已击败记录和正在等待下一次按键的记录都保留 */
    private ArenaRegistry(List<ArenaSession> entries) {
        for (ArenaSession session : entries) {
            insert(session);
        }
    }

    /** 原生守卫的凭据保存在区块上，复制一份实体标签不会复制这份凭据 */
    public static void register() {
        original = AttachmentRegistry.create(STAMP, ArenaRegistry::persist);
        ArenaCommands.register();
        ServerTickEvents.END_LEVEL_TICK.register(ArenaRegistry::tick);
    }

    /** 只有旧机柜依赖服务器计时，带有实体计时板的新锻场不会加入队列 */
    private static void tick(ServerLevel level) {
        if (level.dimension() != Passage.VALLEY) {
            return;
        }
        ArenaRegistry registry = level.getDataStorage().get(TYPE);
        if (registry != null && !registry.timers.isEmpty()) {
            registry.advance(level);
        }
    }

    /** 到时按真实的复位钮。未加载的线路留待区块回来后复位，绝不为倒计时加载远处地形 */
    private void advance(ServerLevel level) {
        long now = level.getGameTime();
        var iterator = timers.iterator();
        while (iterator.hasNext()) {
            ArenaSession session = iterator.next();
            if (find(session.center) != session || !session.cycle.legacyPending()) {
                iterator.remove();
                continue;
            }
            if (session.current() && session.cycle.legacyPowered(now)) {
                continue;
            }
            if (!session.cycle.due(now, RETRY_TICKS)) {
                continue;
            }
            var panels = ForgePanels.find(level, session.center);
            if (panels != null && panels.restore(session)) {
                iterator.remove();
            }
        }
    }

    /** 只登记成功接通的机柜，重复切换仍然只保留一个计时任务 */
    void track(ArenaSession session) {
        if (session.cycle.legacyPending()) {
            timers.add(session);
        }
    }

    /** 只在真实地形生成期间记录模板创建的守卫，刷怪蛋、指令和手动放置模板不经过这里 */
    public static void stamp(ServerLevelAccessor world, EntitySpawnReason reason, ArenaGuardian guardian) {
        if (reason != EntitySpawnReason.STRUCTURE || !(world instanceof WorldGenRegion region)) {
            return;
        }
        var chunk = region.getCenter();
        BlockPos pos = guardian.blockPosition();
        if (guardian.level().dimension() != Passage.VALLEY || !chunk.contains(pos)) {
            return;
        }
        if (pos.getX() != chunk.getMinBlockX() || pos.getZ() != chunk.getMinBlockZ()) {
            return;
        }
        var origin = region.getChunk(chunk.x(), chunk.z());
        if (origin.getAttached(original) == null) {
            origin.setAttached(original, guardian.getUUID());
        }
    }

    /** 用已经载入的中心区块核对世界生成时的原始编号，不为此强制加载远方区块 */
    static UUID stamp(ServerLevel level, BlockPos center) {
        var chunk = level.getChunkSource().getChunkNow(center.getX() >> 4, center.getZ() >> 4);
        if (chunk == null) {
            return null;
        }
        return chunk.getAttached(original);
    }

    /** 只在主线程按世界和维度取数据，切换存档不会沿用上一场的静态缓存 */
    public static ArenaRegistry get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** 通过原点查询已有记录，不能因为守卫暂未加载而创建替代品 */
    public ArenaSession find(BlockPos center) {
        return sites.get(center);
    }

    /** 自然生成和旧档迁移只能占用空位 */
    ArenaSession claim(ArenaSite site, UUID owner) {
        ArenaSession existing = find(site.center);
        if (existing != null) {
            return existing;
        }
        return replace(site, owner);
    }

    /** 只有显式重开才能替换已结束的场次 */
    ArenaSession replace(ArenaSite site, UUID owner) {
        ArenaSession session = new ArenaSession(site, owner);
        insert(session);
        setDirty();
        return session;
    }

    /** 归档时只写入编号与数据，不写入世界、实体或区块对象 */
    private List<ArenaSession> entries() {
        return List.copyOf(sites.values());
    }

    /** 新建与读档使用同一个索引 */
    private void insert(ArenaSession session) {
        sites.put(session.center, session);
        session.connect(this);
        track(session);
    }

    /** 生成区块随地图落盘，凭据不需要同步到客户端 */
    private static void persist(AttachmentRegistry.Builder<UUID> builder) {
        builder.persistent(UUIDUtil.CODEC);
    }
}
