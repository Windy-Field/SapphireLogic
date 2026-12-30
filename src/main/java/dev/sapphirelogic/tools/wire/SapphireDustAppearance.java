package dev.sapphirelogic.tools.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 蓝晶线的两种外观，关闭时保持深蓝，激活后才有晶粒扬起 */
public final class SapphireDustAppearance {
    public static final int OFF_COLOR = 0xFF233C82;
    public static final int ON_COLOR = 0xFF1B84F5;
    private static final int LIGHT = 7;
    private static final float CHANCE = 0.18F;
    private static final double SURFACE_HEIGHT = 0.05;
    private static final double HALF_LINE = 0.42;
    private static final DustParticleOptions GRAIN = WirePlatform.grain();

    /** 下层或上层的蓝晶粉带电时才发光，红石粉的强度不计入蓝晶亮度 */
    static boolean lit(BlockState state) {
        if (state.getValue(SapphireWireBlock.POWERED)) {
            return true;
        }
        return state.getBlock() instanceof CrossingBlock && CrossingBlock.exposed(state);
    }

    /** 方块亮度与表面的发光效果共用一份通电判断 */
    static int light(BlockState state) {
        if (lit(state)) {
            return LIGHT;
        }
        return 0;
    }

    /** 只在激活的线路上偶尔生成一粒原版细粉 */
    public static void showGrain(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SapphireWireBlock.POWERED)) {
            return;
        }
        if (random.nextFloat() >= CHANCE) {
            return;
        }

        // 沿已有的线路挑一个位置，选到空白方向时留在中央
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        RedstoneSide connection = state.getValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(side));
        double distance = 0;
        if (connection.isConnected()) {
            distance = random.nextDouble() * HALF_LINE;
        }
        double x = pos.getX() + 0.5 + side.getStepX() * distance;
        double y = pos.getY() + SURFACE_HEIGHT;
        double z = pos.getZ() + 0.5 + side.getStepZ() * distance;
        level.addParticle(GRAIN, x, y, z, 0, 0, 0);
    }

    /** 根据安装面把蓝色粒子移到火把顶端 */
    public static void torchParticle(Level level, BlockPos pos, Direction back, RandomSource random) {
        double height = 0.7;
        if (back != Direction.DOWN) {
            height = 0.92;
        }
        double x = pos.getX() + 0.5 + back.getStepX() * 0.27;
        double z = pos.getZ() + 0.5 + back.getStepZ() * 0.27;
        double y = pos.getY() + height + random.nextDouble() * 0.08;
        level.addParticle(GRAIN, x, y, z, 0, 0, 0);
    }
}
