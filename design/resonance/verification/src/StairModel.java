package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 读取游戏实际载入的建筑模板，避免试验用的复制品漏掉后添的灯笼或横梁 */
final class StairModel {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final List<BlockPos> stairs = new ArrayList<>();
    private final String name;

    /** 将模板的方块编号还原为本次运行的方块状态 */
    StairModel(ServerLevel level, Identifier id) {
        name = id.getPath();
        StructureTemplate template = level.getStructureTemplateManager().get(id).orElseThrow();
        CompoundTag root = template.save(new CompoundTag());
        ListTag palette = root.getListOrEmpty("palette");
        List<BlockState> states = new ArrayList<>();
        var registry = level.registryAccess().lookupOrThrow(Registries.BLOCK);
        for (int index = 0; index < palette.size(); index = index + 1) {
            states.add(NbtUtils.readBlockState(registry, palette.getCompoundOrEmpty(index)));
        }
        ListTag entries = root.getListOrEmpty("blocks");
        for (int index = 0; index < entries.size(); index = index + 1) {
            CompoundTag entry = entries.getCompoundOrEmpty(index);
            BlockState state = states.get(entry.getIntOr("state", -1));
            if (!state.isAir()) {
                add(position(entry.getListOrEmpty("pos")), state);
            }
        }
    }

    /** 从低到高寻找连续的通行楼梯，石桥每两格才升一级 */
    void test(StairWalker walker) {
        int lanes = 0;
        for (BlockPos first : stairs) {
            Direction facing = state(first).getValue(StairBlock.FACING);
            int gap = spacing(first, facing);
            if (gap == 0) {
                continue;
            }
            BlockPos previous = first.relative(facing, -gap).below();
            if (continues(previous, facing)) {
                continue;
            }
            int steps = 1;
            while (continues(first.relative(facing, steps * gap).above(steps), facing)) {
                steps = steps + 1;
            }
            walker.walk(this, first, facing, steps, gap);
            lanes = lanes + 1;
        }
        System.out.println("STAIR MODEL " + name + " candidates=" + stairs.size() + " lanes=" + lanes);
    }

    /** 未填写的位置是空气 */
    BlockState state(BlockPos pos) {
        return blocks.getOrDefault(pos, AIR);
    }

    /** 在日志中区分同名材料所在的不同建筑 */
    String name() {
        return name;
    }

    /** 铜楼梯是屋顶，倒放楼梯是梁托或拱肩，不将它们误认为登楼踏步 */
    private void add(BlockPos pos, BlockState state) {
        blocks.put(pos, state);
        if (!state.is(Blocks.SPRUCE_STAIRS) && !state.is(Blocks.STONE_BRICK_STAIRS)
                && !state.is(Blocks.DEEPSLATE_BRICK_STAIRS)) {
            return;
        }
        if (state.getValue(StairBlock.HALF) == Half.BOTTOM) {
            stairs.add(pos);
        }
    }

    /** 同一排楼梯间允许夹一个水平的桥面方块 */
    private int spacing(BlockPos first, Direction facing) {
        for (int gap = 1; gap <= 2; gap = gap + 1) {
            if (continues(first.relative(facing, gap).above(), facing)) {
                return gap;
            }
        }
        return 0;
    }

    /** 下一格必须是同一个方向的正放楼梯 */
    private boolean continues(BlockPos pos, Direction facing) {
        BlockState next = state(pos);
        return next.getBlock() instanceof StairBlock && next.getValue(StairBlock.HALF) == Half.BOTTOM
                && next.getValue(StairBlock.FACING) == facing;
    }

    /** 结构模板中依次存放三个整数坐标 */
    private BlockPos position(ListTag values) {
        return new BlockPos(values.getIntOr(0, 0), values.getIntOr(1, 0), values.getIntOr(2, 0));
    }
}
