package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** 在同一座末班站先后安排四、三、二、一人站在露天处，检查每对导弹各自的追踪和锁定 */
final class PartyTargetsTrial implements TrialPlan {
    private static final int[] COLUMNS = {-8, 8, -8, 8};
    private static final int[] ROWS = {4, 4, 10, 10};
    private static final int[] EXPOSED = {4, 4, 4, 4, 3, 2, 1};
    private static final int TIMEOUT = 2200;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private Field field;

    /** 本机负责加载自然站台，额外玩家由服务端各自管理 */
    PartyTargetsTrial(MinecraftServer server) {
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 每刻直接检查客户端使用的实体同步字段 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 玩家在飞行期间换位，下一次发射时才改变参与人数 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            var search = new SiteSearch(visit.level, "last_station");
            field = new Field(visit, search, search.find(0, 0));
        }
        if (tick > TIMEOUT) {
            throw new IllegalStateException("没有完成七次不同人数的齐射");
        }
        if (tick >= 110) {
            field.inspect(tick);
            if (field.done) {
                return visit.report();
            }
        }
        return false;
    }

    /** 按实际建筑方向布置四名玩家，各自保持在独立的落点 */
    private final class Field extends Expedition {
        private final StationLayout deck;
        private final TrialPlayer[] crew = new TrialPlayer[COLUMNS.length];
        private final int[] chosen = new int[COLUMNS.length];
        private final List<BlockPos> locked = new ArrayList<>();
        private Listener boss;
        private long launch = -1;
        private int wave;
        private int active;
        private int moving;
        private boolean done;

        /** 建筑随种子旋转，场内坐标随站台转动 */
        Field(FieldVisit visit, SiteSearch search, ChunkPos start) {
            super(visit, search, start, 3);
            deck = new StationLayout(origin, turn);
            view(0, 11, 18, 0, 3, 0);
        }

        /** 飞行前段单独移动第二对的目标，再检查最后一秒所有落点是否保持不动 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                enter();
                return;
            }
            for (TrialPlayer player : crew) {
                player.receive();
                player.actor.setHealth(20);
            }
            if (boss.shots.count() == 0) {
                if (launch >= 0) {
                    nextWave();
                }
                return;
            }
            if (boss.shots.start() != launch) {
                begin();
            }
            long age = visit.level.getGameTime() - launch;
            if (wave == 0) {
                move(age);
            }
            checkMarks(age);
        }

        /** 四人第一次同时进站，名字不同，账号由测试连接独立分配 */
        private void enter() {
            var found = visit.level.getEntitiesOfClass(Listener.class, room());
            if (found.size() != 1 || !found.getFirst().binding().official()) {
                return;
            }
            boss = found.getFirst();
            for (int index = 0; index < crew.length; index = index + 1) {
                crew[index] = new TrialPlayer(visit.level, "Radio" + index, GameType.SURVIVAL, place(index));
            }
            server.tickRateManager().requestGameToSprint(1200);
        }

        /** 最近四波每人应当正好被选到三次，第四个人不会一直处于安全状态 */
        private void begin() {
            launch = boss.shots.start();
            locked.clear();
            active = Math.min(EXPOSED[wave], 3);
            int guided = active * 2;
            int count = boss.shots.count();
            visit.expect(count == guided || count == guided + 1, "前期弹数异常 " + count);
            var selected = new HashSet<Integer>();
            for (int group = 0; group < active; group = group + 1) {
                int member = indexOf(boss.shots.target(group * 2));
                visit.expect(selected.add(member), "两对导弹锁住同一个人");
                if (wave < 4) {
                    chosen[member] = chosen[member] + 1;
                }
                if (group == 1) {
                    moving = member;
                }
            }
            System.out.println("PARTY TARGETS outside=" + EXPOSED[wave] + " guided=" + guided + " total=" + count);
        }

        /** 第二人离开时只有这一对提前锁定，另一对和第三对仍能追踪 */
        private void move(long age) {
            BlockPos offset = place(moving).east(2);
            if (age == 1) {
                crew[moving].stand(offset);
            }
            if (age == 4) {
                visit.expect(boss.shots.target(2).equals(offset), "第二对主弹没跟上自己的玩家");
                crew[moving].stand(shelter(moving));
            }
            if (age == 7) {
                visit.expect(boss.shots.tracking(0) && boss.shots.tracking(4), "队友进屋使其他导弹停止追踪");
                visit.expect(!boss.shots.tracking(2) && !boss.shots.tracking(3), "进屋后仍被追踪");
            }
        }

        /** 即使六枚追踪弹同场也不能占用相同的格子，最后二十刻不再修改落点 */
        private void checkMarks(long age) {
            var points = new HashSet<BlockPos>();
            for (int index = 0; index < boss.shots.count(); index = index + 1) {
                BlockPos point = boss.shots.target(index);
                visit.expect(points.add(point), "导弹落点重叠 " + point);
                if (age == 0) {
                    visit.expect(boss.shots.tracking(index) == (index < active * 2), "起飞跟踪状态异常 " + index);
                }
                if (age == ListenerVolley.TRACK_TICKS) {
                    locked.add(point);
                }
                if (age >= ListenerVolley.TRACK_TICKS) {
                    visit.expect(!boss.shots.tracking(index) && point.equals(locked.get(index)), "锁定后改变落点");
                }
            }
            if (age == ListenerVolley.TRACK_TICKS + 1) {
                for (int index = 0; index < EXPOSED[wave]; index = index + 1) {
                    crew[index].stand(place(index).south(2));
                }
            }
        }

        /** 按下一波人数将其他人移入值班室，他们仍能看到血条 */
        private void nextWave() {
            wave = wave + 1;
            launch = -1;
            if (wave == EXPOSED.length) {
                for (int index = 0; index < crew.length; index = index + 1) {
                    visit.expect(chosen[index] == 3, "四人轮换次数错误 " + chosen[index]);
                    crew[index].close();
                }
                done = true;
                return;
            }
            for (int index = 0; index < crew.length; index = index + 1) {
                if (index < EXPOSED[wave]) {
                    crew[index].stand(place(index));
                } else {
                    crew[index].stand(shelter(index));
                }
            }
        }

        /** 由真实落点反查目标，不能只按服务器内部的目标列表推断 */
        private int indexOf(BlockPos feet) {
            for (int index = 0; index < EXPOSED[wave]; index = index + 1) {
                if (feet.equals(crew[index].actor.blockPosition())) {
                    return index;
                }
            }
            throw new IllegalStateException("主弹没有瞄准站台上的队友 " + feet);
        }

        /** 四个互不重叠的下层瞄准点 */
        private BlockPos place(int index) {
            return deck.at(COLUMNS[index], ROWS[index]);
        }

        /** 每个人都有独立的避险位置 */
        private BlockPos shelter(int index) {
            return deck.at(index - 2, StationLayout.OFFICE_ROW + 1);
        }
    }
}
