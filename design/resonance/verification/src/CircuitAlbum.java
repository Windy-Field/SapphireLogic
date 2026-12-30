package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 在隔离的主世界拍摄矿样、台阶线路和四位译码，灯光由实际电路驱动 */
final class CircuitAlbum implements TrialPlan {
    private static final int RADIUS = 7;
    private static final int WALL_HEIGHT = 5;
    private static final BlockPos ORE = new BlockPos(-16, 180, 0);
    private static final BlockPos GATE = new BlockPos(0, 180, 0);
    private static final BlockPos CODEC = new BlockPos(16, 180, 0);
    private static final int[] FRAMES = {92, 116, 148, 176, 207, 236, 268, 296};
    private final FieldVisit visit;
    private final ServerLevel level;

    /** 三座展台互不通电，入口只用已打包的方块 */
    CircuitAlbum(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        level = server.overworld();
        EditionTrial.check(visit);
    }

    /** 先等区块和电平稳定，再依次切换到正面和侧面机位 */
    @Override
    public boolean advance(int tick) {
        if (tick == 16) {
            visit.command("gamemode spectator");
            visit.command("weather clear");
            visit.command("time set 2600");
            visit.command("tp @s 0.5 186 5.5 180 50");
        }
        if (tick == 56) {
            platform(GATE);
            platform(CODEC);
            rocks();
            wiring();
            decoder();
            visit.command("tp @s -16 180.15 4.15 180 17");
        }
        if (tick == 96) {
            visit.command("tp @s -17.4 180.05 3.8 -160 16");
        }
        if (tick == 121) {
            verifyGate(false);
            visit.command("tp @s 0.5 183.8 5.6 180 42");
        }
        if (tick == 151) {
            lever(1, true);
            visit.command("tp @s -1.2 183.4 5.5 -164 40");
        }
        if (tick == 178) {
            verifyGate(true);
            visit.command("tp @s 0.5 183.8 5.6 180 42");
        }
        if (tick == 211) {
            verifyDecoder();
            visit.command("tp @s 16.5 184.2 5.2 180 45");
        }
        if (tick == 241) {
            visit.command("tp @s 14 183.8 5.4 -155 43");
        }
        if (tick == 272) {
            visit.command("tp @s 16.5 184.8 2.65 180 69");
        }
        if (tick == 306) {
            verifyDecoder();
            return visit.report();
        }
        return false;
    }

    /** 每个机位只保留一张游戏原图 */
    @Override
    public int photo(int tick, int previous) {
        for (int frame : FRAMES) {
            if (tick >= frame && previous < frame) {
                return frame;
            }
        }
        return 0;
    }

    /** 浅色工作面衬出灭线，铜边和木框远离线路，避免干扰信号 */
    private void platform(BlockPos center) {
        var copper = BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:waxed_cut_copper"));
        for (int x = -RADIUS; x <= RADIUS; x = x + 1) {
            for (int z = -RADIUS; z <= RADIUS; z = z + 1) {
                var tile = Blocks.SMOOTH_STONE;
                if (Math.abs(x) > 5 || Math.abs(z) > 4) {
                    tile = Blocks.DARK_OAK_PLANKS;
                } else if (Math.abs(x) == 5 || Math.abs(z) == 4) {
                    tile = copper;
                }
                level.setBlockAndUpdate(center.offset(x, -1, z), tile.defaultBlockState());
            }
        }
        // 工作台背板挡住相邻场景，灯笼分列两侧，不占用任何输入端
        for (int along = -RADIUS; along <= RADIUS; along = along + 1) {
            wall(center.offset(along, 0, -6), Math.abs(along) == 5);
            if (along > -6) {
                wall(center.offset(-RADIUS, 0, along), along == 0);
                wall(center.offset(RADIUS, 0, along), along == 0);
            }
        }
        for (int x : new int[]{-5, 5}) {
            level.setBlockAndUpdate(center.offset(x, 0, -4), Blocks.LANTERN.defaultBlockState());
        }
    }

    /** 三面墙使用同样的木框，转到侧面时画面中也只保留当前的电路 */
    private void wall(BlockPos foot, boolean post) {
        for (int height = 0; height < WALL_HEIGHT; height = height + 1) {
            var trim = Blocks.DEEPSLATE_BRICKS;
            if (height == 0 || height == WALL_HEIGHT - 1) {
                trim = Blocks.DARK_OAK_PLANKS;
            }
            if (post) {
                trim = Blocks.SPRUCE_LOG;
            }
            level.setBlockAndUpdate(foot.above(height), trim.defaultBlockState());
        }
    }

