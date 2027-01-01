package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.plant.WildCrop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 逐个寻找新群系的自然植株，拍摄后在原处试采和补种 */
final class FrontierWalk implements TrialPlan, Predicate<Holder<Biome>> {
    private static final int INTERVAL = 410;
    private static final int START = 25;
    private static final int[] SHOTS = {156, 228, 298, 367};
    // 固定种子第一次观测到的地面坐标，便于逐格对比植物密度变化
    private static final BlockPos[] REFERENCE = {
            new BlockPos(1505, 75, -1615), new BlockPos(1668, 67, -1669), new BlockPos(1461, 77, -1476)
    };
    private static final Garden[] GARDENS = {
            new Garden("dusk_glade", "dusk_bell", 70),
            new Garden("amber_fen", "amber_reed", 65),
            new Garden("wind_terraces", "windplume", 85)
    };
    private final FieldVisit visit;
    private ResourceKey<Biome> biome;
    private Block plant;
    private BlockPos anchor;
    private BlockPos patch;
    private BlockPos camera;
    private Garden garden;

    /** 实景图和密度对比沿用同一片野生花丛 */
    static BlockPos reference(int index) {
        return REFERENCE[index];
    }

    /** 使用全新隔离世界，所有地形和第一株植物都来自正常生成 */
    FrontierWalk(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 群系、对应的野生植物和采样高度 */
    private static final class Garden {
        private final String name;
        private final String plant;
        private final int height;

        /** 把群系名与要寻找的植物配对，高度用于确定搜索起点 */
        private Garden(String name, String plant, int height) {
            this.name = name;
            this.plant = plant;
            this.height = height;
        }
    }

    /** 交给原版定位查询的目标条件 */
    @Override
    public boolean test(Holder<Biome> candidate) {
        return candidate.is(biome);
    }

    /** 先加载附近区块，再找实际花丛，最后用一株植物完成采收测试 */
    @Override
    public boolean advance(int tick) {
        if (tick < START) {
            return false;
        }
        int index = (tick - START) / INTERVAL;
        int time = (tick - START) % INTERVAL;
        if (index == GARDENS.length) {
            return visit.report();
        }
        if (time == 0) {
            garden = GARDENS[index];
            visit.command("gamemode spectator");
            visit.command("weather clear");
            visit.command("time of sapphirelogic:resonance set 1800");
            locate();
        }
        if (time == 105) {
            patch = findPatch();
            camera = patch;
            if (visit.level.getSeed() == 1324) {
                camera = reference(index);
            }
            view(-17, 21, 24, 0, 0);
        }
        if (time == 175) {
            view(3, 2, 5, 0, 0);
        }
        if (time == 247) {
            camera = patch;
            view(-8, 4, -10, 0, 0);
        }
        if (time == 316) {
            if (visit.level.getSeed() == 1324) {
                camera = reference(index);
            }
            visit.command("time of sapphirelogic:resonance set 12900");
            view(6, 5, 11, 0, 0);
        }
        if (time == 380) {
            harvest();
        }
        return false;
    }

    /** 同一份拍摄计划按群系顺序循环，所有画面使用游戏原始渲染 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < START) {
            return 0;
        }
        int begin = tick - (tick - START) % INTERVAL;
        for (int local : SHOTS) {
            int due = begin + local;
            if (tick >= due && previous < due && tick < due + 10) {
                return due;
            }
        }
        return 0;
    }

    /** 在远离固定入口的地点查找，避免把教学站的景观当作野外植物 */
    private void locate() {
        var key = Identifier.parse("sapphirelogic:" + garden.name);
        biome = ResourceKey.create(Registries.BIOME, key);
        plant = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic_resonance:" + garden.plant));
        var origin = new BlockPos(1520, garden.height, -1536);
        var found = visit.level.findClosestBiome3d(this, origin, 3200, 18, 48);
        if (found == null || !(plant instanceof WildCrop)) {
            throw new IllegalStateException("无法定位群系或缺少植物 " + garden.name);
        }
        anchor = found.getFirst();
        System.out.println("FRONTIER BIOME " + garden.name + " " + anchor);
        String destination = anchor.getX() + " 119 " + anchor.getZ() + " 0 76";
        visit.command("execute in sapphirelogic:resonance run tp @s " + destination);
    }

    /** 只记录自然生成在本群系的成熟植株，选择周围也有同类的一片 */
    private BlockPos findPatch() {
        var level = visit.level;
        List<BlockPos> plants = new ArrayList<>();
        for (BlockPos column : BlockPos.spiralAround(anchor, 50, Direction.EAST, Direction.SOUTH)) {
            int x = column.getX();
            int z = column.getZ();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > 118) {
                y = 114;
                while (y > 60 && level.isEmptyBlock(new BlockPos(x, y, z))) {
                    y = y - 1;
                }
            }
            BlockPos pos = new BlockPos(x, y, z);
            var state = level.getBlockState(pos);
            if (state.is(plant) && state.getValue(WildCrop.AGE) == WildCrop.RIPE && test(level.getBiome(pos))) {
                plants.add(pos);
            }
        }
        if (plants.isEmpty()) {
            throw new IllegalStateException("自然生成区没有成熟植株 " + garden.plant);
        }
        int best = -1;
        BlockPos center = plants.getFirst();
        for (BlockPos candidate : plants) {
            int count = 0;
            for (BlockPos neighbor : plants) {
                if (candidate.closerThan(neighbor, 7)) {
                    count = count + 1;
                }
            }
            if (count > best) {
                best = count;
                center = candidate;
            }
        }
        System.out.println("FRONTIER PLANTS " + garden.plant + " count=" + plants.size() + " center=" + center);
        return center;
    }

