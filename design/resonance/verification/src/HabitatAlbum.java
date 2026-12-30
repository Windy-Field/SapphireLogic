package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;

/** 在采样用的原生花丛旁临时摆拍三种生物，不改变植被或地貌，也不把摆拍计入刷怪测试 */
final class HabitatAlbum implements TrialPlan {
    private static final int LENGTH = 226;
    private static final int[] SHOTS = {102, 137, 172, 204};
    private static final String[] SPECIES = {"bellfinch", "reedback", "gale_kite"};
    private static final double[] HEIGHT = {1.1, 0, 3.7};
    private static final double[] DISTANCE = {1.25, 1.37, 2.25};
    private final FieldVisit visit;
    private BlockPos patch;

    /** 只在试验副本内工作，使用密度采样的三个固定机位 */
    HabitatAlbum(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 各群系拍摄一组近景、侧面和带背景的全身照 */
    @Override
    public int photo(int tick, int previous) {
        int start = tick - (tick - 20) % LENGTH;
        for (int shot : SHOTS) {
            int moment = start + shot;
            if (tick >= moment && previous < moment && tick < moment + 8) {
                return moment;
            }
        }
        return 0;
    }

    /** 先让所处群系加载完成，最后只移除临时摆放的个体 */
    @Override
    public boolean advance(int tick) {
        if (tick < 20) {
            return false;
        }
        int index = (tick - 20) / LENGTH;
        int now = (tick - 20) % LENGTH;
        if (index >= SPECIES.length) {
            return visit.report();
        }
        if (now == 0) {
            patch = FrontierWalk.reference(index);
            visit.command("gamemode spectator");
            visit.command("weather clear");
            visit.command("time of sapphirelogic:resonance set 1000");
            visit.command("execute in sapphirelogic:resonance run tp @s " + patch.getX() + " 104 " + patch.getZ());
        }
        if (now == 68) {
            if (index == 1) {
                patch = shore();
            }
            visit.pose(SPECIES[index], patch.getX() + 0.5, patch.getY() + HEIGHT[index], patch.getZ() + 0.5, 10);
            visit.command("data merge entity @e[tag=vale_photo,limit=1] {NoGravity:1b}");
            view(index, 0.48, 0.5, 1.23);
        }
        if (now == 112) {
            view(index, -0.82, 0.73, 1.06);
        }
        if (now == 144) {
            view(index, 0.78, 0.66, 1.56);
        }
        if (now == 178) {
            visit.command("time of sapphirelogic:resonance set 11200");
            view(index, 0.28, 0.39, 1.08);
        }
        if (now == 215) {
            visit.command("kill @e[tag=vale_photo]");
        }
        return false;
    }

    /** 寻找水边未被草丛遮住的实心地面，避免把龟直接放在芦苇里 */
    private BlockPos shore() {
        int waterline = visit.level.getSeaLevel() - 1;
        for (var column : BlockPos.spiralAround(patch, 42, Direction.EAST, Direction.SOUTH)) {
            BlockPos point = column.atY(waterline);
            if (!visit.level.getBlockState(point).is(Blocks.WATER)) {
                continue;
            }
            for (var edge : Direction.Plane.HORIZONTAL) {
                BlockPos land = point.relative(edge);
                for (int step = 1; step <= 3; step = step + 1) {
                    BlockPos feet = land.above(step);
                    if (beach(feet)) {
                        return feet;
                    }
                }
            }
        }
        throw new IllegalStateException("附近没有空旷的湖岸");
    }

    /** 直接检查水边三格的地面，避免把高空岛屿当成岸边 */
    private boolean beach(BlockPos point) {
        var ground = visit.level.getBlockState(point.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.SAND) && !ground.is(Blocks.GRAVEL)) {
            return false;
        }
        for (int step = 0; step <= 2; step = step + 1) {
            if (!visit.level.isEmptyBlock(point.south(step))) {
                return false;
            }
        }
        return true;
    }

    /** 视线朝向躯干中心，留出两侧翅膀和尾羽的空间 */
    private void view(int index, double across, double rise, double back) {
        double x = patch.getX() + 0.5;
        double y = patch.getY() + HEIGHT[index] + 0.32;
        double z = patch.getZ() + 0.5;
        double distance = DISTANCE[index];
        String location = (x + across * distance) + " " + (y + rise - 1.62) + " " + (z + back * distance);
        double yaw = Math.toDegrees(Math.atan2(across, -back));
        double pitch = Math.toDegrees(Math.atan2(rise, Math.hypot(across, back) * distance));
        visit.command("tp @s " + location + " " + yaw + " " + pitch);
    }
}
