package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaRegistry;
import dev.sapphirelogic.resonance.tools.arena.ArenaSession;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 只在试玩存档的临时副本操作，分别复现手持、发射器、指令、旧档重复和重开 */
final class ArenaTrial implements TrialPlan {
    private final FieldVisit visit;
    private final ServerLevel level;
    private final boolean legacy;
    private ArenaSite site;
    private ArenaGuardian original;
    private ArenaSession record;
    private DispenserBlockEntity dispenser;
    private PracticeTrial practice;

    /** 旧档用例读取曾经存下两只骑士的副本，普通用例从未开战的入口开始 */
    ArenaTrial(MinecraftServer server, boolean legacy) {
        visit = new FieldVisit(server, false);
        level = visit.level;
        this.legacy = legacy;
    }

    /** 只核对服务端状态，不向世界添加展示用的标记 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 先验证原生资格，再从不同入口尝试加入第二名守卫 */
    @Override
    public boolean advance(int tick) {
        if (tick == 18) {
            visit.command("gamemode creative");
            visit.command("difficulty normal");
        }
        if (tick == 60) {
            site = ArenaSite.at(level, visit.player.blockPosition());
            visit.expect(site != null, "玩家没有站在自然场地内");
            if (site == null || !locate()) {
                return visit.report();
            }
            if (legacy) {
                verifyLegacy();
                return visit.report();
            }
            admission();
        }
        if (tick == 76) {
            visit.expect(dispenser.getItem(0).getCount() == 1, "发射失败仍消耗了刷怪蛋");
            unique();
            verifyOwner();
        }
        if (tick == 84) {
            practice = new PracticeTrial(visit, site);
            practice.start();
        }
        if (practice != null && tick <= 268) {
            practice.inspect(tick - 84);
        }
        if (tick == 275) {
            unique();
            close();
        }
        if (tick == 350) {
            visit.expect(original.isRemoved() && record.closed(), "退场没有封存原场次");
            visit.command("summon " + site.kind.guardian + " " + coordinates());
            visit.expect(residents().isEmpty(), "普通召唤重新开启了已结束的挑战");
            visit.command("sapphirearena reset");
            visit.command("sapphirearena reset");
        }
        if (tick == 365) {
            var current = ArenaRegistry.get(level).find(site.center);
            visit.expect(current != null && current.current() && current != record, "管理员重开没有建立新场次");
            visit.expect(!record.finish(true), "旧场次可以重复发放奖励");
            visit.expect(residents().size() == 1 && residents().getFirst().binding().official(), "重开产生多余守卫");
            System.out.println("ARENA RESET kind=" + site.kind + " count=" + residents().size());
            return visit.report();
        }
        return false;
    }

    /** 世界记录和实体必须互相认可，不能仅凭场内只看见一只就判定成功 */
    private boolean locate() {
        record = ArenaRegistry.get(level).find(site.center);
        if (record == null || !(level.getEntity(record.owner) instanceof ArenaGuardian actor)) {
            visit.expect(false, "没有找到登记的场地守卫");
            return false;
        }
        original = actor;
        visit.expect(original.binding().official() && original.binding().session() == record, "归属不一致");
        return true;
    }

    /** 保留旧档中身份有冲突的实体，不能删除、发奖或让它参与战斗 */
    private void verifyLegacy() {
        List<ArenaGuardian> actors = residents();
        visit.expect(actors.size() == 2, "旧测试存档应同时保留原生骑士与额外骑士");
        for (ArenaGuardian actor : actors) {
            if (actor != original) {
                visit.expect(!actor.binding().official() && actor.isInvisible(), "额外骑士没有隔离");
                visit.expect(!actor.isPickable() && !actor.shouldDropExperience(), "额外骑士仍阻挡玩家或提供奖励");
                visit.command("sapphirearena bind " + actor.getUUID());
                visit.expect(!actor.binding().official(), "管理员命令覆盖了已经确认的原生骑士");
            }
        }
        visit.expect(original.binding().official() && !original.isInvisible(), "正式骑士被误隔离");
        System.out.println("ARENA MIGRATION stored=" + actors.size() + " owner=" + original.getUUID());
    }

