package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.tools.machine.TapeCode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** 同一座自然站台上，两名队友协作，另有创造玩家和旁观者，完整走完十八轮 */
final class PartyStationTrial implements TrialPlan {
    private static final int LIMIT = 9300;
    private static final int SETTLE_TICKS = 12;
    private final boolean rescue;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private Crew crew;

    /** 使用原生世界生成与测试服自己的玩家列表 */
    PartyStationTrial(MinecraftServer server, boolean rescue) {
        this.rescue = rescue;
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 每条连接单独记录血条与奖励，画面只用来加载场地 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 本机在三名测试玩家登录前切换至旁观，让守卫只跟踪场内队友 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            var sites = new SiteSearch(visit.level, "last_station");
            crew = new Crew(visit, sites, sites.find(0, 0));
        }
        if (tick >= 105) {
            crew.inspect(tick);
            if (crew.finished || tick > LIMIT) {
                visit.expect(crew.finished, "多人报务试验未能结束");
                crew.leave();
                return visit.report();
            }
        }
        return false;
    }

    /** 用真实按钮和血量触发转场，不直接改动守卫或场地状态 */
    private final class Crew extends Expedition {
        private final StationLayout deck;
        private Listener boss;
        private TrialPlayer first;
        private TrialPlayer second;
        private TrialPlayer viewer;
        private TrialPlayer away;
        private long firstLaunch = -1;
        private boolean mixed;
        private boolean respawned;
        private boolean checkedHook;
        private boolean started;
        private boolean finished;
        private int hits;
        private int settled;
        private int replied;
        private int lateSalvos;
        private int finalLaunch;
        private int observerReturnedAt;
        private UUID returning;

        /** 从入口上方看完整场地，所有站位都和模板一起旋转 */
        Crew(FieldVisit visit, SiteSearch sites, ChunkPos start) {
            super(visit, sites, start, 3);
            deck = new StationLayout(origin, turn);
            view(0, 10, 18, 0, 3, 0);
        }

        /** 先检查加入、离开与重连，之后轮换负责操作按钮和近战的玩家 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                join();
                return;
            }
            first.receive();
            second.receive();
            viewer.receive();
            if (settled > 0) {
                checkResult(tick);
                return;
            }
            // 测试玩家没有真人操作食物，保持存活以隔离长流程中的饥饿和重复爆炸
            if (!first.actor.isAlive() || !second.actor.isRemoved() && !second.actor.isAlive()) {
                throw new IllegalStateException("参战者在结算前死亡，需检查站位和伤害");
            }
            if (finalLaunch > 0 && tick == finalLaunch + ListenerVolley.FLIGHT) {
                checkExplosion(tick);
            }
            first.actor.setHealth(20);
            if (!second.actor.isRemoved()) {
                second.actor.setHealth(20);
            }
            checkSalvo();
            Phase phase = boss.phase();
            int age = boss.poseTicks();
            if (phase == Phase.WAKE && age == 10) {
                visit.expect(first.sees(boss.getUUID()), "开战者没有收到血条");
                visit.expect(!second.sees(boss.getUUID()), "场外队友提前收到血条");
                visit.expect(!viewer.sees(boss.getUUID()), "混合模式下创造观察者抢占了战斗名单");
                second.stand(deck.at(10, 6));
            }
            if (phase == Phase.CALL && !mixed) {
                firstCall();
            } else if (phase == Phase.DODGE && !checkedHook) {
                interruptHook(age);
            } else if (phase == Phase.CALL && checkedHook && age == 20) {
                if (hits % 2 == 0) {
                    send(first, boss.question());
                } else {
                    send(second, boss.question());
                }
            } else if (phase == Phase.OPEN) {
                fight(age);
            } else if (phase == Phase.DISTRESS && replied == 0) {
                emergency(tick, age);
            } else if (phase == Phase.REPLY && replied > 0) {
                visit.expect(tick - replied >= StationSignal.FRAME, "没有等到完整的八拍回信");
                visit.expect(boss.binding().session().rescued(), "未登记接回结局");
                visit.expect(boss.isAlive(), "接回后守卫消失");
                settled = tick;
            } else if (replied > 0 && tick - replied > StationSignal.FRAME * 2) {
                throw new IllegalStateException("完整回信未被报务员接收");
            }
        }

        /** 按发射时刻核对两人齐射。固定弹仍按单人阶段抽取，不能跟着人数一起翻倍 */
        private void checkSalvo() {
            int count = boss.shots.count();
            if (boss.phase() == Phase.DISTRESS || count == 0 || boss.shots.start() != visit.level.getGameTime()) {
                return;
            }
            if (!deck.onFoot(first.actor) || !deck.onFoot(second.actor) || second.actor.isRemoved()) {
                return;
            }
            visit.expect(boss.shots.tracking(0) && boss.shots.tracking(3), "两人齐射缺少第二对导弹");
            if (boss.completedRounds() < Listener.ROUNDS / 2) {
                visit.expect(count >= 4 && count <= 5 && boss.shots.strength() == 8, "双人前期齐射数量或威力异常");
            } else {
                visit.expect(count >= 5 && count <= 7 && boss.shots.strength() == 12, "双人后期齐射数量或威力异常");
                lateSalvos = lateSalvos + 1;
            }
        }

        /** 创造玩家站得最近，第二位参战者稍后进场 */
        private void join() {
            var residents = visit.level.getEntitiesOfClass(Listener.class, room());
            if (residents.size() != 1 || !residents.getFirst().binding().official()) {
                return;
            }
            boss = residents.getFirst();
            first = new TrialPlayer(visit.level, "SapphireAda", GameType.SURVIVAL, deck.at(-6, 5));
            second = new TrialPlayer(visit.level, "SapphireBo", GameType.ADVENTURE, deck.at(34, 0));
            viewer = new TrialPlayer(visit.level, "SapphireCam", GameType.CREATIVE, deck.at(0, 4));
            System.out.println("PARTY station joined " + boss.getUUID());
        }

        /** 两轮齐射期间改变名单，再在同一刻按两座报台，检查冲突判定 */
        private void firstCall() {
            if (boss.shots.count() == 0) {
                return;
            }
            if (firstLaunch < 0) {
                firstLaunch = boss.shots.start();
                visit.expect(second.sees(boss.getUUID()), "中途加入没有收到血条");
                away = first;
                if (boss.shots.target(0).equals(second.actor.blockPosition())) {
                    away = second;
                }
                visit.expect(boss.shots.target(0).equals(away.actor.blockPosition()), "首轮未锁定生存或冒险玩家");
                away.stand(deck.at(36, 2));
                return;
            }
            if (boss.shots.start() == firstLaunch) {
                long age = visit.level.getGameTime() - firstLaunch;
                if (age == 5) {
                    visit.expect(!away.sees(boss.getUUID()), "离场后血条未关闭");
                    visit.expect(!boss.shots.tracking(0), "原目标离场后继续追踪");
                    if (away == first) {
                        first.stand(deck.at(-6, 5));
                    } else {
                        second.stand(deck.at(10, 6));
                    }
                }
                return;
            }
            TrialPlayer next = second;
            if (away == second) {
                next = first;
            }
            if (!respawned) {
                visit.expect(boss.shots.target(0).equals(next.actor.blockPosition()), "进出场后齐射没有轮到另一人");
                visit.expect(away.sees(boss.getUUID()), "回场后血条未恢复");
                visit.expect(boss.shots.tracking(0), "重生前首弹未锁定玩家");
                next.respawn();
                respawned = true;
                return;
            }
            if (visit.level.getGameTime() - boss.shots.start() < 4) {
                return;
            }
            visit.expect(!boss.shots.tracking(0), "重生后的同编号玩家继承了旧导弹的追踪");
            visit.expect(next.sees(boss.getUUID()), "重生后没有重新收到血条");
            send(first, StationSignal.D);
            send(second, StationSignal.U);
            mixed = true;
            System.out.println("PARTY rotated targets and sent D + U together");
        }

        /** 两次实测分别让目标断线重连和原地重生，新角色都不能接走飞行中的钩爪 */
        private void interruptHook(int age) {
            if (age == 4) {
                visit.expect(mixed && boss.completedRounds() == 0, "两人混发却完成了一轮");
                first.stand(deck.at(0, StationLayout.OFFICE_ROW));
                second.stand(deck.at(0, 11));
            }
            if (age == RescueHook.AIM + 1) {
                Vec3 expected = second.actor.position().subtract(boss.position());
                double left = expected.distanceTo(boss.hooks.offset(RescueHook.LEFT));
                double right = expected.distanceTo(boss.hooks.offset(RescueHook.RIGHT));
                visit.expect(Math.min(left, right) < 0.01, "钩爪被不参战玩家引走");
                if (rescue) {
                    second.respawn();
                } else {
                    returning = second.actor.getUUID();
                    second.close();
                }
            }
            if (!rescue && age == RescueHook.AIM + 6) {
                second = new TrialPlayer(visit.level, "SapphireBo", returning, GameType.ADVENTURE, deck.at(0, 11));
            }
            if (age == RescueHook.STRIKE + 1) {
                visit.expect(boss.hooks.heldPlayer() < 0, "新角色被旧钩抓住");
                visit.expect(second.sees(boss.getUUID()), "新角色没有恢复血条");
                checkedHook = true;
                System.out.println("PARTY hook cleared after player replacement, respawn=" + rescue);
            }
        }

        /** 队友在各自报台走正常方块交互通道 */
        private void send(TrialPlayer member, StationSignal signal) {
            int column = StationLayout.column(signal);
            int inner = column - Integer.signum(column);
            if (column == 0) {
                inner = 1;
            }
            member.stand(deck.upper(inner, StationLayout.buttonRow(signal) + 1));
            BlockPos pos = deck.button(signal);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            member.actor.gameMode.useItemOn(member.actor, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            visit.expect(visit.level.getBlockState(pos).getValue(BlockStateProperties.POWERED), "按钮没有按下 " + signal);
        }

        /** 第一轮两人分别打七点和八点，其余轮轮换重击，团队不能突破每轮上限 */
        private void fight(int age) {
            if (age == 1) {
                int east = Integer.signum(deck.east(boss.blockPosition()));
                if (east == 0) {
                    first.stand(deck.upper(-1, StationLayout.CENTER_EDGE));
                    second.stand(deck.upper(1, StationLayout.CENTER_EDGE));
                } else {
                    first.stand(deck.upper(east * 15, StationLayout.BERTH_ROW - 1));
                    second.stand(deck.upper(east * 15, StationLayout.BERTH_ROW + 1));
                }
                if (!started) {
                    started = true;
                    server.tickRateManager().requestGameToSprint(6000);
                }
            }
            if (age == 28 && hits == 0) {
                strike(first, 7, 7);
                visit.expect(boss.remainingDamage() == 8, "队友没有共用伤害预算");
                return;
            }
            if (age == 48) {
                TrialPlayer member = first;
                if (hits % 2 == 0) {
                    member = second;
                }
                float expected = Listener.ROUND_DAMAGE;
                if (hits == 0) {
                    expected = 8;
                }
                strike(member, 200, expected);
                hits = hits + 1;
                visit.expect(boss.completedRounds() == hits, "团队轮数不一致 " + hits);
                if (hits < Listener.ROUNDS) {
                    strike(first, 200, 0);
                }
            }
        }

        /** 使用真实玩家伤害源，保留原版无敌时间和近战距离检查 */
        private void strike(TrialPlayer member, float damage, float expected) {
            float before = boss.getHealth();
            var source = member.actor.damageSources().playerAttack(member.actor);
            boss.hurtServer(visit.level, source, damage);
            float loss = before - boss.getHealth();
            if (loss != expected) {
                throw new IllegalStateException("团队伤害异常，目标 " + expected + " 实际 " + loss
                        + " 玩家 " + member.actor.position() + " 守卫 " + boss.position());
            }
        }

        /** 求救时原观察者转为生存参与一波齐射，检查三对导弹和未翻倍的固定弹 */
        private void emergency(int tick, int age) {
            if (age == 1) {
                viewer.actor.setGameMode(GameType.SURVIVAL);
                first.stand(deck.at(-8, 4));
                second.stand(deck.at(8, 4));
                viewer.stand(deck.at(0, 11));
            }
            if (observerReturnedAt > 0) {
                if (tick >= observerReturnedAt + 5) {
                    visit.expect(!viewer.sees(boss.getUUID()), "恢复创造模式后仍持有队伍血条");
                    ending(tick);
                }
                return;
            }
            viewer.actor.setHealth(20);
            if (age > 1 && finalLaunch == 0 && boss.shots.count() > 0 && boss.shots.start() == visit.level.getGameTime()) {
                finalLaunch = tick;
                int count = boss.shots.count();
                visit.expect(viewer.sees(boss.getUUID()), "求救时加入的人没有收到红色血条");
                visit.expect(count >= 7 && count <= 9 && boss.shots.strength() == 12, "三人求救齐射数量或威力异常");
                for (int index = 0; index < count; index = index + 1) {
                    visit.expect(boss.shots.tracking(index) == (index < 6), "求救追踪弹数量错误");
                }
                System.out.println("PARTY SOS players=3 guided=6 total=" + count);
            }
        }

        /** 故意站在爆心，检查落点增加后每人的基础伤害仍为十二点 */
        private void checkExplosion(int tick) {
            for (TrialPlayer player : List.of(first, second, viewer)) {
                float loss = 20 - player.actor.getHealth();
                visit.expect(loss == 12, "求救齐射实际扣血异常 " + loss);
            }
            viewer.actor.setGameMode(GameType.CREATIVE);
            observerReturnedAt = tick;
        }

        /** 两条路线都要先确认团队确实击穿了十八层装甲 */
        private void ending(int tick) {
            visit.expect(hits == Listener.ROUNDS && boss.getHealth() == Listener.SOS_HEALTH, "求救阶段血量异常");
            var id = boss.getUUID();
            visit.expect(first.sees(id) && second.sees(id) && first.health(id) == second.health(id), "求救血条不同步");
            if (rescue) {
                answer();
                replied = tick;
                return;
            }
            boss.hurtServer(visit.level, first.actor.damageSources().magic(), 250);
            visit.expect(!boss.isAlive(), "求救阶段无法正常结算");
            settled = tick;
        }

        /** 一人补孔发出回信，另一人留在站台。纸带进度属于操作员，守卫进度属于两人 */
        private void answer() {
            int row = StationLayout.OFFICE_ROW;
            first.stand(deck.at(-1, row + 1));
            var chest = (ChestBlockEntity) visit.level.getBlockEntity(deck.at(2, row));
            var reader = (ReaderEntity) visit.level.getBlockEntity(deck.at(-2, row));
            for (int slot = 0; slot < chest.getContainerSize(); slot = slot + 1) {
                if (chest.getItem(slot).is(ReaderModule.STRIP)) {
                    reader.setItem(0, chest.removeItem(slot, 1));
                    break;
                }
            }
            first.actor.openMenu(reader);
            var menu = (ReaderMenu) first.actor.containerMenu;
            visit.expect(menu.code() == 0b10111100, "名册箱的 A 纸带不正确");
            visit.expect(menu.clickMenuButton(first.actor, TapeCode.LENGTH - 1), "操作员不能补第八孔");
            visit.expect(menu.code() == StationSignal.R.pattern(), "补孔后没有得到 R 纸带");
            visit.expect(menu.clickMenuButton(first.actor, ReaderMenu.PLAY), "读带机没有发出回信");
            first.actor.closeContainer();
            visit.expect(first.achieved("eight_beats") && !second.achieved("eight_beats"), "个人纸带进度串给队友");
        }

        /** 同一次结算两名队友各得进度，创造和旁观者没有混领奖励 */
        private void checkResult(int tick) {
            if (tick - settled < SETTLE_TICKS) {
                return;
            }
            visit.expect(lateSalvos > 0, "未覆盖双人后期齐射");
            visit.expect(first.achieved("listener") && second.achieved("listener"), "队友缺少结算进度");
            visit.expect(!viewer.achieved("listener"), "创造观察者拿了进度");
            visit.checkProgress("listener", false);
            visit.expect(!first.sees(boss.getUUID()) && !second.sees(boss.getUUID()), "退场后血条没有清理");
            System.out.println("PARTY station survivors=2 observers=0 rounds=" + hits + " rescued=" + rescue);
            finished = true;
        }

        /** 关闭测试连接，不改动用户世界 */
        private void leave() {
            first.close();
            second.close();
            viewer.close();
        }
    }
}
