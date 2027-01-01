package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.arena.ArenaBinding;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.minecraft.core.registries.BuiltInRegistries;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/** 在当前游戏版本的隔离测试服中验证村落、三座自然场地及其守卫 */
public final class ExpeditionCheck {
    private static final int SEARCH_RADIUS = 20;
    private static final int VILLAGE_RADIUS = 3;
    private static final int GUARD_RADIUS = 2;
    private static final int RESIDENT_TICKS = 40;
    private static final int UNLOAD_TICKS = 140;
    private static final ArenaKind[] SITES = {ArenaKind.STATION, ArenaKind.CLOCK, ArenaKind.FORGE};

    /** 测试服每次都从全新世界开始，保证检查的是自然建筑 */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void visit(GameTestHelper game) {
        var server = game.getLevel().getServer();
        ServerLevel valley = server.getLevel(Passage.VALLEY);
        if (valley == null) {
            throw new IllegalStateException("找不到谐振界");
        }
        if (!server.getWorldData().worldGenOptions().generateStructures()) {
            throw new IllegalStateException("测试服未开启自然结构");
        }
        game.onEachTick(new DayCheck(valley));
        game.onEachTick(new Journey(game, valley));
    }

    /** 每刻只请求一个区块，完成当前地标检查后释放该区域的强制加载票 */
    private static final class Journey implements Runnable {
        private final GameTestHelper game;
        private final ServerLevel level;
        private int next;
        private int column;
        private int row;
        private int waiting;
        private int unloading;
        private int radius = VILLAGE_RADIUS;
        private BlockPos position = BlockPos.ZERO;
        private ChunkPos center = new ChunkPos(position);
        private ArenaKind kind;

        /** 从回声谷开始，之后依次查找三个挑战场地 */
        Journey(GameTestHelper game, ServerLevel level) {
            this.game = game;
            this.level = level;
        }

        /** 原版会先放置建筑再载入实体，给守卫留出完成身份核验的时间 */
        @Override
        public void run() {
            if (unloading > 0) {
                unloading = unloading - 1;
                if (unloading == 0) {
                    level.getDataStorage().save();
                    game.succeed();
                }
                return;
            }
            if (row <= 2 * radius) {
                loadNext();
                return;
            }
            if (waiting < RESIDENT_TICKS) {
                waiting = waiting + 1;
                return;
            }
            if (kind == null) {
                village();
            } else {
                guard();
            }
            release();
            if (next == SITES.length) {
                // 最后一个区域释放后仍有区块在完成光照和生成，先让原版正常运行几秒再停服
                unloading = UNLOAD_TICKS;
                return;
            }
            locate(SITES[next]);
            next = next + 1;
        }

        /** 逐行加载建筑涉及的区块，避免同一刻同步生成整个测试地图 */
        private void loadNext() {
            int x = center.x + column - radius;
            int z = center.z + row - radius;
            level.setChunkForced(x, z, true);
            column = column + 1;
            if (column > 2 * radius) {
                column = 0;
                row = row + 1;
            }
        }

        /** 测试区域离场后和玩家自然离场一样可以卸载 */
        private void release() {
            for (int x = center.x - radius; x <= center.x + radius; x = x + 1) {
                for (int z = center.z - radius; z <= center.z + radius; z = z + 1) {
                    level.setChunkForced(x, z, false);
                }
            }
        }

        /** 核对建造和补给两个独立完成标记，避免函数只执行到第一座房屋 */
        private void village() {
            var server = level.getServer();
            var source = server.createCommandSourceStack().withLevel(level);
            server.getCommands().performPrefixedCommand(source, "function sapphirelogic:resonance/echo_vale/prepare");
            var storage = server.getCommandStorage().get(ResourceLocation.tryParse("sapphirelogic:echo_vale"));
            if (!storage.getBoolean("ready") || !storage.getBoolean("chests_v1")) {
                throw new IllegalStateException("回声谷未完成建造或补给");
            }
            System.out.println("PORT VILLAGE ready");
            var dynamo = place("sapphire_dynamo", new BlockPos(0, 160, 0));
            var motor = place("sapphire_motor", new BlockPos(3, 160, 0));
            PowerCheck.exchange(level, dynamo, motor);
            level.removeBlock(dynamo.getBlockPos(), false);
            level.removeBlock(motor.getBlockPos(), false);
        }

        /** 测试的两台机器放在空中，离开前拆除，避免改变正式村落 */
        private PowerUnit place(String name, BlockPos point) {
            var block = BuiltInRegistries.BLOCK.get(ValleyBlocks.id(name));
            if (!level.isEmptyBlock(point) || !level.setBlockAndUpdate(point, block.defaultBlockState())) {
                throw new IllegalStateException("测试机位不可用 " + point);
            }
            if (!(level.getBlockEntity(point) instanceof PowerUnit unit)) {
                throw new IllegalStateException("机器没有创建正确的方块实体 " + name);
            }
            return unit;
        }

        /** 按原版定位流程读世界结构引用，不写死坐标 */
        private void locate(ArenaKind destination) {
            var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            var site = structures.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, destination.structure));
            var generator = level.getChunkSource().getGenerator();
            var target = generator.findNearestMapStructure(level, HolderSet.direct(site), BlockPos.ZERO, SEARCH_RADIUS, false);
            if (target == null) {
                throw new IllegalStateException("没有找到自然生成的建筑 " + destination.structure);
            }
            kind = destination;
            position = target.getFirst();
            center = new ChunkPos(position);
            radius = GUARD_RADIUS;
            row = 0;
            column = 0;
            waiting = 0;
            System.out.println("PORT SITE " + kind + " " + position);
        }

        /** 核对每个场地只有一位原生守卫，确认场地保护和禁止重复召唤的规则 */
        private void guard() {
            AABB region = new AABB(position).inflate(34, 380, 34);
            var bosses = level.getEntitiesOfClass(ArenaGuardian.class, region);
            if (bosses.size() != 1) {
                throw new IllegalStateException(kind + " 守卫数量异常 " + bosses.size());
            }
            ArenaGuardian boss = bosses.get(0);
            var site = ArenaSite.at(level, boss.blockPosition());
            if (site == null || site.kind != kind || !ChallengeSite.protectedAt(level, site.center.below())) {
                throw new IllegalStateException(kind + " 场地边界或地板保护异常");
            }
            if (!boss.binding().official() || boss.binding().kind() != kind || boss.getHealth() != boss.getMaxHealth()) {
                throw new IllegalStateException(kind + " 守卫身份或生命异常 " + boss.getHealth());
            }
            if (kind == ArenaKind.STATION) {
                if (!(boss instanceof Listener) || boss.getHealth() != Listener.HEALTH || boss.getType().canSummon()) {
                    throw new IllegalStateException("报务员的初始血量或召唤条件错误");
                }
                StationWalls.check(level, site);
            }
            var copy = boss.getType().create(level);
            if (copy == null) {
                throw new IllegalStateException("无法检查非原生守卫");
            }
            copy.moveTo(boss.position());
            if (!ArenaBinding.blocked(level, copy) || level.addFreshEntity(copy)) {
                throw new IllegalStateException("场地允许加入额外守卫 " + kind);
            }
            System.out.println("PORT GUARD " + kind + " " + boss.blockPosition() + " health=" + boss.getHealth());
        }
    }
}
