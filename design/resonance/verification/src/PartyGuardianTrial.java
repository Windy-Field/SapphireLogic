package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 钟庭和锻场共用真实玩家进出、两条连接的血条与结算检查，各自走原来的伤害入口 */
final class PartyGuardianTrial implements TrialPlan {
    private static final int LIMIT = 1400;
    private static final int SETTLE = 12;
    private final FieldVisit visit;
    private final ArenaKind kind;
    private final boolean crowded;
    private Battle battle;

    /** 测试始终从自然建筑开始，不手动召唤守卫 */
    PartyGuardianTrial(MinecraftServer server, ArenaKind kind) {
        this(server, kind, false);
    }

    /** 四人场景只给钟庭增加两名队友，观察者仍用创造和旁观模式 */
    PartyGuardianTrial(MinecraftServer server, ArenaKind kind, boolean crowded) {
        visit = new FieldVisit(server, false);
        this.kind = kind;
        this.crowded = crowded;
    }

    /** 不依赖主客户端的画面，读取每名测试玩家自己的血条消息 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 按建筑的实际方向定位场地，完成后断开所有测试连接 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            SiteSearch sites = new SiteSearch(visit.level, kind.structure.getPath());
            if (kind == ArenaKind.FORGE) {
                battle = new Forge(visit, sites, sites.forge(false));
            } else {
                battle = new Clock(visit, sites, sites.find(0, 0), crowded);
            }
        }
        if (tick >= 115) {
            battle.inspect(tick);
            if (battle.done) {
                battle.first.close();
                battle.second.close();
                battle.viewer.close();
                return visit.report();
            }
        }
        if (tick > LIMIT) {
            throw new IllegalStateException("多人守卫试验超时 " + kind);
        }
        return false;
    }

    /** 进场、中途改旁观、重新参战和结算的时序对两个守卫相同 */
    private abstract static class Battle extends Expedition {
        private static final int ATTACK_START = 36;
        final ArenaKind kind;
        final BlockPos center;
        ArenaGuardian boss;
        TrialPlayer first;
        TrialPlayer second;
        TrialPlayer viewer;
        private int began;
        private int killed;
        private boolean done;

        /** 站位按守卫所在的实际层高计算 */
        Battle(FieldVisit visit, SiteSearch search, ChunkPos pos, int depth, ArenaKind kind) {
            super(visit, search, pos, depth);
            this.kind = kind;
            int floor = kind.floorIndex(bounds.getYSpan());
            center = new BlockPos(origin.getX(), bounds.minY() + floor, origin.getZ());
            view(0, 4, 14, 0, 3, 0);
        }

        /** 首次唤醒使用本场地允许的方式 */
        abstract void wake();

        /** 依照各自的冷却和上限结算每次命中 */
        abstract void attack(int elapsed);

        /** 一人临时切成旁观不应暂停队友的战斗，回来后要同步最新的血量 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                var found = visit.level.getEntitiesOfClass(ArenaGuardian.class, room());
                if (found.size() == 1 && found.getFirst().binding().official()) {
                    start(found.getFirst(), tick);
                }
                return;
            }
            first.receive();
            second.receive();
            viewer.receive();
            if (killed > 0) {
                if (tick - killed >= SETTLE) {
                    finish();
                }
                return;
            }
            int age = tick - began;
            if (age == 10 || age == 32) {
                checkBars(true);
            }
            if (age == 12) {
                second.actor.setGameMode(GameType.SPECTATOR);
            }
            if (age == 19) {
                checkBars(false);
                visit.expect(boss.phase() != Phase.SLEEP, "单人切换模式使整场战斗停止");
            }
            if (age == 22) {
                second.actor.setGameMode(GameType.SURVIVAL);
            }
            if (age >= ATTACK_START) {
                // 先读落锤实际扣掉的生命，记录后再恢复，避免把伤害抹掉
                attack(age - ATTACK_START);
                first.actor.setHealth(20);
                second.actor.setHealth(20);
                if (!boss.isAlive()) {
                    killed = tick;
                }
            }
        }

        /** 放两名队友和一名更近的创造观察者，本机始终旁观 */
        private void start(ArenaGuardian guardian, int tick) {
            boss = guardian;
            began = tick;
            first = new TrialPlayer(visit.level, "ArenaAda", GameType.SURVIVAL, center.east(7));
            second = new TrialPlayer(visit.level, "ArenaBo", GameType.SURVIVAL, center.west(7));
            viewer = new TrialPlayer(visit.level, "ArenaCam", GameType.CREATIVE, center.south(4));
            wake();
            System.out.println("PARTY " + kind + " joined " + boss.getUUID());
        }

