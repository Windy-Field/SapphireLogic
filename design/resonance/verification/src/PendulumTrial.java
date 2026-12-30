package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.machine.TapeCode;
import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.resonance.content.creature.ColossusEffects;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import net.minecraft.core.Direction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 从新世界定位钟庭，在自然生成的钟盘上分开验收回击线路、三种攻击、生命值与战利品 */
final class PendulumTrial implements TrialPlan {
    private static final boolean RECORD = Boolean.getBoolean("court.film");
    private static final int FILM_RATE = 5;
    private static final int LOADING_CHECK = 76;
    private static final int MAX_LOADING_TICKS = 400;
    private static final int[] SHOTS = {104, 144, 186, 199, 211, 217, 229, 244, 259, 276, 295, 318, 334, 363,
            381, 412, 443, 467, 487, 498, 502, 510, 523, 531, 584};
    private final FieldVisit visit;
    private final boolean testImpact;
    private boolean measured;
    private volatile Arena arena;
    private volatile int loadingTicks;
    private boolean ready;

    /** 通过原版定位进入建筑，不直接召唤守卫 */
    PendulumTrial(MinecraftServer server, boolean testImpact) {
        visit = new FieldVisit(server, false);
        this.testImpact = testImpact;
    }

    /** 上弦和第三拍分别留出固定机位，录制时按客户端的实际渲染时间取样 */
    @Override
    public int film(int frame) {
        int tick = frame - loadingTicks;
        if (tick >= 181 && tick <= 224) {
            return 1;
        }
        if (tick >= 271 && tick <= 341) {
            return 2;
        }
        if (arena != null && arena.killed > 0 && tick > arena.killed && tick < arena.killed + 51) {
            return 3;
        }
        return 0;
    }

