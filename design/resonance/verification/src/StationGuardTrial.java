package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaRegistry;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 自然末班站的改建保护、唯一身份、进出存档和手动生成限制 */
final class StationGuardTrial implements TrialPlan {
    private static final Identifier ORIGINAL = Identifier.parse("sapphirelogic_check:station_owner");
    private final FieldVisit visit;
    private final boolean reviewing;
    private GuardCheck check;

    /** 首次记录守卫的永久编号，第二次从单独的存档副本载入 */
    StationGuardTrial(MinecraftServer server, boolean reviewing) {
        visit = new FieldVisit(server, false);
        this.reviewing = reviewing;
    }

    /** 保护检查只读取服务器记录 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 先让所有区块载入，检查完成后只在第二个副本里清除守卫 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            var search = new SiteSearch(visit.level, "last_station");
            check = new GuardCheck(visit, search, search.find(0, 0));
        }
        if (tick > 15) {
            check.inspect(tick);
        }
        if (tick == 292) {
            return visit.report();
        }
        return false;
    }

    /** 使用原版查到的模板边界，所有坐标都跟着建筑转动 */
    private final class GuardCheck extends Expedition {
        private final StationLayout deck;
        private Listener original;

        /** 从场地中心加载四周，便于复查边界外一格的操作 */
        GuardCheck(FieldVisit visit, SiteSearch search, ChunkPos pos) {
            super(visit, search, pos, 3);
            deck = new StationLayout(origin, turn);
            view(0, 0, 7, 0, 4, 0);
        }

        /** 改建测试分别在生存和创造模式进行，最后复查已封存的名额 */
        @Override
        void inspect(int tick) {
            if (tick == 120) {
                visit.command("gamemode creative");
                checkOwner();
                attempts();
                protect();
            }
            if (tick == 148) {
                visit.command("gamemode survival");
                view(0, 0, -18, -2, 0, -19);
            }
            if (tick == 158) {
                protect();
                office();
            }
            if (tick == 178) {
                visit.command("gamemode creative");
                view(0, 0, 5, 0, 4, 0);
                border();
                blast();
            }
            if (tick == 215) {
                unique();
                visit.command("sapphirearena reset");
                visit.command("tp " + original.getUUID() + " ~ ~96 ~");
                unique();
                if (reviewing) {
                    original.kill(visit.level);
                }
            }
            if (tick == 260 && reviewing) {
                visit.command("sapphirearena reset");
                attempts();
                var session = ArenaRegistry.get(visit.level).find(origin);
                visit.expect(session.closed() && session.owner.equals(original.getUUID()), "清除后被人工重开");
                visit.expect(visit.level.getEntitiesOfClass(Listener.class, room()).isEmpty(), "清除后手工补出守卫");
                visit.checkProgress("listener", false);
            }
            if (tick == 280 && !reviewing) {
                unique();
                System.out.println("LISTENER guard protected reload-ready " + original.getUUID());
            }
        }

        /** 登记表、实体和原点三方必须一致，重载后额外核对上个存档记录的永久编号 */
        private void checkOwner() {
            var site = ArenaSite.at(visit.level, origin);
            visit.expect(site != null && site.kind == ArenaKind.STATION, "末班站缺少自然场地");
            original = visit.level.getEntitiesOfClass(Listener.class, room()).getFirst();
            checkRails();
            for (int side : new int[]{-1, 1}) {
                visit.expect(visit.level.isEmptyBlock(at(side * 5, 2, 21)), "入口旧牌没有清掉");
                visit.expect(visit.level.isEmptyBlock(at(side * 20, 1, 6)), "升降台旧牌没有清掉");
                visit.expect(visit.level.isEmptyBlock(at(side * 2, 1, -16)), "办公室旧牌没有清掉");
            }
            unique();
            var storage = visit.level.getServer().getCommandStorage();
            String actual = original.getUUID().toString();
            if (reviewing) {
                String expected = storage.get(ORIGINAL).getStringOr("owner", "");
                visit.expect(expected.equals(actual), "退出后守卫编号变了");
                System.out.println("LISTENER guard reloaded " + expected + " actual=" + actual);
            } else {
                var stamp = new CompoundTag();
                stamp.putString("owner", actual);
                storage.set(ORIGINAL, stamp);
            }
        }

        /** 新模板和旧存档都要检查整个保护区，包含高桥两端的台阶 */
        private void checkRails() {
            int rails = 0;
            for (BlockPos point : BlockPos.betweenClosed(at(-31, 1, -26), at(31, 8, 26))) {
                if (visit.level.getBlockState(point).is(Blocks.SPRUCE_FENCE)) {
                    if (rails < 5) {
                        System.out.println("HOOK remaining fence " + point);
                    }
                    rails = rails + 1;
                }
            }
            visit.expect(rails == 0, "仍有原装栅栏挡住钩索 " + rails);
            System.out.println("HOOK remaining rails=" + rails + " review=" + reviewing);
        }

        /** 除了数量还要核对原来那一只持有当前的场地登记 */
        private void unique() {
            var all = visit.level.getEntitiesOfClass(Listener.class, room());
            visit.expect(all.size() == 1 && all.getFirst() == original, "出现替代守卫或重复守卫");
            var record = ArenaRegistry.get(visit.level).find(origin);
            visit.expect(record != null && original.binding().official(), "原机失去登记");
            visit.expect(record == original.binding().session() && record.owner.equals(original.getUUID()), "场地身份不匹配");
        }