        /** 验证消息发给对应连接，不能只看服务器中有没有玩家对象 */
        private void checkBars(boolean together) {
            var id = boss.getUUID();
            visit.expect(first.sees(id) && second.sees(id) == together, "血条成员不一致 " + kind);
            visit.expect(!viewer.sees(id), "创造观察者占用战斗名单");
            if (together) {
                visit.expect(first.health(id) == second.health(id), "同场血条数值不同");
            }
        }

        /** 结算后的队友各自得到进度，一次结局只保留原来的名额 */
        private void finish() {
            String advancement = kind.guardian.getPath();
            visit.expect(first.achieved(advancement) && second.achieved(advancement), "队友缺少进度 " + kind);
            visit.expect(!viewer.achieved(advancement), "观察者误领奖励");
            visit.checkProgress(advancement, false);
            visit.expect(!first.sees(boss.getUUID()) && !second.sees(boss.getUUID()), "战后血条残留");
            System.out.println("PARTY " + kind + " rewards=2 observers=0 bars cleared");
            done = true;
        }
    }

    /** 正常触电结算走同一名骑士自己的冷却，两人不能在同刻结算两份 */
    private static final class Forge extends Battle {
        /** 地下线路增加的层数从实际模板读取 */
        Forge(FieldVisit visit, SiteSearch sites, ChunkPos pos) {
            super(visit, sites, pos, sites.forgeDepth(pos), ArenaKind.FORGE);
        }

        /** 蓝晶放电可以唤醒铜甲骑士，普通近战不能 */
        @Override
        void wake() {
            visit.expect(boss instanceof CopperKnight, "建筑守卫类型不对");
            visit.expect(!boss.hurtServer(visit.level, first.actor.damageSources().playerAttack(first.actor), 500),
                    "普通攻击破坏了铜甲");
            shock();
        }

        /** 两位队友共享电击间隔 */
        @Override
        void attack(int elapsed) {
            if (elapsed % 12 == 0) {
                shock();
            }
        }

        /** 连续两次调用电流入口，观察最终扣血 */
        private void shock() {
            float before = boss.getHealth();
            WireShock.discharge(visit.level, boss, WireShock.BASE_DAMAGE);
            WireShock.discharge(visit.level, boss, WireShock.BASE_DAMAGE);
            visit.expect(before - boss.getHealth() == 3, "骑士同刻重复扣血或未触电 " + before);
        }
    }

    /** 两人都能在一秒内打出大于十五点的近战伤害，半血后检查双倍援兵 */
    private static final class Clock extends Battle {
        private static final int CROWD = 4;
        private final TrialPlayer[] fighters;
        private final int[] strikes;
        private int soldiers;
        private int rounds;
        private boolean counted;

        /** 钟庭主模板的地基高度固定 */
        Clock(FieldVisit visit, SiteSearch sites, ChunkPos pos, boolean crowded) {
            super(visit, sites, pos, 1, ArenaKind.CLOCK);
            int count = 2;
            if (crowded) {
                count = CROWD;
            }
            fighters = new TrialPlayer[count];
            strikes = new int[count];
        }

