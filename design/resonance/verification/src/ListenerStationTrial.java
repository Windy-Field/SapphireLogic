package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.content.engineering.LiftCar;
import dev.sapphirelogic.resonance.content.engineering.LiftRoute;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 到游戏自然选择的站台核对索塔、升降井、双向高架桥和备用楼梯 */
final class ListenerStationTrial implements TrialPlan {
    private static final int[] FRAMES = {92, 134, 164, 194, 225, 265, 307, 364, 442, 548, 584};
    private final FieldVisit visit;
    private Station hall;

    /** 自建和平存档，让试验员专心查验路径与吊篮线路 */
    ListenerStationTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 同一座建筑分别从中轴、斜上方、桥面和夜间观察 */
    @Override
    public int photo(int tick, int previous) {
        for (int frame : FRAMES) {
            if (tick >= frame && previous < frame) {
                return frame;
            }
        }
        return 0;
    }

    /** 先等整座站台加载完，再切换为生存模式操作两侧升降台 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            visit.command("time of sapphirelogic:resonance set 1600");
            var search = new SiteSearch(visit.level, "last_station");
            hall = new Station(visit, search, search.find(0, 0));
        }
        if (tick > 15) {
            hall.inspect(tick);
        }
        if (tick == 1000) {
            return visit.report();
        }
        return false;
    }

    /** 实际出生方位由世界种子决定，所有检查都沿模板本地坐标执行 */
    private static final class Station extends Expedition {
        private static final double PACE = 0.21;
        private final StationLayout layout;
        private final StringBuilder pattern = new StringBuilder();

        /** 中轴上的相机对准后厅晶体 */
        Station(FieldVisit visit, SiteSearch search, ChunkPos chunk) {
            super(visit, search, chunk, 3);
            layout = new StationLayout(origin, turn);
            view(0, 20, 48, 0, 14, 2);
        }

        /** 移动镜头和起降都留出足够的客户端插值时间 */
        @Override
        void inspect(int tick) {
            if (tick == 100) {
                view(31, 36, 40, 0, 12, 0);
            }
            if (tick == 140) {
                view(0, 57, 20, 0, 2, 0);
            }
            if (tick == 170) {
                view(0, 0, 24, 0, 5, 1);
            }
            if (tick == 202) {
                view(0, 11, 7, 0, 5, -2);
            }
            if (tick == 232) {
                view(-17, 5, 11, -22, 7, 2);
            }
            if (tick == 274) {
                view(0, 0, -12, 0, 2, -20);
            }
            if (tick == 311) {
                inspectDeck();
                visit.command("gamemode survival");
            }
            if (tick == 319) {
                walk();
                view(-StationLayout.LIFT, 0, 7, -StationLayout.LIFT, 0, 6);
            }
            if (tick == 334 || tick == 384) {
                ride(-1, tick == 384);
            }
            if (tick == 428) {
                landed(-1, 0);
                view(StationLayout.LIFT, 0, 7, StationLayout.LIFT, 0, 6);
            }
            if (tick == 442 || tick == 490) {
                ride(1, tick == 490);
            }
            if (tick == 532) {
                landed(1, 0);
                visit.command("gamemode spectator");
                visit.command("time of sapphirelogic:resonance set 13700");
                view(0, 12, 51, 0, 13, 0);
            }
            if (tick == 555) {
                view(-25, 25, 42, 0, 11, 1);
            }
            if (tick == 602) {
                visit.command("gamemode survival");
            }
            if (tick >= 610) {
                send(tick - 610);
            }
        }