        /** 在场内外都尝试指令、直接加入和手动模板三种途径，并核实没有刷怪蛋 */
        private void attempts() {
            var id = ArenaKind.STATION.guardian;
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            visit.expect(!type.canSummon(), "指令仍可以召唤报务员");
            visit.expect(!BuiltInRegistries.ITEM.containsKey(Identifier.parse(id + "_spawn_egg")), "存在报务员刷怪蛋");
            for (int row : new int[]{2, 42}) {
                Vec3 point = Vec3.atBottomCenterOf(deck.at(0, row));
                visit.command("summon " + id + " " + point.x + " " + point.y + " " + point.z);
                for (var reason : new EntitySpawnReason[]{EntitySpawnReason.COMMAND, EntitySpawnReason.STRUCTURE}) {
                    var copy = type.create(visit.level, reason);
                    copy.snapTo(point.x, point.y, point.z);
                    visit.expect(!visit.level.addFreshEntity(copy), "允许直接加入 " + reason + " " + row);
                }
            }
            var actors = visit.level.getEntitiesOfClass(Listener.class, room().inflate(50));
            int expected = 1;
            if (original.isRemoved()) {
                expected = 0;
            }
            visit.expect(actors.size() == expected, "场内外出现了手动召唤的报务员");
        }

        /** 从塔冠、楼板、控制线、机头和名册箱各取一个位置，确认不能拆除或覆盖 */
        private void protect() {
            var player = visit.player;
            BlockPos floor = deck.at(0, 7).below();
            BlockPos tower = at(26, 37, 16);
            BlockPos line = deck.upper(22, -2);
            BlockPos lift = deck.at(17, 6).below();
            BlockPos chest = deck.at(2, -19);
            BlockPos button = deck.button(StationSignal.R);
            for (BlockPos pos : new BlockPos[]{floor, tower, line, lift, chest, button}) {
                var before = visit.level.getBlockState(pos);
                visit.expect(!before.isAir() && ChallengeSite.protectedAt(visit.level, pos), "建筑存在保护缺口 " + pos);
                boolean removed = player.gameMode.destroyBlock(pos);
                visit.expect(!removed && visit.level.getBlockState(pos) == before, "允许挖掘 " + pos);
            }
            place(floor, Direction.UP, false);
            var delay = deck.upper(24, 0);
            var before = visit.level.getBlockState(delay);
            press(delay, Direction.UP, ItemStack.EMPTY);
            visit.expect(visit.level.getBlockState(delay) == before, "允许改动报台延时");
        }

        /** 生存模式下可开箱、操作读带机，玩家关闭界面后物品仍由机器保管 */
        private void office() {
            var player = visit.player;
            press(deck.at(2, -19), Direction.UP, ItemStack.EMPTY);
            visit.expect(player.containerMenu instanceof ChestMenu, "保护误封名册箱");
            player.closeContainer();
            press(deck.at(-2, -19), Direction.UP, ItemStack.EMPTY);
            visit.expect(player.containerMenu instanceof ReaderMenu, "保护误封读带机");
            player.closeContainer();
        }

        /** 从边界外向内放置和推动都被拒绝，向外放置仍应成功 */
        private void border() {
            BlockPos outside = at(32, 5, 0);
            Direction inward = turn.rotate(Direction.WEST);
            var level = visit.level;
            var before = level.getBlockState(outside);
            var above = level.getBlockState(outside.above());
            visit.expect(!ChallengeSite.protectedAt(level, outside), "锁住建筑外部");
            level.setBlockAndUpdate(outside, Blocks.STONE.defaultBlockState());
            place(outside, inward, false);
            boolean push = PistonBaseBlock.isPushable(level.getBlockState(outside), level, outside, inward, false, inward);
            visit.expect(!push, "活塞可以从外面挤入建筑");
            place(outside, Direction.UP, true);
            level.setBlockAndUpdate(outside.above(), above);
            level.setBlockAndUpdate(outside, before);
        }

        /** 判断落点实际是否变化，同时核实被拒绝时不会吞材料 */
        private void place(BlockPos pos, Direction face, boolean allowed) {
            BlockPos target = pos.relative(face);
            var before = visit.level.getBlockState(target);
            var stack = new ItemStack(Items.COBBLESTONE);
            press(pos, face, stack);
            boolean changed = visit.level.getBlockState(target) != before;
            visit.expect(changed == allowed, "实际落点权限错误 " + target);
            if (!allowed) {
                visit.expect(stack.getCount() == 1, "保护时吞了方块物品");
            }
        }

        /** 原版爆炸也不能破坏按钮、接线或承托面 */
        private void blast() {
            var level = visit.level;
            for (StationSignal signal : StationSignal.CALLS) {
                BlockPos pos = deck.button(signal);
                var before = level.getBlockState(pos);
                Vec3 point = Vec3.atCenterOf(pos);
                level.explode(null, point.x, point.y, point.z, 3, Level.ExplosionInteraction.TNT);
                visit.expect(level.getBlockState(pos) == before, "原版爆炸破坏了报台 " + signal);
                visit.expect(level.getBlockState(pos.below()).is(Blocks.GOLD_BLOCK), "按钮承托消失");
            }
        }

        /** 经原版玩家操作入口执行，确保事件与物品均经过场地保护 */
        private void press(BlockPos pos, Direction side, ItemStack stack) {
            var player = visit.player;
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
            player.gameMode.useItemOn(player, visit.level, stack, InteractionHand.MAIN_HAND, hit);
        }
    }
}