    /** 在场内、建筑外一格、场外朝内三种位置测真实落点和碰撞箱 */
    private void admission() {
        unique();
        visit.command("gamemode survival");
        BlockPos inside = site.center.east(8).above(2);
        level.setBlockAndUpdate(inside.below(), Blocks.STONE.defaultBlockState());
        for (ArenaKind kind : ArenaKind.values()) {
            rejectEgg(kind, inside.below(), Direction.UP);
        }
        var bounds = site.piece.getBoundingBox();
        BlockPos edge = new BlockPos(bounds.maxX() + 1, site.center.getY() + 3, site.center.getZ());
        visit.expect(ArenaSite.at(level, edge) == null && ArenaSite.at(level, edge.west()) != null, "边界定位错误");
        level.setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
        rejectEgg(site.kind, edge, Direction.WEST);
        rejectEgg(site.kind, edge, Direction.UP);
        visit.command("gamemode creative");
        for (ArenaKind kind : ArenaKind.values()) {
            visit.command("summon " + kind.guardian + " " + coordinates());
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(kind.guardian);
            var extra = type.create(level, EntitySpawnReason.COMMAND);
            Vec3 point = Vec3.atBottomCenterOf(site.center);
            extra.snapTo(point.x, point.y, point.z);
            visit.expect(!level.addFreshEntity(extra), "直接加入实体绕过了归属检查");
        }
        var device = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.WEST);
        level.setBlockAndUpdate(edge, device);
        dispenser = (DispenserBlockEntity) level.getBlockEntity(edge);
        dispenser.setItem(0, egg(site.kind));
        level.setBlockAndUpdate(edge.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    /** 拒绝替换尚存的守卫，正式守卫也不能被传送到场地上空 */
    private void verifyOwner() {
        visit.command("sapphirearena inspect");
        visit.command("sapphirearena reset");
        visit.command("tp " + original.getUUID() + " ~ ~90 ~");
        visit.expect(site.bounds.contains(original.position()), "守卫可以被移出建筑");
        unique();
        System.out.println("ARENA GUARD kind=" + site.kind + " owner=" + record.owner
                + " dispenser=" + dispenser.getItem(0).getCount());
    }

    /** 巨像用碎片和普通近战结束，骑士用管理员清除测试无奖励的退场路径 */
    private void close() {
        var player = visit.player;
        Vec3 point = Vec3.atBottomCenterOf(site.center.south(6));
        player.connection.teleport(point.x, point.y, point.z, 180, -20);
        if (original instanceof PendulumColossus boss) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.AMETHYST_SHARD));
            player.interactOn(boss, InteractionHand.OFF_HAND, Vec3.ZERO);
            visit.expect(boss.phase() == Phase.WAKE && player.getOffhandItem().getCount() == 1, "副手碎片不能开战");
            boss.setHealth(1);
            boss.hurtServer(level, player.damageSources().playerAttack(player), 2);
            visit.checkProgress("pendulum_colossus", true);
            visit.expect("won".equals(record.state()), "正常击杀没有结算");
        } else {
            original.hurtServer(level, original.damageSources().genericKill(), Float.MAX_VALUE);
            visit.checkProgress("copper_knight", false);
            visit.expect("removed".equals(record.state()), "管理员清除被算作正常击败");
            visit.expect(!original.shouldDropExperience(), "清除仍能提供经验");
        }
        visit.expect(!record.finish(true), "同一个守卫允许重复结算");
        visit.command("sapphirearena reset");
        visit.expect(record == ArenaRegistry.get(level).find(site.center), "退场途中又生成了守卫");
    }

    /** 根据方块被点击的面计算命中点，走实际玩家交互路径 */
    private void rejectEgg(ArenaKind kind, BlockPos pos, Direction face) {
        if (kind.naturalOnly) {
            var id = Identifier.parse(kind.guardian + "_spawn_egg");
            visit.expect(!BuiltInRegistries.ITEM.containsKey(id), "自然守卫不应注册刷怪蛋");
            return;
        }
        ItemStack stack = egg(kind);
        var player = visit.player;
        Vec3 point = Vec3.atCenterOf(pos).relative(face, 0.5);
        var hit = new BlockHitResult(point, face, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
        visit.expect(stack.getCount() == 1, "场内拒绝生成却扣除了刷怪蛋 " + kind);
        unique();
    }

    /** 使用模组登记的刷怪蛋，不手动拼装实体数据 */
    static ItemStack egg(ArenaKind kind) {
        var id = Identifier.parse(kind.guardian + "_spawn_egg");
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }

    /** 按原版指令需要的格式输出场地中心 */
    private String coordinates() {
        Vec3 point = Vec3.atBottomCenterOf(site.center);
        return point.x + " " + point.y + " " + point.z;
    }

    /** 数量和原生实体的编号都要保持不变 */
    private void unique() {
        List<ArenaGuardian> actors = residents();
        visit.expect(actors.size() == 1 && actors.getFirst() == original, "场内出现了重复或替代守卫 " + actors.size());
        visit.expect(record == ArenaRegistry.get(level).find(site.center), "原有登记被覆盖");
    }

    /** 按实际结构包围盒统计，也能发现中心在外而半个身体进入场内的个体 */
    private List<ArenaGuardian> residents() {
        return level.getEntitiesOfClass(ArenaGuardian.class, site.bounds);
    }
}
