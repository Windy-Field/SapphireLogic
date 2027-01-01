package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** 在生存模式下让守卫自然抛钩，逐处检查高台和桥边能否被拉到下层 */
final class ListenerHookTrial implements TrialPlan {
    private static final int LIMIT = 24;
    private static final int SIDESTEP = 4;
    private static final int GROUND = 5;
    private static final int INTERCEPT = 6;
    private static final int BREAK_AWAY = 7;
    private static final int OFFICE = 8;
    private static final int PLACES = 9;
    private static final int READY = RescueHook.AIM - 14;
    private static final int LANDED = RescueHook.STRIKE + 26;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private Crossing crossing;
    private volatile int frame;
    private final boolean filming = Boolean.getBoolean("court.film");
    private volatile boolean strafe;
    private volatile boolean behind;
    private int clip;

    /** 每次使用独立测试世界，不能在玩家自己的建筑中做拉拽试验 */
    ListenerHookTrial(MinecraftServer server) {
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 从命中前到落地都使用真实速度，只快进等待下一次提问的空档 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("gamerule minecraft:natural_health_regeneration false");
            visit.command("time of sapphirelogic:resonance set 3200");
            var sites = new SiteSearch(visit.level, "last_station");
            crossing = new Crossing(visit, sites, sites.find(0, 0));
        }
        if (tick >= 100) {
            crossing.inspect(tick);
            if (crossing.done) {
                return visit.report();
            }
        }
        if (tick > LIMIT * (Listener.CALL_TICKS + Listener.DODGE_TICKS) + 500) {
            throw new IllegalStateException("站台拉拽试验超时");
        }
        return false;
    }

    /** 只记录动作窗口，每次重试使用新的片段编号 */
    @Override
    public int film(int tick) {
        return clip;
    }

    /** 记录锁定、发射和下落时刻，预判试验使用原版的向右横移输入 */
    @Override
    public int photo(int tick, int previous) {
        var options = Minecraft.getInstance().options;
        options.keyRight.setDown(strafe);
        CameraType camera = CameraType.FIRST_PERSON;
        if (behind) {
            camera = CameraType.THIRD_PERSON_BACK;
        }
        if (options.getCameraType() != camera) {
            options.setCameraType(camera);
        }
        if (frame > previous) {
            return frame;
        }
        return 0;
    }

    /** 四处原栅栏位置、一次高台闪避和四种下层钩索状态 */
    private final class Crossing extends Expedition {
        private final ServerPlayer actor;
        private Listener machine;
        private int attempts;
        private int place;
        private Vec3 locked;
        private int forecastSide;
        private float health;
        private boolean retry;
        private boolean done;

        /** 测试者先以旁观模式抵达，再用生存模式靠近 */
        Crossing(FieldVisit visit, SiteSearch sites, ChunkPos chunk) {
            super(visit, sites, chunk, 3);
            actor = visit.player;
            view(0, 0, 7, 0, 4, 0);
        }

        /** 用户按键之外不动角色，拉力、碰撞、下落均由原版玩家处理 */
        @Override
        void inspect(int tick) {
            if (machine == null) {
                var residents = visit.level.getEntitiesOfClass(Listener.class, room());
                if (residents.size() == 1 && residents.getFirst().binding().official()) {
                    machine = residents.getFirst();
                    visit.command("gamemode survival");
                    actor.getInventory().clearContent();
                    actor.removeAllEffects();
                }
                return;
            }
            int age = machine.poseTicks();
            if (machine.phase() == Phase.CALL && age == 4) {
                // 让齐射先落在站场，避免把爆炸产生的位移当成钩索拉力
                view(0, 0, StationLayout.OFFICE_ROW, 0, 3, 0);
                server.tickRateManager().requestGameToSprint(Listener.CALL_TICKS - 35);
            }
            if (machine.phase() != Phase.DODGE) {
                return;
            }
            if (age == READY) {
                stand();
            }
            if (age == RescueHook.AIM) {
                locked = actor.position();
                health = actor.getHealth();
                retry = false;
                frame = tick;
                visit.expect(machine.hasLineOfSight(actor), "平台边缘看不到玩家 " + place);
            }
            if (age == RescueHook.AIM + RescueHook.FLIGHT / 2) {
                frame = tick;
                Vec3 left = machine.position().add(machine.hooks.offset(RescueHook.LEFT));
                Vec3 right = machine.position().add(machine.hooks.offset(RescueHook.RIGHT));
                visit.expect(Math.min(left.distanceTo(locked), right.distanceTo(locked)) < 0.001, "原位钩改变了锁定点");
                visit.expect(left.distanceTo(right) >= 3, "两钩挤在了同一落点");
                if (place == INTERCEPT) {
                    forecastSide = RescueHook.RIGHT;
                    Vec3 lead = right;
                    if (left.distanceTo(locked) > right.distanceTo(locked)) {
                        forecastSide = RescueHook.LEFT;
                        lead = left;
                    }
                    Vec3 walking = actor.position().subtract(locked).normalize();
                    double ahead = lead.subtract(locked).dot(walking);
                    visit.expect(ahead > 3.5 && ahead < 6.5, "副钩未预测到直行轨迹 " + ahead);
                    System.out.println("HOOK forecast side=" + forecastSide + " ahead=" + ahead);
                }
            }
            if (age == RescueHook.AIM + 5 && place == SIDESTEP) {
                view(15, StationLayout.RISE, 1, 0, 4, 3);
            }
            if (age > RescueHook.AIM && age < RescueHook.STRIKE) {
                if (actor.getHealth() != health) {
                    retry = true;
                }
            }
            if (age == RescueHook.STRIKE) {
                strafe = false;
                impact();
            }
            if (age == RescueHook.STRIKE + 6) {
                frame = tick;
            }
            if (age > RescueHook.STRIKE && age <= LANDED && !retry && place >= GROUND) {
                checkHold(age - RescueHook.STRIKE);
            }
            if (age == LANDED) {
                landed(tick);
            }
        }

        /** 高层检查从边缘自然跌落，下层横移试验从瞄准前就保持普通步速 */
        private void stand() {
            attempts = attempts + 1;
            actor.setHealth(20);
            behind = place == INTERCEPT;
            strafe = behind;
            if (filming && (place == 0 || place == GROUND || place == INTERCEPT)) {
                visit.command("tick rate 7");
                clip = 12 + attempts;
            }
            if (place >= GROUND) {
                if (place == INTERCEPT) {
                    view(-10, 0, -4, 0, 3, -4);
                } else {
                    view(-11, 0, 3, 0, 3, 3);
                }
            } else if (place == 0) {
                view(-15, StationLayout.RISE, -4, 0, 4, 3);
            } else if (place == 1) {
                view(5, StationLayout.RISE, StationLayout.CENTER_EDGE, 0, 4, 3);
            } else if (place == 3) {
                view(3, StationLayout.TOP, 8, 0, 4, 3);
            } else {
                view(15, StationLayout.RISE, -4, 0, 4, 3);
            }
        }

        /** 与在途弹重合时按原规则取消钩索，该处另选一轮独立复测 */
        private void impact() {
            float loss = health - actor.getHealth();
            if (machine.shots.count() > 0) {
                visit.expect(loss == 0, "弹体在空中时仍然造成了钩索伤害");
                retry = true;
            }
            if (!retry) {
                float expected = 6;
                if (place == SIDESTEP) {
                    expected = 0;
                }
                visit.expect(loss == expected, "命中时刻或拉拽伤害不符 " + place + " 实际 " + loss);
                if (place == INTERCEPT) {
                    visit.expect(machine.hooks.gripSide() == forecastSide, "原位钩抢先命中移动玩家");
                    visit.expect(actor.position().distanceTo(locked) > 3.5, "玩家没有离开原位");
                }
                if (place >= GROUND) {
                    visit.expect(machine.hooks.heldPlayer() == actor.getId(), "命中后没有抓住玩家");
                }
                System.out.println("HOOK impact site=" + place + " ticks=" + (machine.poseTicks() - RescueHook.AIM)
                        + " loss=" + loss + " at=" + locked);
            }
        }

        /** 第十刻和第二十刻各扣两点，主动挣脱或进入值班室都应立即终止后续伤害 */
        private void checkHold(int elapsed) {
            if (elapsed == 3 && place == BREAK_AWAY) {
                view(-10, 0, -4, 0, 3, 0);
            }
            if (elapsed == 3 && place == OFFICE) {
                view(0, 0, StationLayout.OFFICE_ROW, 0, 3, 0);
            }
            boolean released = place == BREAK_AWAY || place == OFFICE;
            boolean attached = elapsed < RescueHook.HOLD_TICKS && (!released || elapsed <= 3);
            visit.expect((machine.hooks.heldPlayer() == actor.getId()) == attached, "钢缆没有按时松开 " + place + " " + elapsed);
            float loss = health - actor.getHealth();
            float expected = 6;
            if (!released) {
                expected = expected + 2 * Math.min(2, elapsed / 10);
            }
            visit.expect(loss == expected, "持续伤害时刻或数值错误 " + place + " " + elapsed + " " + loss);
            if (elapsed == 10 || elapsed == 20) {
                System.out.println("HOOK damage site=" + place + " elapsed=" + elapsed + " total=" + loss
                        + " attached=" + attached);
            }
        }

        /** 检查实际高度，还要确认角色确实向机身靠近 */
        private void landed(int tick) {
            if (clip != 0) {
                System.out.println("HOOK film=" + clip + " site=" + place + " retry=" + retry);
                visit.command("tick rate 20");
                clip = 0;
            }
            if (!retry) {
                double drop = locked.y - actor.getY();
                Vec3 center = machine.position();
                double start = center.subtract(locked).horizontalDistance();
                double end = center.subtract(actor.position()).horizontalDistance();
                if (place == SIDESTEP) {
                    visit.expect(Math.abs(drop) < 0.1, "已经横移躲开却被拉下高台");
                } else if (place < SIDESTEP) {
                    visit.expect(drop >= StationLayout.RISE - 0.1, "角色卡在上层 " + place + " 高差 " + drop);
                    visit.expect(start - end > 0.8, "钩索未将角色拉过边缘 " + place);
                }
                System.out.println("HOOK landed site=" + place + " drop=" + drop + " inward=" + (start - end));
                place = place + 1;
                frame = tick;
            }
            if (place == PLACES || attempts >= LIMIT) {
                visit.expect(place == PLACES, "没有完成全部站位的拉拽、横移和持续伤害检查");
                done = true;
            }
        }
    }
}