    /** 测试同一株植物的采摘、防止重复掉落、施肥和正常挖掘 */
    private void harvest() {
        var level = visit.level;
        visit.command("gamemode creative");
        var hit = new BlockHitResult(Vec3.atCenterOf(patch), Direction.UP, patch, false);
        BlockState ripe = level.getBlockState(patch);
        var action = ripe.useWithoutItem(level, visit.player, hit);
        visit.expect(action.consumesAction(), "成熟植株不能采收");
        BlockState stem = level.getBlockState(patch);
        visit.expect(stem.getValue(WildCrop.AGE) == 1, "采收没有留根");
        visit.expect(!stem.useWithoutItem(level, visit.player, hit).consumesAction(), "重复采收");
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 2);
        visit.expect(BoneMealItem.growCrop(meal, level, patch), "骨粉无效");
        visit.expect(level.getBlockState(patch) == ripe, "施肥后未成熟");
        visit.expect(!BoneMealItem.growCrop(meal, level, patch), "成熟后仍然消耗骨粉");
        level.destroyBlock(patch, true, visit.player);
        int drops = 0;
        for (var item : level.getEntitiesOfClass(ItemEntity.class, new AABB(patch).inflate(2))) {
            if (item.getItem().is(plant.asItem())) {
                drops = drops + item.getItem().getCount();
            }
        }
        visit.expect(drops == 2, "采收和挖掘应各掉落一株 " + drops);
        level.setBlock(patch, plant.defaultBlockState(), Block.UPDATE_ALL);
        visit.expect(level.getBlockState(patch).getValue(WildCrop.AGE) == 0, "移栽没有回到幼苗");
        System.out.println("FRONTIER HARVEST " + garden.plant + " drops=" + drops + " meal=" + meal.getCount());
        visit.command("gamemode spectator");
    }

    /** 以花丛为中心记录视线，镜头和玩家脚下共用同一地面 */
    private void view(int x, int y, int z, int aimX, int aimZ) {
        var frame = new SiteFrame(camera, net.minecraft.world.level.block.Rotation.NONE);
        visit.command("tp @s " + frame.pose(x, y, z, aimX, 0, aimZ));
    }
}