    /** 分别拍下三个攻击阶段和回击的实际画面 */
    @Override
    public int photo(int frame, int previous) {
        int tick = frame - loadingTicks;
        if (!measured && tick >= 60) {
            new HammerChecks().measure();
            measured = true;
        }
        if (arena != null && arena.jump) {
            Minecraft.getInstance().player.jumpFromGround();
            arena.jump = false;
        }
        if (RECORD) {
            return 0;
        }
        if (arena != null && arena.killed > 0) {
            int age = tick - arena.killed;
            boolean capture = CourtTrial.REEL || age == 8 || age == 26 || age == 45;
            if (capture && tick > previous && age > 0 && age < ColossusEffects.INSTANCE.defeatTicks) {
                return tick;
            }
        }
        if (CourtTrial.REEL && tick >= 180 && tick <= 341 && tick > previous) {
            return tick;
        }
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 5 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 只使用地图上定位到的建筑，测试不召唤替代实体 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            visit.command("time of sapphirelogic:resonance set 3400");
            SiteSearch search = new SiteSearch(visit.level, "clock_court");
            arena = new Arena(visit, search, search.find(0, 0), testImpact);
            arena.view(22, 34, 51, 0, 14, -3);
        }
        if (arena == null) {
            return false;
        }
        // 传送后实体可能已经能被查询，但所在区块还没开始运行，不能把加载计入攻击拍长
        if (!ready && tick >= LOADING_CHECK) {
            if (!arena.simulating()) {
                loadingTicks = loadingTicks + 1;
                if (loadingTicks > MAX_LOADING_TICKS) {
                    throw new IllegalStateException("钟盘中心的区块没有开始模拟实体");
                }
                return false;
            }
            ready = true;
            System.out.println("CLOCK READY worldTick=" + tick + " loadingTicks=" + loadingTicks);
        }
        int elapsed = tick - loadingTicks;
        arena.inspect(elapsed);
        if (RECORD && !testImpact) {
            camera(elapsed);
        }
        if (arena.finished) {
            return visit.report();
        }
        if (elapsed > 1500) {
            visit.expect(false, "未按时进入最后的战斗阶段");
            return visit.report();
        }
        return false;
    }

    /** 只在拍摄副本里减慢游戏时钟，让每个游戏刻能留下多张手臂姿势 */
    private void camera(int tick) {
        if (tick == 176 || arena.killed > 0 && tick == arena.killed) {
            visit.command("tick rate " + FILM_RATE);
        }
        if (tick == 178) {
            // 镜头越过入口两侧的告示牌，让锤头和脚下的地砖完整入画
            arena.view(-2, 3, 17, 0, 9, 0);
        }
        if (tick == 235) {
            arena.view(7, 4, 16, 0, 9, -1);
        }
        if (tick == 343 || arena.finished) {
            visit.command("tick rate 20");
        }
    }

    /** 计时从实际换拍开始，首个世界刻的先后顺序不影响整场测量 */
    private static final class Arena extends Expedition {
        private final ClockChecks checks;
        private final ClockProbe[] stations = new ClockProbe[4];
        private final boolean testImpact;
        private PendulumColossus boss;
        private ClockProbe active;
        private Phase previous;
        private int entered;
        private int measure;
        private int period;
        private volatile int killed;
        private int exit;
        private int lastSide = -1;
        private float beforeReturn;
        private List<ClockworkSoldier> soldiers = List.of();
        private boolean finished;
        private volatile boolean jump;

        /** 四套写入台和正门都要跟随原版拼图的旋转 */
        Arena(FieldVisit visit, SiteSearch search, ChunkPos position, boolean testImpact) {
            super(visit, search, position, 1);
            this.testImpact = testImpact;
            checks = new ClockChecks(this);
            for (Rotation rotation : Rotation.values()) {
                stations[rotation.ordinal()] = new ClockProbe(this, rotation);
            }
        }

        /** 只检查原版区块调度，后续仍独立核对守卫数量、身份和落点 */
        private boolean simulating() {
            var center = at(0, 2, 0);
            long chunk = ChunkPos.pack(center);
            return visit.level.areEntitiesLoaded(chunk) && visit.level.isPositionEntityTicking(center);
        }

        /** 先核对场地，之后一轮只验证存储电路，另一轮专门测生存伤害 */
        @Override
        void inspect(int tick) {
            if (tick == 110) {
                var bosses = visit.level.getEntitiesOfClass(PendulumColossus.class, room());
                visit.expect(bosses.size() == 1, "每座钟庭应有一尊巨像 " + bosses.size());
                if (bosses.isEmpty()) {
                    finished = true;
                    return;
                }
                boss = bosses.getFirst();
                visit.expect(boss.blockPosition().equals(at(0, 2, 0)), "巨像偏离钟盘中心 " + boss.position());
                defenses();
                for (ClockProbe station : stations) {
                    station.check();
                }
                view(0, 5, 19, 0, 14, -1);
            }
            if (boss == null) {
                return;
            }
            if (tick < 205) {
                awaken(tick);
                return;
            }
            if (killed != 0) {
                if (tick == killed + 20) {
                    dismissed();
                    visit.expect(!boss.isRemoved() && boss.phase() == Phase.DEFEAT, "停摆动画提前结束");
                }
                if (tick >= killed + ColossusEffects.INSTANCE.defeatTicks + 5) {
                    visit.expect(boss.isRemoved(), "击败后仍然存在巨像");
                    drops();
                    finished = true;
                }
                return;
            }
            if (exit != 0) {
                reset(tick);
                return;
            }
            if (previous != boss.phase()) {
                change(tick);
            }
            int age = tick - entered;
            checks.display(previous, measure, stroke(), age);
            if (testImpact) {
                impacts(tick, age);
            } else {
                circuits(tick, age);
            }
        }

        /** 前三次落锤和第四拍的时长必须一致，反击成功后才增加停摆时间 */
        private void change(int tick) {
            if (previous != null && previous != Phase.WAKE) {
                int expected = period;
                if (previous == Phase.STALLED) {
                    expected = PendulumColossus.STAGGER_TICKS;
                }
                visit.expect(tick - entered == expected, previous + " 长度错误 " + (tick - entered));
            }
            entered = tick;
            previous = boss.phase();
            if (previous == Phase.CIRCUIT) {
                measure = measure + 1;
                period = boss.period();
                visit.expect(boss.savedBeat() == 0, "上一小节的存招被重复使用");
            }
            System.out.println("CLOCK " + tick + " " + previous + " bar=" + measure + " period=" + boss.period()
                    + " hp=" + boss.getHealth() + " player=" + visit.player.getHealth()
                    + " saved=" + boss.savedBeat() + " locks=" + boss.brokenLocks());
        }

        /** 核实实际碰撞箱、控制免疫和未受影响的普通效果 */
        private void defenses() {
            System.out.println("CLOCK GUARDIAN age=" + boss.tickCount + " official=" + boss.binding().official()
                    + " pending=" + boss.binding().pending());
            visit.expect(boss.binding().official(), "自然生成的巨像没有被钟庭登记");
            visit.expect(PendulumColossus.NORMAL_BEAT == 32 && PendulumColossus.FAST_BEAT == 24, "两段拍长不符");
            visit.expect(boss.healthSegments() == 4, "巨像血条应按召唤阈值分成四段");
            float width = boss.getBbWidth();
            float height = boss.getBbHeight();
            visit.expect(width > 8 && height > 13.9F, "巨像没有按比例放大 " + width + " " + height);
            visit.expect(boss.getMaxHealth() == 200 && boss.getHealth() == 200, "巨像生命值错误");
            for (var effect : List.of(MobEffects.SLOWNESS, MobEffects.LEVITATION, MobEffects.FREEZING)) {
                boolean applied = boss.addEffect(new MobEffectInstance(effect, 80, 1));
                boss.forceAddEffect(new MobEffectInstance(effect, 80, 1), null);
                visit.expect(!applied && !boss.hasEffect(effect), "巨像没有抵抗控制 " + effect);
            }
            visit.expect(!boss.canFreeze(), "巨像会被细雪冻结");
            visit.expect(boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40)), "免疫范围误伤发光效果");
            boss.removeEffect(MobEffects.GLOWING);
            System.out.println("CLOCK SCALE " + width + " x " + height + " scale=" + boss.getScale()
                    + " current=" + boss.getDimensions(boss.getPose()) + " controls checked");
        }

        /** 先试和平难度和空手，再用主手碎片触发挑战 */
        private void awaken(int tick) {
            if (tick == 150) {
                view(0, 2, 5, 0, 7, 0);
                visit.command("gamemode survival");
                checks.protection();
                useShard();
            }
            if (tick == 160) {
                check(Phase.SLEEP);
                visit.command("difficulty normal");
                visit.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                interact();
                visit.expect(!hurt(10), "休眠时受到了伤害");
            }
            if (tick == 163) {
                visit.command("gamemode creative");
                useShard();
            }
            if (tick == 169) {
                check(Phase.WAKE);
                visit.command("difficulty peaceful");
            }
            if (tick == 175) {
                check(Phase.SLEEP);
                visit.command("gamemode survival");
                visit.command("difficulty normal");
            }
            if (tick == 178 && !testImpact) {
                view(-4, 2, 17, 0, 9, 0);
            }
            if (tick == 180) {
                check(Phase.SLEEP);
                useShard();
                visit.player.getFoodData().setFoodLevel(10);
            }
            if (tick == 190) {
                check(Phase.WAKE);
                visit.expect(visit.player.getMainHandItem().is(Items.AMETHYST_SHARD), "唤醒时吞掉了碎片");
                if (testImpact) {
                    view(-5, 2, 12, 0, 9, 0);
                } else {
                    visit.command("gamemode creative");
                    visit.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
            }
        }

        /** 连续三轮分别存下第一、第二和第三拍。第四轮提前复位，验证不能凭点击白拿伤害 */
        private void circuits(int tick, int age) {
            if (previous == Phase.WAKE) {
                return;
            }
            if (previous == Phase.CIRCUIT && age == 2) {
                choose();
                if (measure <= 4) {
                    int expected = PendulumColossus.NORMAL_BEAT;
                    if (measure == 4) {
                        expected = PendulumColossus.FAST_BEAT;
                    }
                    visit.expect(period == expected, "半血换速时机错误");
                    rejectRanged();
                    melee(10, 10);
                } else {
                    close(boss.getHealth(), beforeReturn, "提前复位没有取消回击");
                    return;
                }
            }
            if (previous == Phase.CHARGE && age == 1) {
                if (measure == 1) {
                    visit.expect(squad().isEmpty(), "还没掉四分之一血就提前出兵");
                } else if (measure == 2) {
                    inspectSquad();
                } else {
                    var current = squad();
                    boolean same = current.size() == soldiers.size() && current.containsAll(soldiers);
                    visit.expect(same, "同一支援兵的成员变化 " + soldiers.size() + " -> " + current.size());
                    System.out.println("CLOCK ROSTER round=" + measure + " same=" + same + " size=" + current.size());
                    if (measure == 5) {
                        exit = tick;
                        visit.command("difficulty peaceful");
                        return;
                    }
                }
            }
            if (measure == 1) {
                checkDamageWindow(age);
            }
            if (measure == 3 && previous == Phase.OPEN && age == period - 8) {
                // 在机关回击前把本秒近战打满，回击仍应单独扣掉十八点
                melee(100, 15);
            }
            int wanted = measure;
            if (measure == 4) {
                wanted = 1;
            }
            int current = stroke();
            if (previous == Phase.CIRCUIT && age == 3 && measure >= 2) {
                view(0, 7, 20, 0, 14, -6);
            }
            if (current != 0 && age == 5) {
                marks(current);
                if (wanted == current && active != null) {
                    active.press();
                }
            }
            if (current == wanted && age == 9 && active != null) {
                visit.expect(boss.savedBeat() == wanted && active.stored(), "第 " + wanted + " 拍未写入 Q");
                if (measure == 4) {
                    active.cancel();
                    // 镜头也代表参战玩家，超过五格高差会使巨像暂停战斗
                    view(0, 6, 20, 0, 5, -5);
                } else {
                    view(0, 4, 15, 0, 9, 0);
                }
            }
            if (previous == Phase.OPEN && age == 6 && active != null) {
                marks(0);
                if (measure <= 3) {
                    visit.expect(active.stored(), "还没到回击时刻就丢失了存储值");
                    if (measure == 1) {
                        visit.expect(!active.pressed(), "检查保持时按钮仍未弹起");
                    }
                    close(boss.getHealth(), beforeReturn, "回击提前结算");
                } else {
                    visit.expect(!active.stored(), "手动复位没有清零");
                }
            }
            if (previous == Phase.STALLED && age == 5) {
                visit.expect(measure <= 3 && boss.brokenLocks() == measure, "一次反击应弹开一道铜扣");
                close(boss.getHealth(), beforeReturn - 18, "回击伤害");
                for (ClockProbe station : stations) {
                    visit.expect(!station.stored(), "反击后 Q 没有复位");
                }
                if (measure == 3) {
                    visit.expect(!hurt(40), "机关回击刷新了玩家的近战额度");
                } else {
                    melee(10, 10);
                }
            }
        }

        /** 第一刀打十点，十一刻后的重击只能补五点。等第一刀过期后只恢复十点 */
        private void checkDamageWindow(int age) {
            if (previous == Phase.CIRCUIT && age == 13) {
                melee(80, 5);
            }
            if (previous == Phase.CIRCUIT && age == 21) {
                visit.expect(!hurt(90), "十九刻时额度提前恢复");
            }
            if (previous == Phase.CIRCUIT && age == 24) {
                melee(90, 10);
                System.out.println("CLOCK LIMIT 10+5, 19 ticks blocked, next 10");
            }
        }

        /** 箭和投掷三叉戟的来源都带玩家，仍要在近战限额之前拒绝 */
        private void rejectRanged() {
            var player = visit.player;
            var arrow = new Arrow(visit.level, player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            var trident = new ThrownTrident(visit.level, player, new ItemStack(Items.TRIDENT));
            var sources = player.damageSources();
            float health = boss.getHealth();
            visit.expect(!boss.hurtServer(visit.level, sources.arrow(arrow, player), 50), "弓箭造成了伤害");
            visit.expect(!boss.hurtServer(visit.level, sources.trident(trident, player), 50), "投掷三叉戟造成了伤害");
            close(boss.getHealth(), health, "远程免疫");
        }

        /** 对照调用前后的生命值，不能只看受击动画 */
        private void melee(float amount, float expected) {
            float health = boss.getHealth();
            visit.expect(hurt(amount), "近战没有生效 " + amount);
            close(boss.getHealth(), health - expected, "近战伤害");
            beforeReturn = boss.getHealth();
        }

        /** 必须能从亮灯找到两座相对的台子，下一轮要换到另一条对角线 */
        private void choose() {
            int lit = 0;
            int chosen = -1;
            active = null;
            for (int index = 0; index < stations.length; index = index + 1) {
                if (stations[index].ready()) {
                    lit = lit + 1;
                    if (chosen < 0) {
                        chosen = index;
                        active = stations[index];
                    } else {
                        visit.expect(index == chosen + 2, "两座亮台没有落在同一条对角线上");
                    }
                }
            }
            System.out.println("CLOCK STATIONS active=" + lit + " side=" + chosen);
            visit.expect(lit == 2 && chosen != lastSide, "亮灯数量或轮换错误 " + lit);
            lastSide = chosen;
        }

        /** 左右和正反四面各三盏灯，平移或转向后仍应按相同节奏依次点亮 */
        private void marks(int expected) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int count = 0;
                var row = at(0, 1, 0).relative(direction, 6);
                for (int column = -1; column <= 1; column = column + 1) {
                    var pos = row.relative(direction.getClockWise(), column);
                    var state = visit.level.getBlockState(pos);
                    if (state.getBlock() instanceof SapphireLamp && state.getValue(BlockStateProperties.LIT)) {
                        count = count + 1;
                    }
                }
                visit.expect(count == expected, "地灯计数 " + count + " 应为 " + expected);
            }
        }

        /** 把可存储的三个阶段按落锤顺序编号 */
        private int stroke() {
            if (previous == Phase.CIRCUIT) {
                return 1;
            }
            if (previous == Phase.CHARGE) {
                return 2;
            }
            if (previous == Phase.AIM) {
                return 3;
            }
            return 0;
        }

        /** 第一轮站在放电线上再离开紫圈，第二轮跳过地波后留在紫圈里 */
        private void impacts(int tick, int age) {
            if (previous == Phase.CIRCUIT && age == 2) {
                choose();
                if (measure == 1) {
                    view(-5, 2, 5, 0, 5, 0);
                } else {
                    view(0, 2, 7, 0, 5, 0);
                }
            }
            if (previous == Phase.CHARGE && age == 3) {
                float expected = 20;
                if (measure == 1) {
                    expected = 11;
                }
                close(visit.player.getHealth(), expected, "对角放电");
                visit.player.setHealth(20);
                visit.player.damageCooldownTime = 0;
                if (measure == 1) {
                    view(0, 2, 12, 0, 5, 0);
                }
            }
            if (previous == Phase.AIM && age == 5) {
                if (measure == 1) {
                    view(0, 2, 7, 0, 5, 0);
                } else {
                    // 移动由客户端提交，服务端直接抬起玩家会被下一次位置同步覆盖
                    jump = true;
                }
            }
            if (previous == Phase.AIM && age == 10) {
                System.out.println("CLOCK JUMP y=" + (visit.player.getY() - boss.getY()));
            }
            if (previous == Phase.AIM && age == 16) {
                float expected = 20;
                if (measure == 1) {
                    expected = 13;
                }
                close(visit.player.getHealth(), expected, "地波与跳跃");
            }
            if (previous == Phase.OPEN && age == 3) {
                if (measure == 1) {
                    close(visit.player.getHealth(), 13, "离开紫圈仍被击中");
                    visit.player.setHealth(20);
                } else {
                    close(visit.player.getHealth(), 9, "定点落锤");
                    exit = tick;
                    visit.command("gamemode spectator");
                }
            }
        }

        /** 和平难度立即重置。短暂离场先重放预警，长时间无人则收起血条并恢复生命值 */
        private void reset(int tick) {
            int away = tick - exit;
            if (testImpact && away == 5) {
                visit.command("gamemode survival");
                visit.player.setHealth(20);
            }
            if (testImpact && away == 9) {
                check(Phase.WAKE);
                visit.command("gamemode spectator");
            }
            if (away == 140) {
                check(Phase.SLEEP);
                dismissed();
                visit.expect(boss.getHealth() == 200 && boss.brokenLocks() == 0, "重置后铜扣或血量错误");
                visit.command("difficulty normal");
                visit.command("gamemode survival");
                view(0, 2, 5, 0, 6, 0);
                visit.player.setHealth(20);
                useShard();
                visit.command("gamemode creative");
                lastSide = -1;
                if (testImpact) {
                    boss.setHealth(100);
                }
            }
            if (away == 185) {
                check(Phase.CIRCUIT);
                choose();
                if (active != null) {
                    active.press();
                }
            }
            if (away == 180 + boss.period() + 5) {
                visit.expect(boss.savedBeat() == 1, "重开后未存下第一拍");
                view(0, 4, 14, 0, 7, 0);
                if (!testImpact) {
                    // 用同一场地验证最后一击由机关打出时，奖励也能正常掉落
                    boss.setHealth(PendulumColossus.RETURN_DAMAGE);
                } else {
                    inspectSquad();
                }
            }
            if (away == 180 + 4 * boss.period() + 5) {
                if (testImpact) {
                    check(Phase.STALLED);
                    visit.command("gamemode survival");
                    boss.setHealth(15);
                    visit.expect(hurt(250), "正常近战无法击败巨像");
                }
                visit.expect(!boss.isAlive(), "最后一击没有击败巨像");
                killed = tick;
                view(4, 5, 16, 0, 8, 0);
                visit.command("gamemode spectator");
            }
        }

        /** 外圈士兵会沿钟盘巡逻，在整个场地核对召唤者和编号，排除野外个体 */
        private List<ClockworkSoldier> squad() {
            return visit.level.getEntitiesOfClass(ClockworkSoldier.class, room(), this::belongs);
        }

        /** 仍由原生巨像指挥的存活士兵才计入本场人数 */
        private boolean belongs(ClockworkSoldier soldier) {
            return soldier.isAlive() && soldier.serves(boss);
        }

        /** 核对首波的实际出兵位置，士兵不能站在写入台上或误伤巨像 */
        private void inspectSquad() {
            soldiers = squad();
            visit.expect(soldiers.size() >= 4 && soldiers.size() <= 6, "发条兵数量错误 " + soldiers.size());
            for (ClockworkSoldier soldier : soldiers) {
                double distance = soldier.distanceTo(boss);
                visit.expect(Math.abs(distance - 16) < 1, "发条兵没有从外圈刻线出现 " + soldier.position());
                visit.expect(!soldier.canAttack(boss), "发条兵能电击巨像");
                double sight = soldier.getAttributeValue(Attributes.FOLLOW_RANGE);
                visit.expect(sight >= 40, "外圈士兵看不到对面的参战者");
                visit.expect(!soldier.shouldDropExperience(), "召唤的发条兵能重复提供经验");
            }
            System.out.println("CLOCK SQUAD size=" + soldiers.size() + " hp=" + boss.getHealth());
        }

        /** 既检查原先的实体，也确认场上没有补刷替代个体 */
        private void dismissed() {
            visit.expect(squad().isEmpty(), "战斗结束后钟庭还留有发条兵");
            for (ClockworkSoldier soldier : soldiers) {
                visit.expect(soldier.isRemoved(), "发条兵离开了场地但没有退场");
            }
        }

        /** 玩家伤害与机关伤害分别核对，避免浮点误差影响判断 */
        private void close(float actual, float expected, String name) {
            visit.expect(Math.abs(actual - expected) < 0.01F, name + " 应为 " + expected + " 实际 " + actual);
        }

        /** 统计实际掉落，避免只检查战利品表却拿不到物品 */
        private void drops() {
            int gems = 0;
            int strips = 0;
            for (ItemEntity entity : visit.level.getEntitiesOfClass(ItemEntity.class, room())) {
                var stack = entity.getItem();
                var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id.toString().equals("sapphirelogic_resonance:resonant_sapphire")) {
                    gems = gems + stack.getCount();
                }
                if (stack.is(ReaderModule.STRIP)) {
                    strips = strips + stack.getCount();
                    visit.expect(TapeCode.read(stack) == 0b11101110, "掉落的纸带孔位与透镜配方不符");
                }
            }
            visit.expect(gems >= 1 && gems <= 2 && strips == 1, "钟庭掉落数量异常");
            System.out.println("CLOCK LOOT gems=" + gems + " tapes=" + strips);
        }

        /** 以直接攻击来源结算近战伤害和击败奖励 */
        private boolean hurt(float amount) {
            var source = visit.player.damageSources().playerAttack(visit.player);
            return boss.hurtServer(visit.level, source, amount);
        }

        /** 主手只放一枚紫水晶碎片 */
        private void useShard() {
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            interact();
        }

        /** 走原版玩家互动流程 */
        private void interact() {
            visit.player.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }

        /** 比较预定阶段和服务器动作 */
        private void check(Phase expected) {
            visit.expect(boss.phase() == expected, "预期 " + expected + " 实际 " + boss.phase());
        }
    }
}
