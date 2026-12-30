package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.DriveShaft;
import dev.sapphirelogic.resonance.content.engineering.MillWheel;
import dev.sapphirelogic.resonance.content.engineering.StoneMill;
import dev.sapphirelogic.resonance.content.engineering.WaterWheel;
import dev.sapphirelogic.resonance.content.power.SapphireDynamo;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** 相同种子、机位和水流下对照机械远景的稳定性。连续截图与计时安排在不同时段 */
final class MotionTrial implements TrialPlan {
    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final int BASE = 152;
    private static final int HEIGHT = 209;
    private static final int[] FRAMES = {165, 265, 401, 525, 1106, 1311};
    private final MinecraftServer server;
    private final WorksYard yard;
    private final FieldVisit visit;

    /** 全部设备在测试区由原版水流驱动，不修改转速或渲染状态 */
    MotionTrial(MinecraftServer server) {
        this.server = server;
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 一张近景和两张远景供快速确认机位 */
    @Override
    public int photo(int tick, int previous) {
        for (int moment : FRAMES) {
            if (previous < moment && tick >= moment && tick < moment + 9) {
                return moment;
            }
        }
        return 0;
    }

    /** 单轮正视图拍三个距离，最后记录密集轮组 */
    @Override
    public int film(int tick) {
        if (tick >= 152 && tick < 207) {
            return 1;
        }
        if (tick >= 256 && tick < 311) {
            return 2;
        }
        if (tick >= 391 && tick < 446) {
            return 3;
        }
        if (tick >= 1300 && tick < 1355) {
            return 4;
        }
        return 0;
    }

    /** 大轮单独验收完才建轮组，防止其投影遮挡下方机位 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
            face(HEIGHT, 20);
        }
        if (tick == 78) {
            largeWheel();
        }
        if (film(tick) != 0 || tick == 625 || tick == 771 || tick == 1146 || tick == 1292) {
            verifyView(tick);
        }
        if (tick == 133) {
            checkLarge();
            visit.command("tick rate 8");
        }
        if (tick == 210) {
            face(HEIGHT, 54);
        }
        if (tick == 315) {
            face(HEIGHT, 98);
        }
        if (tick == 450) {
            visit.command("tick rate 20");
            face(168, 40);
        }
        if (tick == 475) {
            wheelBank();
        }
        if (tick == 594) {
            countWheels();
        }
        if (tick == 625 || tick == 855 || tick == 1146) {
            FrameMeter.begin();
        }
        if (tick == 771) {
            FrameMeter.report("front", server.getTickTimesNanos());
            visit.command("tp @s 0.5 167 40.5 0 0");
        }
        if (tick == 1001) {
            FrameMeter.report("behind", server.getTickTimesNanos());
            face(168, 57);
        }
        if (tick == 1292) {
            FrameMeter.report("far", server.getTickTimesNanos());
            visit.command("tick rate 8");
        }
        if (tick == 1360) {
            visit.command("tick rate 20");
        }
        if (tick == 1380) {
            countWheels();
            return visit.report();
        }
        return false;
    }

    /** 意外走动、视角偏转或传送延迟会使对照失效，直接标记这次测量失败 */
    private void verifyView(int tick) {
        int height = HEIGHT;
        int distance = 20;
        if (tick >= 1100) {
            height = 168;
            distance = 57;
        } else if (tick >= 500) {
            height = 168;
            distance = 40;
        } else if (tick >= 315) {
            distance = 98;
        } else if (tick >= 210) {
            distance = 54;
        }
        var player = visit.player;
        double y = height + 0.5 - 1.62;
        boolean still = player.distanceToSqr(0.5, y, distance + 0.5) < 0.001;
        boolean facing = Math.abs(Math.abs(player.getYRot()) - 180) < 0.1;
        if (!still || !facing || Math.abs(player.getXRot()) > 0.1) {
            throw new IllegalStateException("压力测试机位已移动 " + tick + " " + player.position());
        }
    }

    /** 镜头和轮心同高，直视旋转平面以便逐帧比较 */
    private void face(int height, int distance) {
        double eye = height + 0.5 - 1.62;
        visit.command("tp @s 0.5 " + eye + " " + (distance + 0.5) + " 180 0");
    }

    /** 固定浅色背景，保留一股真实下落的水流 */
    private void largeWheel() {
        visit.command("fill -15 198 -4 15 219 3 minecraft:air");
        visit.command("fill -12 199 -3 12 219 -3 minecraft:light_gray_concrete");
        visit.command("fill -8 201 -2 8 201 2 minecraft:stone_bricks");
        var hub = new BlockPos(0, HEIGHT, 0);
        yard.machine(hub, MillWheel.LARGE_ID, Direction.SOUTH);
        var source = hub.west(5).above(7);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            yard.level.setBlock(source.relative(side), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        yard.level.setBlock(source, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        yard.level.scheduleTick(source, Fluids.WATER, 1);
    }

    /** 开拍前验证轮心真的在转 */
    private void checkLarge() {
        var pos = new BlockPos(0, HEIGHT, 0);
        int stage = yard.stage(pos);
        System.out.println("MOTION LARGE stage=" + stage);
        visit.expect(stage >= MachineBlock.FORWARD, "大轮未被水流驱动");
    }

    /** 每个小单元有一只水轮、一根轴、一台磨机和一台发电机 */
    private void wheelBank() {
        visit.command("fill -29 149 -5 26 191 3 minecraft:air");
        for (int row = 0; row < ROWS; row = row + 1) {
            int y = BASE + row * 5;
            visit.command("fill -28 " + (y - 2) + " -4 27 " + (y - 2) + " 1 minecraft:stone_bricks");
            for (int column = 0; column < COLUMNS; column = column + 1) {
                BlockPos center = hub(column, row);
                buildChannel(center);
                yard.machine(center, WaterWheel.ID, Direction.SOUTH);
                yard.machine(center.north(), DriveShaft.ID, Direction.SOUTH);
                yard.machine(center.north(2), StoneMill.ID, Direction.EAST);
                yard.machine(center.north(3), SapphireDynamo.ID, Direction.EAST);
            }
        }
    }

    /** 用一格深的水平水槽保证轮缘受力方向一致 */
    private void buildChannel(BlockPos center) {
        BlockPos bed = center.below();
        for (int side : new int[]{-1, 1}) {
            for (int offset = -2; offset <= 2; offset = offset + 1) {
                var wall = bed.offset(offset, 0, side);
                yard.level.setBlock(wall, Blocks.TUFF_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            }
            yard.level.setBlock(bed.east(3 * side), Blocks.TUFF_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        }
        yard.level.setBlock(bed.west(2), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** 记录实际工作的机器数量，不允许通过关闭机器获得更快的结果 */
    private void countWheels() {
        int spinning = 0;
        for (int column = 0; column < COLUMNS; column = column + 1) {
            for (int row = 0; row < ROWS; row = row + 1) {
                var center = hub(column, row);
                for (int step = 0; step < 4; step = step + 1) {
                    if (yard.stage(center.north(step)) >= MachineBlock.FORWARD) {
                        spinning = spinning + 1;
                    }
                }
            }
        }
        System.out.println("MOTION RUNNING " + spinning);
        visit.expect(spinning == ROWS * COLUMNS * 4, "轮组中有设备未运行");
    }

    /** 行间留出一格散热，柱间留出各自的水源 */
    private BlockPos hub(int column, int row) {
        return new BlockPos(column * 7 - 24, BASE + row * 5, 0);
    }
}
