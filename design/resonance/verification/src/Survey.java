package dev.sapphirelogic.resonance.check;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** 对每个自然落点读取原版结构记录，在不调用建造函数的情况下操作实际计算机 */
final class Survey implements TrialPlan {
    static final int INTERVAL = 1140;
    private static final int[] SHOTS = {173, 235, 298, 368, 438, 511, 574, 982, 1109};
    private static final int[] VISIT_SHOTS = {173, 275, 345, 415, 490, 635, 685, 735, 785, 835, 885, 935, 985, 1088};
    private static final int SITE_COUNT = Rotation.values().length;
    private static final int SEARCH_LIMIT = 32;
    private static final int BOOT_INTERVAL = 245;
    private static final boolean BOOT_ONLY = Boolean.getBoolean("court.boot");
    private final MinecraftServer server;
    private final ServerLevel tide;
    private final boolean reviewing;
    private final List<ChunkPos> sites = new ArrayList<>();
    private final SiteSearch court;
    private Panel console;
    private ArithmeticPanel arithmetic;
    private int failures;

    /** 从正式动态注册表读取谐振界和演算庭 */
    Survey(MinecraftServer server, boolean reviewing) {
        this.server = server;
        this.reviewing = reviewing;
        Identifier world = Identifier.parse("sapphirelogic:resonance");
        tide = server.getLevel(ResourceKey.create(Registries.DIMENSION, world));
        court = new SiteSearch(tide, "tide_court");
    }

    /** 截图与操作共用一条时间轴 */
    @Override
    public int photo(int tick, int previous) {
        if (BOOT_ONLY) {
            return 0;
        }
        int[] schedule = SHOTS;
        if (tick >= SITE_COUNT * INTERVAL) {
            schedule = VISIT_SHOTS;
        }
        int start = tick - tick % INTERVAL;
        for (int shot : schedule) {
            int due = start + shot;
            if (previous < due && tick >= due && tick < due + 8) {
                return due;
            }
        }
        return 0;
    }

    /** 四种朝向各选一座，每个落点都走完一次程序和一次自动运行 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            locate();
        }
        if (tick < 20) {
            return false;
        }
        if (BOOT_ONLY) {
            return startup(tick);
        }
        int index = tick / INTERVAL;
        int time = tick % INTERVAL;
        if (index >= sites.size()) {
            return finish(time);
        }
        if (time == 20) {
            visit(sites.get(index));
        }
        if (time == 196) {
            console.vault(!reviewing);
            desk();
        }
        if (time >= 220 && console != null) {
            console.operate(time);
            failures = failures + arithmetic.rotatedTest(time);
        }
        if (time == 1110 && console != null) {
            failures = failures + console.failures();
            if (reviewing) {
                System.out.println("COURT REOPENED failures=" + failures);
                return true;
            }
        }
        return false;
    }

    /** 快速检查首次上电，始终不按复位键，避免掩盖分批加载时出现的断点 */
    private boolean startup(int tick) {
        int index = tick / BOOT_INTERVAL;
        int time = tick % BOOT_INTERVAL;
        if (index >= sites.size()) {
            System.out.println("COURT BOOT sites=" + sites.size() + " failures=" + failures);
            return true;
        }
        if (time == 20) {
            visit(sites.get(index));
        }
        if (time == 196) {
            desk();
        }
        if (time == 220) {
            console.hardware();
            console.result(0, 0, false);
            failures = failures + console.failures();
        }
        return false;
    }

    /** 从入口附近开始，去不同象限寻找尚未测试的朝向。重开副本只看第一座 */
    private void locate() {
        var directions = new HashSet<Rotation>();
        for (int trial = 0; trial < SEARCH_LIMIT; trial = trial + 1) {
            int east = 16384 * trial;
            int south = 32768;
            if (trial == 0) {
                south = 0;
            }
            if (trial > 0 && trial % 2 == 0) {
                east = -32768 * trial;
                south = -south;
            }
            ChunkPos pos = court.find(east, south);
            var start = court.read(pos, ChunkStatus.STRUCTURE_STARTS);
            Rotation turn = start.getPieces().getFirst().getRotation();
            if (directions.add(turn)) {
                sites.add(pos);
            }
            if (reviewing || directions.size() == SITE_COUNT) {
                System.out.println("COURT SAMPLES " + sites + " directions=" + directions);
                return;
            }
        }
        throw new IllegalStateException("演算庭没有覆盖全部朝向 " + directions);
    }

