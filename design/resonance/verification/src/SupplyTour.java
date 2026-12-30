package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.HashMap;
import java.util.Map;

/** 在临时世界实测原版结构规则和两个固定入口的补给，所有采样都在内存里进行 */
final class SupplyTour implements TrialPlan {
    private static final int SIDE = 64;
    private static final int SAMPLES = SIDE * SIDE;
    private static final double TOLERANCE = 0.025;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private final Map<BlockPos, Block> original = new HashMap<>();
    private int stage;
    private int arrival;

    /** 每次在单独创建的测试世界取样 */
    SupplyTour(MinecraftServer server) {
        this.server = server;
        visit = new FieldVisit(server, false);
    }

    /** 在固定站拍下两种新外观，等周围的区块和光照加载完再取景 */
    @Override
    public int photo(int tick, int previous) {
        if (arrival == 0) {
            return 0;
        }
        int elapsed = tick - arrival;
        for (int shot : new int[]{50, 108, 166}) {
            if (previous < shot && elapsed >= shot && elapsed < shot + 10) {
                return shot;
            }
        }
        return 0;
    }

    /** 从回声谷到潮汐站，逐一检查首次发放和重访时的补给 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("function sapphirelogic:resonance/land");
            stage = 1;
        }
        if (tick > 800) {
            throw new IllegalStateException("固定入口未完成建造 " + stage);
        }
        if (stage == 1 && ready("echo_vale")) {
            var frame = new SiteFrame(new BlockPos(0, 67, 0), Rotation.NONE);
            CacheCheck.village(visit, frame);
            sample("echo_village", Blocks.SPRUCE_PLANKS, 1.0 / 3);
            sample("sky_dock", Blocks.SPRUCE_PLANKS, 0.2);
            sample("tide_station", Blocks.DARK_PRISMARINE, 0.2);
            verifyReturn("echo_vale", frame, -23, 49, -24, 26, -4, 9);
            visit.command("function sapphirelogic:resonance/enter");
            stage = 2;
        }
        if (stage == 2 && ready("tide_station")) {
            var frame = new SiteFrame(new BlockPos(0, 268, 0), Rotation.NONE);
            CacheCheck.station(visit, frame);
            CacheCheck.inspect(visit, frame.at(0, -1, 25), "south_bridge", Blocks.DARK_PRISMARINE);
            CacheCheck.inspect(visit, frame.at(25, -1, 0), "east_bridge", Blocks.DARK_PRISMARINE);
            CacheCheck.inspect(visit, frame.at(-25, -1, 0), "west_bridge", Blocks.DARK_PRISMARINE);
            verifyReturn("tide_station", frame, -55, 53, -31, 44, -10, 5);
            visit.command("gamemode spectator");
            visit.command("time of sapphirelogic:resonance set 3000");
            arrival = tick;
            stage = 3;
        }
        if (stage == 3) {
            return islands(tick - arrival);
        }
        return false;
    }

    /** 先看月牙的迎光面，再沿着两座新岛之间的航线看垂花和整座站区 */
    private boolean islands(int elapsed) {
        var frame = new SiteFrame(new BlockPos(0, 268, 0), Rotation.NONE);
        if (elapsed == 0) {
            visit.command("tp @s " + frame.pose(-20, 11, -7, -25, 10, -24));
        }
        if (elapsed == 58) {
            visit.command("tp @s " + frame.pose(39, 8, -41, 28, 6, -24));
        }
        if (elapsed == 116) {
            visit.command("tp @s " + frame.pose(4, 25, -61, 0, 8, -14));
        }
        if (elapsed >= 180) {
            return visit.report();
        }
        return false;
    }

    /** 建造结束后必须同时留下旧版补给标记，防止补发函数填回空位 */
    private boolean ready(String area) {
        var record = server.getCommandStorage().get(Identifier.parse("sapphirelogic:" + area));
        if (!record.getBooleanOr("ready", false)) {
            return false;
        }
        visit.expect(record.getBooleanOr("chests_v1", false), "没有保存首次补给记录 " + area);
        return true;
    }

    /** 重复执行两个可能放箱子的入口，核对已有方块全部保持原状 */
    private void verifyReturn(String area, SiteFrame frame, int west, int east, int north, int south,
                              int lower, int upper) {
        original.clear();
        var start = frame.at(west, lower, north);
        var end = frame.at(east, upper, south);
        for (BlockPos pos : BlockPos.betweenClosed(start, end)) {
            var state = visit.level.getBlockState(pos);
            if (!state.isAir()) {
                original.put(pos.immutable(), state.getBlock());
            }
        }
        String prefix = "function sapphirelogic:resonance/treasure/";
        for (int attempt = 0; attempt < 12; attempt = attempt + 1) {
            visit.command(prefix + "first_" + area);
            visit.command(prefix + area);
        }
        for (var entry : original.entrySet()) {
            var block = visit.level.getBlockState(entry.getKey());
            if (!block.is(entry.getValue())) {
                throw new IllegalStateException("重访改变了原始建筑 " + area + " " + entry.getKey());
            }
        }
        System.out.println("SUPPLIES revisit stable " + area + " blocks=" + original.size());
    }

    /** 读取游戏实际加载的处理器，同一世界坐标计算两次，核对方块与附加数据 */
    private void sample(String area, Block filling, double expected) {
        var id = Identifier.parse("sapphirelogic:supplies/" + area);
        var registry = visit.level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST);
        var key = ResourceKey.create(Registries.PROCESSOR_LIST, id);
        var processors = registry.getOrThrow(key).value().list();
        var processor = processors.getFirst();
        var settings = new StructurePlaceSettings();
        var chestId = Identifier.parse("minecraft:waxed_weathered_copper_chest");
        var chest = BuiltInRegistries.BLOCK.getValue(chestId);
        var tag = new CompoundTag();
        tag.putString("LootTable", "sapphirelogic:chests/resonance/sky_dock");
        int found = 0;
        for (int index = 0; index < SAMPLES; index = index + 1) {
            int x = index % SIDE - SIDE / 2;
            int z = index / SIDE - SIDE / 2;
            var point = new BlockPos(x, 160 + index % 31, z);
            var input = new StructureBlockInfo(point, chest.defaultBlockState(), tag);
            var first = processor.processBlock(visit.level, BlockPos.ZERO, BlockPos.ZERO, point, input, settings);
            var again = processor.processBlock(visit.level, BlockPos.ZERO, BlockPos.ZERO, point, input, settings);
            if (first == null || !first.equals(again)) {
                throw new IllegalStateException("同一坐标的结果发生变化 " + point);
            }
            if (first.state().is(chest) && tag.equals(first.nbt())) {
                found = found + 1;
            } else if (!first.state().is(filling) || first.nbt() != null && !first.nbt().isEmpty()) {
                throw new IllegalStateException("空柜位残留箱子数据 " + point);
            }
        }
        double rate = (double) found / SAMPLES;
        visit.expect(Math.abs(rate - expected) < TOLERANCE, "实际补给率偏离设计 " + area + " " + rate);
        System.out.println("SUPPLIES sample " + area + " boxes=" + found + "/" + SAMPLES + " rate=" + rate);
    }
}
