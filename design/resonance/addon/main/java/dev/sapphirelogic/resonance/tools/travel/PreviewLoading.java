package dev.sapphirelogic.resonance.tools.travel;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.timers.FunctionCallback;

import java.util.EnumMap;
import java.util.Map;

/** 三个固定展区共用临时区块票。访客视距较小时，建筑四角也能进入正常运行状态 */
public final class PreviewLoading {
    private static final int TICKING_MARGIN = 2;
    private static final int RETRY_TICKS = 200;
    private static final int QUEUE_TICKS = 20;
    private static final int ENTRY_RADIUS = 440;
    private static final Site[] SITES = Site.values();
    private final Map<Site, Long> requested = new EnumMap<>(Site.class);

    /** 半径按固定教学模板最远的角计算，入口和建筑范围对应生成器里的 Arrival */
    private enum Site {
        VILLAGE("sl_vale_visit", "echo_vale", 0, 0, 3),
        STATION("sl_tide_visit", "tide_station", 0, 22, 4),
        COMPUTER("sl_cpu_visit", "tide_computer", 256, 0, 5);

        private final String tag;
        private final Identifier poll;
        private final int x;
        private final int z;
        private final int radius;

        /** 中心坐标按方块计，模板范围按区块计 */
        Site(String tag, String folder, int x, int z, int radius) {
            this.tag = tag;
            poll = Identifier.parse("sapphirelogic:resonance/" + folder + "/wait_1");
            this.x = x;
            this.z = z;
            this.radius = radius;
        }

        /** 最后一名访客在等候时下线，原版定时任务会停止。重新进服时只补缺少的检查 */
        void resume(ServerLevel level) {
            var events = level.getServer().getScheduledEvents();
            String event = poll.toString();
            if (!events.getEventsIds().contains(event)) {
                long next = level.getGameTime() + QUEUE_TICKS;
                events.schedule(event, next, new FunctionCallback(poll));
            }
        }

        /** 玩家已经离开候场区时不再为他加载远端区块 */
        boolean waiting(ServerPlayer player) {
            if (!player.entityTags().contains(tag)) {
                return false;
            }
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            return dx * dx + dz * dz <= ENTRY_RADIUS * ENTRY_RADIUS;
        }
    }

    /** 仅处理执行过创造入口命令的玩家，同一批访客只申请一次同一地点的票 */
    public boolean check(ServerPlayer player) {
        ServerLevel level = player.level();
        if (level.dimension() != Passage.VALLEY || !player.isCreative()) {
            return false;
        }
        for (Site site : SITES) {
            if (site.waiting(player)) {
                site.resume(level);
                load(level, site);
                return true;
            }
        }
        return false;
    }

    /** 入口函数的加载判断要求最外圈也能运行实体，原版传送票会自行到期 */
    private void load(ServerLevel level, Site site) {
        long now = level.getGameTime();
        Long last = requested.get(site);
        if (last != null && now - last < RETRY_TICKS) {
            return;
        }
        ChunkPos center = new ChunkPos(Math.floorDiv(site.x, 16), Math.floorDiv(site.z, 16));
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, center, site.radius + TICKING_MARGIN);
        requested.put(site, now);
    }

    /** 切换存档时清除旧世界的计时，不把上一个存档的请求带进来 */
    public void clear() {
        requested.clear();
    }
}