        /** 三座发报台依次按下，记录最后一格粉线，不能让一条回电串到相邻线路 */
        private void send(int tick) {
            int index = tick / 126;
            int age = tick % 126;
            if (index >= StationSignal.CALLS.size()) {
                return;
            }
            StationSignal station = StationSignal.CALLS.get(index);
            int east = StationLayout.column(station);
            int row = StationLayout.buttonRow(station);
            if (age == 0) {
                int inner = east - Integer.signum(east);
                if (east == 0) {
                    inner = 1;
                }
                view(inner, StationLayout.RISE, row + 1, east, StationLayout.RISE, row);
                pattern.setLength(0);
            }
            if (age == 10) {
                var pos = layout.button(station);
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                var player = visit.player;
                player.gameMode.useItemOn(player, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
                visit.expect(layout.pressed(visit.level, station), "按钮没有生效 " + station);
            }
            if (age <= 10 || age > 10 + StationWave.RECORD) {
                return;
            }
            for (StationSignal other : StationSignal.CALLS) {
                if (station != other) {
                    visit.expect(!layout.powered(visit.level, other), "报台串线 " + station + " 到 " + other);
                }
            }
            if (layout.powered(visit.level, station)) {
                pattern.append('1');
            } else {
                pattern.append('0');
            }
            if (pattern.length() == StationWave.RECORD) {
                System.out.println("LISTENER waveform " + station + " " + pattern);
                StationWave.verify(visit, station, pattern.toString());
            }
        }

        /** 在真实方块上检查机头朝向、两端框架、竖井和守卫登记 */
        private void inspectDeck() {
            var bosses = visit.level.getEntitiesOfClass(Listener.class, room());
            visit.expect(bosses.size() == 1 && bosses.getFirst().binding().official(), "站台守卫登记失败");
            Direction front = turn.rotate(Direction.NORTH);
            for (int side : new int[]{-1, 1}) {
                BlockPos lower = layout.at(side * StationLayout.LIFT, StationLayout.LIFT_ROW).below();
                BlockPos upper = lower.above(StationLayout.RISE);
                visit.expect(LiftRoute.complete(visit.level, lower, front), "下站机头不完整 " + lower);
                visit.expect(LiftRoute.complete(visit.level, upper, front), "上站机头不完整 " + upper);
                boolean open = LiftRoute.clear(visit.level, LiftRoute.berth(lower, front), LiftRoute.berth(upper, front));
                visit.expect(open, "吊篮井被堵住 " + side);
            }
        }

        /** 使用正常玩家的碰撞箱按固定步幅通过桥面，计入上桥和离桥的两次转弯 */
        private void walk() {
            StairWalker walker = new StairWalker(visit.player);
            for (int side : new int[]{-1, 1}) {
                int near = side * (StationLayout.DESK - 1);
                BlockPos start = layout.upper(near, 3);
                BlockPos first = layout.upper(near, 10);
                BlockPos second = layout.upper(-near, 10);
                BlockPos finish = layout.upper(-near, 3);
                Direction across = Direction.EAST;
                if (side > 0) {
                    across = Direction.WEST;
                }
                int ticks = path(walker, start, first, Direction.SOUTH);
                ticks = ticks + path(walker, first, second, across);
                ticks = ticks + path(walker, second, finish, Direction.NORTH);
                visit.expect(ticks + 20 < Listener.CALL_TICKS, "过桥后没有足够按键时间 " + ticks);
                System.out.println("LISTENER bridge side=" + side + " ticks=" + ticks + " stride=" + PACE);
                int stair = side * 18;
                path(walker, layout.at(stair, 19), layout.upper(stair, 12), Direction.NORTH);
                path(walker, layout.at(stair, -17), layout.upper(stair, -10), Direction.SOUTH);
                BlockPos corner = layout.upper(16 * side, 3);
                BlockPos rear = layout.upper(16 * side, -9);
                BlockPos center = layout.upper(0, -9);
                int rearTicks = path(walker, start, corner, across);
                rearTicks = rearTicks + path(walker, corner, rear, Direction.NORTH);
                rearTicks = rearTicks + path(walker, rear, center, across);
                visit.expect(rearTicks + 20 < Listener.CALL_TICKS, "到 R 站超出时间 " + rearTicks);
                System.out.println("LISTENER rear side=" + side + " ticks=" + rearTicks);
            }
        }

        /** 每段都必须走到目标的水平位置和准确高度 */
        private int path(StairWalker walker, BlockPos start, BlockPos end, Direction direction) {
            boolean crossed = walker.cross(start, end, turn.rotate(direction), PACE);
            visit.expect(crossed, "通道受阻 " + start + " 至 " + end);
            return walker.ticks();
        }

        /** 真正空手右键机头，经过场地保护再搭乘实体吊篮 */
        private void ride(int side, boolean descending) {
            int height = 0;
            if (descending) {
                height = StationLayout.RISE;
            }
            landed(side, height);
            BlockPos point = layout.at(side * StationLayout.LIFT, StationLayout.LIFT_ROW).above(height).below();
            var hit = new BlockHitResult(Vec3.atCenterOf(point), Direction.UP, point, false);
            var player = visit.player;
            player.gameMode.useItemOn(player, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            visit.expect(player.getVehicle() instanceof LiftCar, "无法搭乘吊篮 " + point);
        }

        /** 只认吊篮正常停靠后的玩家位置 */
        private void landed(int side, int rise) {
            var player = visit.player;
            BlockPos expected = layout.at(side * StationLayout.LIFT, StationLayout.LIFT_ROW + 1).above(rise);
            visit.expect(!player.isPassenger() && player.blockPosition().equals(expected),
                    "升降台到站偏移 " + player.blockPosition() + " 预期 " + expected);
            System.out.println("LISTENER lift side=" + side + " floor=" + rise + " at=" + player.blockPosition());
        }
    }
}
