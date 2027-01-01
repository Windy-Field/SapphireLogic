package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.content.creature.KnightEffects;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** 只通过真实玩家操作修线和控制锻场，核对两个变体的保护、切换和骑士避电 */
final class ForgeBattle implements TrialPlan {
    private static final int[] PASSAGES = {-3, 15, -15, -7};
    private static final int PILLAR_ROW = -15;
    private static final int[] ROTATION = {0, -14, 14};
    private static final int SWITCH_INTERVAL = 170;
    private static final int FIRST_SUPPLY = 280;
    private static final int[] SHOTS = {115, 152, 185, 225, 265, 302, 350, 389, 435, 521, 620, 672, 731};
    private final FieldVisit visit;
    private final boolean full;
    private final boolean kiln;
    private volatile Yard yard;

    /** 普通巡检看机关与躲避，完整模式要靠真实电击打完 180 点生命 */
    ForgeBattle(MinecraftServer server, String plan) {
        visit = new FieldVisit(server, false);
        full = plan.contains("Full");
        kiln = plan.contains("Kiln");
    }

    /** 记录入口、控制柜、两种屋架与冲锋动作 */
    @Override
    public int photo(int tick, int previous) {
        if (CourtTrial.REEL && yard != null && tick > previous) {
            if (yard.entrance != 0 && tick < yard.entrance + KnightEffects.INSTANCE.entranceTicks) {
                return tick;
            }
            if (yard.defeated != 0 && tick < yard.defeated + KnightEffects.INSTANCE.defeatTicks) {
                return tick;
            }
        }
        if (CourtTrial.REEL && tick > previous && tick >= 316 && tick <= 349) {
            return tick;
        }
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 9 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 按原版定位，不用命令放置模板或修改战斗生命值 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("time of sapphirelogic:resonance set 2500");
            var search = new SiteSearch(visit.level, "induction_forge");
            yard = new Yard(visit, search, search.forge(kiln));
        }
        if (yard == null) {
            return false;
        }
        if (!full && tick > 540) {
            yard.crossFloor(tick);
        } else {
            yard.inspect(tick);
        }
        if (yard.finished(tick, full)) {
            return visit.report();
        }
        return false;
    }

    /** 横纵坐标均随实际结构旋转，两种变体都从机柜正面按键 */
    private static final class Yard extends ForgeFloor {
        private ForgeMeter meter;
        private CopperKnight knight;
        private int side;
        private float health = 180;
        private int hits;
        private int lastStrike;
        private volatile int defeated;
        private volatile int entrance;
        private boolean escaped;
        private boolean evading;
        private boolean reachedSide;
        private boolean blocked;
        private int reached;
        private Vec3 previousPosition;
        private Phase previous;

        /** 地基低于场地原点一格 */
        Yard(FieldVisit visit, SiteSearch search, ChunkPos chunk) {
            super(visit, search, chunk);
            view(36, 32, 48, 0, 9, -2);
        }

        /** 试验前半段先让玩家远离场地，避免维修过程中提前交战 */
        @Override
        void inspect(int tick) {
            if (tick == 123) {
                locate();
            }
            if (knight == null) {
                return;
            }
            if (tick <= 320) {
                controls(tick);
            } else {
                fight(tick);
            }
            if (meter != null && tick <= 320) {
                meter.sample();
            }
            if (knight.phase() != previous) {
                previous = knight.phase();
                if (previous == Phase.WAKE && entrance == 0) {
                    entrance = tick;
                }
                if (tick < 760) {
                    System.out.println("FORGE phase=" + previous + " tick=" + tick + " pos=" + knight.position());
                }
            }
            if (knight.getHealth() < health) {
                observeHit(tick);
            }
            if (knight.phase() == Phase.EVADE) {
                evading = true;
            }
            if (evading && !WireShock.hazardous(visit.level, WireShock.contactBox(knight))) {
                escaped = true;
            }
        }

        /** 初始粉线全部有盖，保护区只到模板边界，不延伸到周围山坡 */
        private void locate() {
            var found = visit.level.getEntitiesOfClass(CopperKnight.class, room());
            visit.expect(found.size() == 1, "骑士数量不正确 " + found.size());
            knight = found.getFirst();
            visit.expect(knight.binding().official(), "自然生成的骑士未接管锻场");
            visit.expect(knight.healthSegments() == 30, "骑士血条应按两次电击分成三十段");
            side = inspectFloor();
            for (int x : new int[]{-3, 3}) {
                for (int z : new int[]{-9, 9}) {
                    Vec3 point = Vec3.atBottomCenterOf(at(x, 2, z));
                    var shape = knight.getBoundingBox().move(point.subtract(knight.position()));
                    visit.expect(visit.level.noCollision(knight, shape), "骑士头盔碰到了吊具 " + point);
                }
            }
            armor();
            view(0, 9, 18, 0, 5, -1);
        }

        /** 维修、试按和切换供电都走正式交互逻辑 */
        private void controls(int tick) {
            if (tick == 156) {
                visit.command("gamemode creative");
                panel(14, true);
                var clock = visit.level.getBlockState(at(seat(14) + 1, 2, PANEL));
                visit.expect(!clock.getValue(BlockStateProperties.POWERED), "断线的机柜仍可接通");
                view(0, 16, 0, 0, 2, 0);
                editRules();
                meter = new ForgeMeter(this, LINES.length);
            }
            if (tick == 170) {
                panel(14, true);
                view(14, 9, -13, 14, 2, -22);
            }
            if (tick == 185) {
                meter.verify(14);
                var point = at(14, 2, FAR_LAMP);
                destroy(point);
                var bare = visit.level.getBlockState(point);
                visit.expect(!bare.getValue(SapphireWireBlock.COVERED), "带电时不能揭盖");
                destroy(point);
                visit.expect(visit.level.getBlockState(point) == bare, "带电粉线被破坏");
                destroy(at(14, 2, SOCKET));
                visit.expect(!visit.level.isEmptyBlock(at(14, 2, SOCKET)), "带电的门被破坏");
            }
            if (tick == 192) {
                panel(0, true);
                view(0, 10, 14, 0, 2, -1);
            }
            if (tick == 205) {
                meter.verify(0);
                panel(-14, true);
                view(-14 + side * 4, 8, -16, -14 + side * 2, 2, PANEL);
            }
            if (tick == 224) {
                meter.verify(-14);
                panel(14, false);
                view(0, 10, 15, 0, 2, 2);
            }
            if (tick == 244) {
                meter.verify(ForgeMeter.OFF);
                view(5, 8, 9, 0, 0, 0);
                if (!CourtTrial.REEL) {
                    expose();
                }
            }
            if (tick == FIRST_SUPPLY) {
                panel(14, true);
                view(3, 3, 9, 0, 5, 0);
            }
            if (tick == 303) {
                meter.verify(14);
                if (CourtTrial.REEL) {
                    visit.expect(hits == 0, "展示开场时盖板应保持绝缘");
                } else {
                    visit.expect(hits > 0, "揭盖处没有电击");
                    view(0, 2, 8, 0, 4, 0);
                }
            }
            if (CourtTrial.REEL && tick == 317) {
                expose();
                view(0, 2, 8, 0, 4, 0);
            }
        }

        /** 实拍时让骑士先举完盾再揭开盖板，避免连续受伤的红光盖住出场动作 */
        private void expose() {
            for (int z = 0; z <= 2; z = z + 1) {
                destroy(at(0, 2, z));
            }
        }

        /** 防止建筑被拆或搭墙，核对配额不能靠拆放、换人或切开关增加 */
        private void editRules() {
            var floor = at(3, 1, 2);
            var before = visit.level.getBlockState(floor);
            destroy(floor);
            visit.expect(visit.level.getBlockState(floor) == before, "玩家可以挖走地板");
            place(at(3, 2, 2), "minecraft:stone");
            visit.expect(visit.level.isEmptyBlock(at(3, 2, 2)), "玩家可以在锻场垒墙");
            place(at(3, 2, 2), "and_gate");
            visit.expect(visit.level.isEmptyBlock(at(3, 2, 2)), "门装到了非检修位置");
            var central = at(0, 2, -1);
            var fixed = visit.level.getBlockState(central);
            destroy(central);
            visit.expect(visit.level.getBlockState(central) == fixed, "中央异或门可以被拆除");
            var bypass = at(-side, 2, SOCKET + 1);
            place(bypass, "sapphire_dust");
            visit.expect(!wire(bypass), "新增的导线可以绕过与门直接取电");
            testDivider(1);
            testDivider(-1);
            var gate = at(14, 2, SOCKET);
            destroy(gate);
            visit.expect(visit.level.isEmptyBlock(gate), "断电检修位不能拆门");
            visit.player.setYRot(turn.rotate(Direction.SOUTH).toYRot());
            place(gate, "and_gate");
            visit.expect(!visit.level.isEmptyBlock(gate), "检修位没有恢复与门");
            BlockPos repair = gap(0);
            for (int x : LINES) {
                BlockPos point = gap(x);
                place(point, "sapphire_dust");
                visit.expect(wire(point), "未能修复断点 " + point);
            }
            for (int z = 8; z <= 9; z = z + 1) {
                var spare = at(7, 2, z);
                place(spare, "sapphire_dust");
                visit.expect(wire(spare), "限额以内禁止了改线 " + z);
            }
            // 揭盖不增加名额，断电后也只能回收后来补上的粉线
            var original = at(-14, 2, 5);
            var extra = at(-7, 2, 9);
            destroy(original);
            visit.expect(wire(original), "揭开盖板时丢失了原有线路");
            place(extra, "sapphire_dust");
            visit.expect(!wire(extra), "补好三处断点后还能再放第三格粉线");
            for (int attempt = 0; attempt < 3; attempt = attempt + 1) {
                destroy(original);
                visit.expect(wire(original), "断电后仍能挖走原有线路");
                destroy(repair);
                visit.expect(!wire(repair), "无法回收自己补上的粉线");
                place(repair, "sapphire_dust");
                visit.expect(wire(repair), "原位重铺消耗额外名额");
                place(extra, "sapphire_dust");
                visit.expect(!wire(extra), "原位重铺增加了额外名额");
            }
            System.out.println("FORGE BUDGET original=" + WIRES + " gaps=" + LINES.length
                    + " spares=2 replaced=3 original=protected");
            destroy(at(7, 2, 8));
            place(extra, "sapphire_dust");
            visit.expect(wire(extra), "回收线路没有归还限额");
            destroy(extra);
            for (int z = 8; z <= 9; z = z + 1) {
                if (wire(at(7, 2, z))) {
                    destroy(at(7, 2, z));
                }
            }
        }

        /** 两个方向都能在断电后布线，最后一格不能把两路短接 */
        private void testDivider(int direction) {
            BlockPos near = at(7 * direction, 2, -10);
            BlockPos far = at(8 * direction, 2, -10);
            place(near, "sapphire_dust");
            visit.expect(wire(near), "绿边内侧无法布线");
            place(far, "sapphire_dust");
            visit.expect(!wire(far), "粉线跨过分隔带接通了相邻回路");
            destroy(near);
            place(far, "sapphire_dust");
            visit.expect(wire(far), "白边外侧无法布线");
            place(near, "sapphire_dust");
            visit.expect(!wire(near), "反向铺线可以绕过隔离");
            destroy(far);
        }

        /** 轮流使用三柜供电，回到内圈把骑士引向揭盖处 */
        private void fight(int tick) {
            int elapsed = tick - FIRST_SUPPLY;
            if (elapsed % SWITCH_INTERVAL == 0 && knight.isAlive()) {
                int step = elapsed / SWITCH_INTERVAL - 1;
                int column = ROTATION[step % ROTATION.length];
                panel(column, true);
                view(0, 2, 8, 0, 4, 0);
            }
            if (knight.phase() == Phase.SLAM && knight.poseTicks() == 9) {
                view(0, 2, 2, 0, 4, 0);
            }
            if (knight.phase() == Phase.TARGET && knight.poseTicks() == 5) {
                view(3, 2, 7, 0, 4, 2);
            }
            if (tick == 540) {
                visit.expect(escaped, "骑士触电后没有主动离开裸线");
                visit.expect(knight.getHealth() > 0 && hits >= 2, "冲锋没有再次经过线路");
            }
            if (tick == 605) {
                visit.command("time of sapphirelogic:resonance set 12700");
            }
            if (tick == 635) {
                visit.command("time of sapphirelogic:resonance set 2600");
            }
            if (tick > 760 && knight.getHealth() > 0 && tick - lastStrike > 450) {
                throw new IllegalStateException("冲锋无法再次接触裸线 " + knight.position());
            }
        }

        /** 先把骑士引到边路，再隔着立柱站到另一侧，检查扩建后的冲锋和遮挡 */
        private void crossFloor(int tick) {
            if (tick == 541) {
                view(14, 2, 8, 0, 4, 0);
            }
            if (blocked) {
                checkPassage(tick);
                return;
            }
            if (knight.phase() != Phase.RECOVER) {
                return;
            }
            if (!reachedSide) {
                Vec3 sideLane = Vec3.atBottomCenterOf(at(14, 2, 8));
                if (knight.position().distanceToSqr(sideLane) < 1) {
                    reachedSide = true;
                    view(PASSAGES[0], 2, PILLAR_ROW, 14, 4, 8);
                    System.out.println("FORGE side lane reached " + knight.position());
                }
                return;
            }
            Vec3 column = Vec3.atBottomCenterOf(at(8, 2, 0));
            double distance = knight.position().distanceTo(column);
            if (distance > 1.4 && distance < 3.2) {
                blocked = true;
                System.out.println("FORGE pillar stopped charge " + knight.position());
            }
        }

        /** 保持玩家在障碍物后不动，先测斜撞，再测沿同一排连续绕过两根柱子 */
        private void checkPassage(int tick) {
            if (previousPosition != null) {
                double step = previousPosition.distanceTo(knight.position());
                visit.expect(step < 1.1, "骑士绕障时发生瞬移 " + step);
            }
            previousPosition = knight.position();
            if (reached >= PASSAGES.length) {
                return;
            }
            Vec3 target = Vec3.atBottomCenterOf(at(PASSAGES[reached], 2, PILLAR_ROW));
            // 玩家可能被贴身的铜甲挤开。只复原玩家的站位，不改骑士的位置和朝向
            var player = visit.player;
            if (player.position().subtract(target).horizontalDistance() > 0.1) {
                player.setDeltaMovement(Vec3.ZERO);
                player.connection.teleport(target.x, target.y, target.z, player.getYRot(), player.getXRot());
            }
            double gap = knight.position().subtract(target).horizontalDistance();
            if (tick % 40 == 0) {
                System.out.println("FORGE ROUTE tick=" + tick + " stage=" + reached
                        + " phase=" + knight.phase() + " pos=" + knight.position() + " gap=" + gap);
            }
            if (knight.phase() != Phase.RECOVER) {
                return;
            }
            if (reached == PASSAGES.length - 1) {
                // 玩家贴着柱背，骑士只需绕到能真正打中的一面，不能要求双方中心重合
                if (gap > 1.76 || !knight.hasLineOfSight(visit.player)) {
                    return;
                }
            } else if (gap > 1.0) {
                return;
            }
            reached = reached + 1;
            System.out.println("FORGE ARRIVAL " + reached + " tick=" + tick + " gap=" + gap);
            if (reached < PASSAGES.length) {
                view(PASSAGES[reached], 2, PILLAR_ROW, PASSAGES[reached - 1], 4, PILLAR_ROW);
            }
        }

        /** 真正的挖掘完成回调负责决定是否可以拆除 */
        private void destroy(BlockPos pos) {
            visit.player.gameMode.destroyBlock(pos);
        }

        /** 普通近战、魔法、火焰和原版闪电都不能伤害铜甲 */
        private void armor() {
            var damage = knight.damageSources();
            visit.expect(health == knight.getHealth() && health == 180, "骑士生命值错误");
            visit.expect(!knight.hurtServer(visit.level, damage.generic(), 50), "普通伤害穿透铜甲");
            visit.expect(!knight.hurtServer(visit.level, damage.magic(), 50), "魔法伤害穿透铜甲");
            visit.expect(!knight.hurtServer(visit.level, damage.lava(), 50), "岩浆穿透铜甲");
            visit.expect(!knight.hurtServer(visit.level, damage.lightningBolt(), 50), "闪电穿透铜甲");
            visit.expect(!knight.hurtServer(visit.level, damage.playerAttack(visit.player), 500), "玩家攻击穿透铜甲");
        }

        /** 同时踩到多段裸线也只结算一次，下一次至少相隔十刻 */
        private void observeHit(int tick) {
            float current = knight.getHealth();
            visit.expect(health - current == Math.min(3, health), "骑士电击倍率有误");
            visit.expect(hits == 0 || tick - lastStrike >= WireShock.INTERVAL, "骑士重复触电");
            health = current;
            hits = hits + 1;
            lastStrike = tick;
            if (hits <= 6 || hits % 10 == 0 || health == 0) {
                System.out.println("FORGE HIT " + hits + " tick=" + tick + " hp=" + health);
            }
            if (health == 0) {
                defeated = tick;
                visit.command("gamemode spectator");
                // 最后一轮骑士朝内场冲锋，镜头移到枪尖一侧，能看清盾牌落地和屈膝
                view(-4, 3, -6, 0, 4, 3);
            }
        }

        /** 快速模式只检验多轮诱导，完整模式还检查第 60 击和掉落 */
        private boolean finished(int tick, boolean full) {
            if (!full) {
                if (tick < 1580 && reached < PASSAGES.length) {
                    return false;
                }
                visit.expect(reachedSide, "骑士无法冲到边路");
                visit.expect(blocked, "立柱未能挡住第二次冲锋");
                visit.expect(reached == PASSAGES.length, "撞柱后仍未绕到目标一侧，完成 " + reached + " 段");
                return true;
            }
            if (defeated > 0 && tick == defeated + 22) {
                // 骑士还在播退场动作，机柜和战斗区此时已经复位
                meter.verify(ForgeMeter.OFF);
                meter.ready(false, false, false);
                visit.expect(!knight.isRemoved() && knight.phase() == Phase.DEFEAT, "骑士跪地前被移除");
            }
            if (defeated == 0 || tick - defeated < KnightEffects.INSTANCE.defeatTicks + 6) {
                return false;
            }
            boolean lens = false;
            for (ItemEntity drop : visit.level.getEntitiesOfClass(ItemEntity.class, room())) {
                var id = BuiltInRegistries.ITEM.getKey(drop.getItem().getItem());
                if (id.toString().equals("sapphirelogic_resonance:resonant_lens")) {
                    lens = true;
                }
            }
            visit.expect(entrance != 0 && hits == 60 && lens && knight.isRemoved(), "出场、终点奖励或击败次数错误");
            visit.checkProgress("copper_knight", true);
            System.out.println("FORGE complete hits=" + hits + " lens=" + lens);
            return true;
        }
    }
}
