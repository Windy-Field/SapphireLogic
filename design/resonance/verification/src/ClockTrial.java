package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.wire.WirePort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 八个同型号振荡器并排测试，改档和启停走玩家的右键逻辑 */
final class ClockTrial {
    private static final int[] PERIODS = {2, 4, 8, 10, 20, 40, 80, 160};
    private final ServerLevel level;
    private final ServerPlayer player;
    private final Block clock = block("amethyst_oscillator");
    private final Block wire = block("sapphire_dust");
    private int errors;

    /** 只操作独立测试区，时间按真实游戏刻计数 */
    ClockTrial(ServerLevel level, ServerPlayer player) {
        this.level = level;
        this.player = player;
    }

    /** 按每档周期逐刻核实高低电平、正面和侧面以及关机后的状态 */
    void measure(int time) {
        for (int index = 0; index < PERIODS.length; index = index + 1) {
            BlockPos pos = new BlockPos(index * 4, 12, 1);
            if (time == 0) {
                install(pos, index);
            } else if (time == 336) {
                click(pos, true);
            } else {
                boolean expected = time < 336 && (time - 1) % PERIODS[index] < PERIODS[index] / 2;
                check(pos, expected, time);
            }
        }
    }

    /** 所有实测差异都将导致验收失败 */
    boolean complete() {
        System.out.println("DAWN OSCILLATOR periods=8 errors=" + errors);
        return errors == 0;
    }

    /** 粉线与振荡器前方接触，其余各面保持隔离 */
    private void install(BlockPos pos, int index) {
        BlockPos front = pos.north();
        level.setBlock(front.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(front.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(pos, clock.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(front, wire.defaultBlockState(), Block.UPDATE_ALL);
        int clicks = (index + PERIODS.length - 4) % PERIODS.length;
        for (int step = 0; step < clicks; step = step + 1) {
            click(pos, false);
        }
        click(pos, true);
    }

    /** 恢复原来的潜行状态，避免影响之后的床和传送台 */
    private void click(BlockPos pos, boolean crouch) {
        boolean previous = player.isShiftKeyDown();
        player.setShiftKeyDown(crouch);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.getBlockState(pos).useWithoutItem(level, player, hit);
        player.setShiftKeyDown(previous);
    }

    /** 记录真实的方块状态，蓝晶时钟不应给原版红石供电 */
    private void check(BlockPos pos, boolean high, int time) {
        BlockState state = level.getBlockState(pos);
        WirePort port = (WirePort) state.getBlock();
        boolean front = port.outputs(state, Direction.NORTH);
        boolean side = port.outputs(state, Direction.EAST);
        boolean line = level.getBlockState(pos.north()).getValue(BlockStateProperties.POWERED);
        if (front != high || side || line != high || state.isSignalSource()) {
            errors = errors + 1;
            if (errors <= 3) {
                System.out.println("DAWN WAVE " + time + " " + pos + " expected=" + high
                        + " front=" + front + " wire=" + line + " side=" + side);
            }
        }
    }

    /** 使用正常注册的蓝晶方块 */
    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("sapphirelogic", path));
    }
}
