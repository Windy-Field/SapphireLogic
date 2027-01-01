package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** 用真实横移键检查第二枚是否拦住直行路线，再在最后一秒变向躲开 */
final class ListenerRunTrial implements TrialPlan {
    private static final int SALVOS = 3;
    private final FieldVisit visit;
    private final boolean filming = Boolean.getBoolean("court.film");
    private volatile boolean moving;
    private volatile boolean forward;
    private volatile boolean backward;
    private volatile int frame;
    private Runway runway;
    private int clip;

    /** 用独立客户端的正常移动输入，不给演员加速度效果 */
    ListenerRunTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 从玩家身后记录脚下预警，按键由试验存档的实际发射时刻控制 */
    @Override
    public int photo(int tick, int previous) {
        var options = Minecraft.getInstance().options;
        options.keyRight.setDown(moving);
        options.keyUp.setDown(forward);
        options.keyDown.setDown(backward);
        if (options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (frame > previous) {
            return frame;
        }
        return 0;
    }

    /** 每轮保留追踪、锁定、躲开和爆炸的连续画面 */
    @Override
    public int film(int tick) {
        return clip;
    }

    /** 机位跟随自然生成的站台，结束时恢复游戏时速 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("gamerule minecraft:natural_health_regeneration false");
            visit.command("time of sapphirelogic:resonance set 3000");
            SiteSearch sites = new SiteSearch(visit.level, "last_station");
            runway = new Runway(visit, sites, sites.find(0, 0));
        }
        if (tick >= 100) {
            runway.inspect(tick);
            if (runway.done) {
                visit.command("tick rate 20");
                return visit.report();
            }
        }
        if (tick > 900) {
            throw new IllegalStateException("玩家横移试验超时");
        }
        return false;
    }

    /** 一次只走一条平坦的下层通道，齐射之间才回到起跑点 */
    private final class Runway extends Expedition {
        private final VolleyCheck volley;
        private final StationLayout deck;
        private Vec3 first;
        private Vec3 second;
        private Listener boss;
        private Vec3 start;
        private Vec3 locked;
        private long fired;
        private float beforeImpact;
        private int launches;
        private int intercepted;
        private boolean done;

        /** 起点在守卫九格以内，足够唤醒它 */
        Runway(FieldVisit visit, SiteSearch sites, ChunkPos chunk) {
            super(visit, sites, chunk, 3);
            volley = new VolleyCheck(visit);
            deck = new StationLayout(origin, turn);
            stand();
        }

        /** 玩家看向内场，向右沿站台纵向横移 */
        private void stand() {
            view(-8, 0, -2, -4, -3, -2);
            visit.player.setHealth(20);
        }

        /** 只在看到导弹起飞后开始移动，不预读随机的发射时刻 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                var machines = visit.level.getEntitiesOfClass(Listener.class, room());
                if (machines.size() == 1) {
                    boss = machines.getFirst();
                    visit.command("gamemode survival");
                    stand();
                    if (filming) {
                        visit.command("tick rate 7");
                    }
                }
                return;
            }
            if (boss.shots.count() > 0) {
                volley.inspect(boss);
                if (fired != boss.shots.start()) {
                    launched();
                }
            }
            if (clip == 0) {
                return;
            }
            long age = visit.level.getGameTime() - fired;
            if (age == 5 || age == 14 || age == ListenerVolley.FLIGHT - 2) {
                frame = tick;
            }
            if (age == ListenerVolley.TRACK_TICKS) {
                checkLead();
            }
            // 锁甲期间也会抛钩，单独记录爆炸前一刻的生命，避免把钩爪伤害算给导弹
            if (age == ListenerVolley.FLIGHT - 1) {
                beforeImpact = visit.player.getHealth();
            }
            if (age == ListenerVolley.FLIGHT) {
                report();
            }
            if (age == ListenerVolley.FLIGHT + 17) {
                clip = 0;
                if (launches == SALVOS) {
                    visit.expect(intercepted >= 1, "直行两次都没被副弹拦截");
                    done = true;
                } else {
                    stand();
                }
            }
        }

        /** 每个片段都从第一次收到发射记录开始 */
        private void launched() {
            fired = boss.shots.start();
            launches = launches + 1;
            start = visit.player.position();
            moving = true;
            clip = 8 + launches;
            System.out.println("RUN launch=" + launches + " count=" + boss.shots.count() + " line=" + boss.shots.isDash());
        }

        /** 沿站台纵向走，第一枚应贴近脚下，第二枚应沿实际走向提前落下 */
        private void checkLead() {
            locked = visit.player.position();
            first = ListenerVolley.center(boss.shots.target(0));
            second = ListenerVolley.center(boss.shots.target(1));
            Vec3 direction = locked.subtract(start).normalize();
            double lead = second.subtract(first).dot(direction);
            visit.expect(volley.moved(boss, 0) && first.distanceTo(locked) < 1.5, "第一枚没追到脚下");
            visit.expect(lead >= 3 && lead <= 7, "预判弹没有落在前进方向 " + lead);
            System.out.println("RUN lock=" + launches + " first=" + first + " ahead=" + lead);
            if (launches == 2) {
                // 在两个横向出口里挑没有固定弹的那一个，锁定以后才转弯
                moving = false;
                boolean blocked = false;
                for (int index = 2; index < boss.shots.count(); index = index + 1) {
                    if (deck.east(boss.shots.target(index)) > deck.east(boss.shots.target(0))) {
                        blocked = true;
                    }
                }
                forward = !blocked;
                backward = blocked;
            }
        }

        /** 分开验证两枚弹的范围，直行玩家应离开第一枚却走到第二枚，转弯能躲开两枚 */
        private void report() {
            moving = false;
            forward = false;
            backward = false;
            Vec3 feet = visit.player.position();
            double distance = feet.distanceTo(locked);
            float damage = beforeImpact - visit.player.getHealth();
            boolean direct = ListenerVolley.inside(feet, first);
            boolean forecast = ListenerVolley.inside(feet, second);
            visit.expect(!direct, "最后一秒未走出第一枚爆心 " + distance);
            if (launches == 2) {
                visit.expect(!forecast && damage == 0, "变向后预判弹仍然追了过来");
            } else if (forecast && !direct) {
                visit.expect(damage == ListenerVolley.FIRST_DAMAGE, "进入预判范围却未受到正确伤害");
                intercepted = intercepted + 1;
            }
            System.out.println("RUN impact=" + launches + " trackingTravel=" + start.distanceTo(locked)
                    + " lastSecond=" + distance + " direct=" + direct + " forecast=" + forecast
                    + " beforeImpact=" + beforeImpact + " damage=" + damage);
        }
    }
}