    /** 同一矿壁左半是石头，右半是深板岩，两种蓝晶矿石并列在正中 */
    private void rocks() {
        for (int x = -8; x < 8; x = x + 1) {
            var rock = Blocks.STONE;
            if (x >= 0) {
                rock = Blocks.DEEPSLATE;
            }
            for (int y = -1; y < 6; y = y + 1) {
                level.setBlockAndUpdate(ORE.offset(x, y, -1), rock.defaultBlockState());
            }
            for (int z = 0; z < 7; z = z + 1) {
                level.setBlockAndUpdate(ORE.offset(x, -1, z), rock.defaultBlockState());
            }
        }
        for (int side : new int[]{-4, 3}) {
            for (int y = 0; y < 4; y = y + 1) {
                level.setBlockAndUpdate(ORE.offset(side, y, 0), Blocks.SPRUCE_LOG.defaultBlockState());
            }
            level.setBlockAndUpdate(ORE.offset(side, 0, 1), Blocks.LANTERN.defaultBlockState());
        }
        level.setBlockAndUpdate(ORE.west(2), Blocks.REDSTONE_ORE.defaultBlockState());
        level.setBlockAndUpdate(ORE.west(), state("sapphire_ore"));
        level.setBlockAndUpdate(ORE, state("deepslate_sapphire_ore"));
        level.setBlockAndUpdate(ORE.east(), Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState());
    }

    /** 两侧粉线各爬一格，分别接入与门的左右触点 */
    private void wiring() {
        for (int x = -2; x <= 2; x = x + 1) {
            for (int z = -2; z <= 0; z = z + 1) {
                level.setBlockAndUpdate(GATE.offset(x, 0, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(GATE.above(), state("and_gate"));
        level.setBlockAndUpdate(GATE.above().north(), state("sapphire_dust"));
        level.setBlockAndUpdate(GATE.above().north(2), state("sapphire_lamp"));
        for (int side : new int[]{-1, 1}) {
            for (int distance = 1; distance <= 2; distance = distance + 1) {
                level.setBlockAndUpdate(GATE.offset(side * distance, 1, 0), state("sapphire_dust"));
            }
            for (int z = 0; z <= 1; z = z + 1) {
                level.setBlockAndUpdate(GATE.offset(side * 3, 0, z), state("sapphire_dust"));
            }
            lever(side, side < 0);
        }
    }

    /** 两个开关同向摆放，便于对照接通前后的状态 */
    private void lever(int side, boolean on) {
        var control = state("sapphire_lever").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        control = control.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        level.setBlockAndUpdate(GATE.offset(3 * side, 0, 2), control.setValue(BlockStateProperties.POWERED, on));
    }

    /** 红石块沿三格粉送入强度 13，右侧支路单独演示单比特转换 */
    private void decoder() {
        level.setBlockAndUpdate(CODEC.west(4), Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int distance = 1; distance <= 3; distance = distance + 1) {
            level.setBlockAndUpdate(CODEC.west(distance), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        level.setBlockAndUpdate(CODEC.west().above(), state("sapphire_codec"));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var point = CODEC.west().relative(side);
            if (side != Direction.WEST) {
                level.setBlockAndUpdate(point, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
            level.setBlockAndUpdate(point.above(), state("sapphire_lamp"));
        }
        level.setBlockAndUpdate(CODEC.east(3).south(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(CODEC.east(3).south(), Blocks.REDSTONE_WIRE.defaultBlockState());
        level.setBlockAndUpdate(CODEC.east(3), state("signal_bridge"));
        level.setBlockAndUpdate(CODEC.east(3).north(), state("sapphire_dust"));
        level.setBlockAndUpdate(CODEC.east(3).north(2), state("sapphire_lamp"));
    }

    /** 与门及指示灯都应响应第二个开关 */
    private void verifyGate(boolean expected) {
        var gate = level.getBlockState(GATE.above());
        var lamp = level.getBlockState(GATE.above().north(2));
        visit.expect(gate.getValue(BlockStateProperties.POWERED) == expected, "台阶信号没有到达与门");
        visit.expect(lamp.getValue(BlockStateProperties.LIT) == expected, "与门输出灯不符");
        System.out.println("ALBUM AND output=" + gate.getValue(BlockStateProperties.POWERED));
    }

    /** 读回真实输出，防止把不稳定的灯光当成接线结果 */
    private void verifyDecoder() {
        var plate = CODEC.west().above();
        int strength = level.getBlockState(plate).getValue(BlockStateProperties.POWER);
        visit.expect(strength == 13, "编译码器读数错误 " + strength);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean high = level.getBlockState(plate.relative(side)).getValue(BlockStateProperties.LIT);
            visit.expect(high == (side != Direction.SOUTH), "译码位错误 " + side);
        }
        var lamp = level.getBlockState(CODEC.east(3).north(2));
        visit.expect(lamp.getValue(BlockStateProperties.LIT), "转换器输出没有通电");
        System.out.println("ALBUM CODEC strength=" + strength);
    }

    /** 通过注册表取得实际方块，缺少素材时停止拍摄 */
    private BlockState state(String name) {
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
        if (block == Blocks.AIR) {
            throw new IllegalStateException("未注册的蓝晶器件 " + name);
        }
        return block.defaultBlockState();
    }
}