    /** 加载这片新地形，只从世界记录读取建筑的边界和朝向 */
    private void visit(ChunkPos pos) {
        var start = court.open(pos);
        var piece = start.getPieces().getFirst();
        var box = piece.getBoundingBox();
        Rotation rotation = piece.getRotation();
        BlockPos origin = new BlockPos(box.getCenter().getX(), box.minY() + 31, box.getCenter().getZ());
        console = new Panel(tide, origin, rotation);
        arithmetic = new ArithmeticPanel(tide, origin, rotation);
        System.out.println("COURT NATURAL " + pos + " " + origin + " " + rotation + " " + box);
        if (reviewing) {
            var player = server.getPlayerList().getPlayers().getFirst();
            BlockPos desk = origin.offset(new BlockPos(0, 1, 43).rotate(rotation));
            System.out.println("COURT RELOAD " + player.level().dimension() + " " + player.blockPosition());
            if (player.level() != tide || !player.blockPosition().equals(desk)) {
                throw new IllegalStateException("演示副本没有停在控制台前 " + desk);
            }
            return;
        }
        command("gamemode spectator");
        command("execute in sapphirelogic:resonance run tp @s " + console.pose(35, 64, 77, 0, 9, 0));
    }

    /** 固定观察点位于按钮南面，朝向随天然结构旋转 */
    private void desk() {
        String landing = console.pose(0, 1, 43, 0, 6, 16);
        System.out.println("COURT DESK " + landing);
        command("execute in sapphirelogic:resonance run tp @s " + landing);
        command("gamemode creative");
    }

    /** 再访第一座演算庭，验证改写程序、溢出、复位，然后把示例留在初始状态 */
    private boolean finish(int time) {
        if (time == 10) {
            visit(sites.getFirst());
        }
        if (time == 160) {
            desk();
        }
        if (time >= 180 && time <= 580) {
            console.reprogram(time);
        }
        if (time >= 590 && time < 1020) {
            tour(time);
        }
        if (time == 1020) {
            desk();
        }
        if (time == 1100) {
            console.result(0, 0, false);
            failures = failures + console.failures();
            System.out.println("COURT FINISHED sites=" + sites.size() + " failures=" + failures);
            return true;
        }
        return false;
    }

    /** 从不同高度核对机架、控制台、程序区、时钟和译码板，坐标跟随结构旋转 */
    private void tour(int time) {
        if (time == 590) {
            command("gamemode spectator");
            view(40, -39, 107, 0, -11, 0);
        }
        if (time == 645) {
            view(-40, 34, 118, 0, 6, -4);
        }
        if (time == 695) {
            view(0, 54, 83, 0, 8, 0);
        }
        if (time == 745) {
            view(-27, 12, 46, -26, 0, 29);
        }
        if (time == 795) {
            view(24, 16, 45, 24, 0, 27);
        }
        if (time == 845) {
            view(21, 28, -33, 5, 10, -5);
        }
        if (time == 895) {
            view(0, 84, 1, 0, 0, 0);
        }
        if (time == 945) {
            view(0, 5, 46, 0, 13, 12);
        }
    }

    /** 在同一维度移动观察者，留出区块渲染时间 */
    private void view(int x, int y, int z, int focusX, int focusY, int focusZ) {
        command("tp @s " + console.pose(x, y, z, focusX, focusY, focusZ));
    }

    /** 仅使用传送与游戏模式命令，不放置任何方块 */
    private void command(String action) {
        String wrapped = "execute as @a at @s run " + action;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), wrapped);
    }
}
