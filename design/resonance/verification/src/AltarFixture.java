package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 用生存玩家能拿到的材料搭最小祭坛，不依赖回声谷的装饰台阶和晶芽 */
final class AltarFixture {
    static final BlockPos RETURN = new BlockPos(-20, 66, 11);
    private static final String[] COPPER = {
            "cut_copper", "waxed_exposed_cut_copper", "weathered_cut_copper", "waxed_oxidized_cut_copper"
    };

    /** 四角故意使用不同氧化状态，振荡器可以在任意边 */
    static void build(ServerLevel level, BlockPos center, Direction back) {
        level.setBlockAndUpdate(center, state("sapphirelogic_resonance:resonance_core"));
        int corner = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos edge = center.relative(side);
            level.setBlockAndUpdate(edge, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            BlockPos base = edge.relative(side.getClockWise());
            level.setBlockAndUpdate(base, state("minecraft:" + COPPER[corner]));
            level.setBlockAndUpdate(base.above(), state("sapphirelogic:sapphire_torch"));
            corner = corner + 1;
        }
        BlockState clock = state("sapphirelogic:amethyst_oscillator");
        clock = clock.setValue(BlockStateProperties.HORIZONTAL_FACING, back.getOpposite());
        level.setBlockAndUpdate(center.relative(back).above(), clock);
    }

    /** 使用与游戏内物品放置相同的注册对象 */
    static BlockState state(String name) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
        return block.defaultBlockState();
    }
}
