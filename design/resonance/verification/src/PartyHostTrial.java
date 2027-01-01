package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.tools.machine.Transport;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;

/** 两个独立的游戏进程通过本机连接，服务端只准备场地，菜单和报台操作都由客户端发包 */
final class PartyHostTrial implements TrialPlan {
    private static final int JOIN_LIMIT = 4400;
    private static final int ACTION_LIMIT = 1200;
    private static final int SERVER_HEIGHT = 210;
    private static final int WELCOME_TICKS = 30;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private ServerPlayer guest;
    private int joined;
    private int opened;
    private ReaderMenu tape;
    private BlockPos benchPosition;
    private PartyBench bench;
    private Station station;

    /** 只在测试器刚创建的本地单人世界运行，不能修改专用服务器或已公开的世界 */
    PartyHostTrial(MinecraftServer server) {
        if (server.isDedicatedServer() || server.isPublished() || !Boolean.getBoolean("court.loopback")) {
            throw new IllegalStateException("双客户端试验只允许在隔离世界内运行");
        }
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 结果从两端的菜单与实体读取，无需录制屏幕 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 等另一台客户端进入，依次检查共同操作纸带和实际报台 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("difficulty peaceful");
            listen();
        }
        if (guest == null) {
            findGuest(tick);
            return false;
        }
        if (station != null) {
            station.inspect(tick);
            if (station.done) {
                return visit.report();
            }
            return false;
        }
        if (tick > joined + ACTION_LIMIT) {
            throw new IllegalStateException("两端没有完成共同读带和分别装配");
        }
        if (tick == joined + WELCOME_TICKS) {
            sharedReader();
        } else if (bench != null) {
            if (bench.finished()) {
                return finishWorkshop(tick);
            }
        } else if (tape != null && finishedTape()) {
            visit.checkProgress("eight_beats", false);
            visit.checkProgress(guest, "eight_beats", true);
            System.out.println("PARTY LINK shared tape code=129 period=20 operator=guest");
            bench = new PartyBench(visit.player, guest, benchPosition);
        }
        return false;
    }

    /** 两版都检查背包和个人进度。组合版再跨维度进入同一座自然生成的末班站 */
    private boolean finishWorkshop(int tick) {
        visit.checkProgress("first_gate", true);
        visit.checkProgress(guest, "first_gate", true);
        System.out.println("PARTY LINK separate inventories verified");
        if (visit.level == null) {
            return visit.report();
        }
        visit.command("difficulty normal");
        var search = new SiteSearch(visit.level, "last_station");
        station = new Station(visit, search, search.find(0, 0));
        opened = tick;
        return false;
    }

    /** 由系统分配本机空闲端口。不广播局域网，也不改动任何常用实例的服务器配置 */
    private void listen() {
        try {
            InetAddress local = InetAddress.getByName("127.0.0.1");
            int port;
            try (var socket = new ServerSocket(0, 1, local)) {
                port = socket.getLocalPort();
            }
            // 两端使用 Loom 提供的本地开发身份，监听器只接受本机回环连接
            server.getConnection().startTcpServerListener(local, port);
            server.setUsesAuthentication(false);
            System.out.println("PARTY LINK listening 127.0.0.1:" + port);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** 等待客户端完成加载，不能把半登录状态当作玩家正常在操作 */
    private void findGuest(int tick) {
        if (tick > JOIN_LIMIT) {
            throw new IllegalStateException("第二台游戏客户端未在期限内进入本机试验");
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player != visit.player && player.connection.hasClientLoaded()) {
                guest = player;
                joined = tick;
                System.out.println("PARTY LINK connected " + guest.getScoreboardName());
                return;
            }
        }
    }

    /** 两端都用生存模式操作一张纸带，窗口编号由原版各自分配 */
    private void sharedReader() {
        var level = server.overworld();
        BlockPos origin = visit.player.blockPosition().atY(SERVER_HEIGHT);
        for (BlockPos floor : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, -1, 3))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(origin, ReaderModule.BLOCK.defaultBlockState());
        var reader = (ReaderEntity) level.getBlockEntity(origin);
        reader.setItem(0, new ItemStack(Items.PAPER));
        open(visit.player, reader, origin.west());
        open(guest, reader, origin.east());
        tape = (ReaderMenu) visit.player.containerMenu;
        benchPosition = origin.north();
        System.out.println("PARTY LINK reader opened");
    }

    /** 给两人分别安排可触及读带机的落点 */
    private void open(ServerPlayer player, ReaderEntity reader, BlockPos feet) {
        player.setGameMode(GameType.SURVIVAL);
        String position = (feet.getX() + 0.5) + " " + feet.getY() + " " + (feet.getZ() + 0.5);
        visit.command("tp " + player.getUUID() + " " + position);
        player.openMenu(reader);
    }

    /** 两端确认收到相同的节拍后各自关窗，服务器再从机器里核对读数 */
    private boolean finishedTape() {
        if (visit.player.containerMenu != visit.player.inventoryMenu || guest.containerMenu != guest.inventoryMenu) {
            return false;
        }
        return tape.code() == PartyClient.BOTH_ENDS && tape.mode() == Transport.PLAYING && tape.period() == 20;
    }

    /** 客户端收到同一封电报后，客人通过原版右键交互发回信号 */
    private final class Station extends Expedition {
        private boolean assigned;
        private boolean done;

        /** 自然生成的末班站保留原来的实体、保护区、按钮和接线 */
        Station(FieldVisit visit, SiteSearch search, ChunkPos start) {
            super(visit, search, start, 3);
            view(-4, 0, 6, 0, 2, 0);
            moveGuest(4, 0, 6, 0, 2, 0);
        }

        /** 只移动到报台附近，不预先按键，不改变报务员的阶段、眼灯或生命 */
        @Override
        void inspect(int tick) {
            if (tick - opened > ACTION_LIMIT) {
                throw new IllegalStateException("真实客户端没有回电或没有同步开甲动作");
            }
            var robots = visit.level.getEntitiesOfClass(Listener.class, room());
            if (robots.size() != 1) {
                return;
            }
            var boss = robots.getFirst();
            // 先让两端都看到两对导弹完成追踪，再把访客送上发报台
            long age = visit.level.getGameTime() - boss.shots.start();
            if (!assigned && boss.phase() == Phase.CALL && boss.shots.count() > 0 && age >= ListenerVolley.TRACK_TICKS) {
                assigned = true;
                int column = StationLayout.column(boss.question());
                int row = StationLayout.buttonRow(boss.question());
                int beside = column - Integer.signum(column);
                if (column == 0) {
                    beside = 1;
                }
                moveGuest(beside, StationLayout.RISE, row + 1, column, StationLayout.RISE, row);
                System.out.println("PARTY LINK call=" + boss.question() + " id=" + boss.getUUID());
            }
            if (assigned && boss.phase() == Phase.OPEN && boss.poseTicks() >= 50) {
                visit.expect(boss.getHealth() == Listener.HEALTH, "按对按钮不应自动扣血");
                done = true;
            }
        }

        /** 只移动访客，房主继续在地面观察同一台机器 */
        private void moveGuest(int x, int y, int z, int lookX, int lookY, int lookZ) {
            String point = pose(x, y, z, lookX, lookY, lookZ);
            visit.command("execute in sapphirelogic:resonance run tp " + guest.getUUID() + " " + point);
        }
    }
}