        /** 由第一位玩家持紫晶唤醒，第二位可以直接加入 */
        @Override
        void wake() {
            visit.expect(boss instanceof PendulumColossus, "钟庭守卫类型不对");
            fighters[0] = first;
            fighters[1] = second;
            if (fighters.length == CROWD) {
                fighters[2] = new TrialPlayer(visit.level, "ClockChen", GameType.SURVIVAL, center.north(7));
                fighters[3] = new TrialPlayer(visit.level, "ClockDee", GameType.SURVIVAL, center.south(7));
            }
            first.stand(center.east(4));
            first.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            first.actor.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
            first.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        /** 两位玩家间隔十二刻各打一次，保留原版无敌时间，并覆盖旧的二十刻上限 */
        @Override
        void attack(int elapsed) {
            if (elapsed == 0) {
                first.stand(center.east(4));
                second.stand(center.west(4));
                hit(first, 60);
            }
            if (elapsed == 12) {
                hit(second, 42);
                visit.expect(boss.getHealth() == 98, "重击仍被旧的近战上限截断");
            }
            if (elapsed > 12 && boss.phase() == Phase.CHARGE && !counted) {
                checkWave();
                counted = true;
            }
            if (counted && boss.phase() == Phase.OPEN) {
                counted = false;
                checkStrike();
                if (rounds == fighters.length) {
                    finishClock();
                    return;
                }
            }
            for (int index = 2; index < fighters.length; index = index + 1) {
                fighters[index].receive();
                fighters[index].actor.setHealth(20);
            }
        }

        /** 两人和四人的一波都只能是八、十或十二只。记录后移走援兵，避免电叉干扰落锤读数 */
        private void checkWave() {
            int current = 0;
            var group = visit.level.getEntitiesOfClass(ClockworkSoldier.class, room());
            for (ClockworkSoldier soldier : group) {
                if (soldier.serves((PendulumColossus) boss) && soldier.isAlive()) {
                    current = current + 1;
                    soldier.discard();
                }
            }
            if (current > 0) {
                visit.expect(current == 8 || current == 10 || current == 12, "多人援兵数量异常 " + current);
                soldiers = soldiers + current;
                System.out.println("PARTY CLOCK players=" + fighters.length + " melee=60+42 soldiers=" + current);
            }
        }

        /** 每人站在不同方向，核对这一锤实际打中的人数和每次十一点的原伤害 */
        private void checkStrike() {
            int hits = 0;
            for (int index = 0; index < fighters.length; index = index + 1) {
                float health = fighters[index].actor.getHealth();
                if (health == 9) {
                    hits = hits + 1;
                    strikes[index] = strikes[index] + 1;
                } else {
                    visit.expect(health == 20, "落锤造成了意外的扣血 " + health);
                }
            }
            rounds = rounds + 1;
            visit.expect(hits == Math.min(3, fighters.length), "实际落锤目标数错误 " + hits);
            System.out.println("PARTY CLOCK hammer round=" + rounds + " hits=" + hits);
        }

        /** 四人挑战四轮，每人恰好被点名三次。额外两人离场后才进行最后一击 */
        private void finishClock() {
            visit.expect(soldiers > 0, "多人场没有召来发条兵");
            for (int index = 0; index < fighters.length; index = index + 1) {
                visit.expect(strikes[index] == Math.min(3, fighters.length), "落锤轮换不均 " + strikes[index]);
                if (index >= 2) {
                    fighters[index].close();
                }
            }
            hit(first, boss.getHealth());
        }

        /** 使用正常近战来源，检查服务端实际扣血数 */
        private void hit(TrialPlayer member, float amount) {
            var source = member.actor.damageSources().playerAttack(member.actor);
            float before = boss.getHealth();
            boss.hurtServer(visit.level, source, amount);
            visit.expect(before - boss.getHealth() == amount, "巨像近战伤害不符 " + amount);
        }
    }
}
