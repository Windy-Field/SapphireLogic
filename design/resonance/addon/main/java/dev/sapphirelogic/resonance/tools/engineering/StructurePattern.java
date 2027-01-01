package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 结构图以控制器为原点。每行从左到右，深度为正时在控制器背后 */
public final class StructurePattern {
    private final Map<Character, TagKey<Block>> materials = new HashMap<>();
    private final List<Cell> cells = new ArrayList<>();

    /** 一格只保存相对位置和材料标签，便于整合包补充可用木料或石材 */
    private static final class Cell {
        private final int right;
        private final int height;
        private final int back;
        private final TagKey<Block> material;

        /** 按机头的朝向记录偏移和材料要求，旋转整台机器后仍能用同一张图核对 */
        private Cell(int right, int height, int back, TagKey<Block> material) {
            this.right = right;
            this.height = height;
            this.back = back;
            this.material = material;
        }
    }

    /** 在定义图形前先说明每个符号允许放哪些方块 */
    public void key(char letter, String tag) {
        var material = TagKey.create(Registries.BLOCK, ValleyBlocks.id(tag));
        if (letter == ' ' || materials.putIfAbsent(letter, material) != null) {
            throw new IllegalArgumentException("结构图符号无效 " + letter);
        }
    }

    /** 行宽为奇数，中间对准控制器。空格不限制玩家放置的内容 */
    public void row(int height, int back, String line) {
        if (line.length() % 2 == 0) {
            throw new IllegalArgumentException("结构图需要明确的中心列");
        }
        for (int index = 0; index < line.length(); index = index + 1) {
            char mark = line.charAt(index);
            if (mark == ' ') {
                continue;
            }
            TagKey<Block> material = materials.get(mark);
            if (material == null) {
                throw new IllegalArgumentException("尚未定义的结构材料 " + mark);
            }
            int right = index - line.length() / 2;
            cells.add(new Cell(right, height, back, material));
        }
    }

    /** 检查实际朝向下的每个支撑位置。未加载的一端不会触发强制加载 */
    public boolean matches(ServerLevel level, BlockPos origin, Direction facing) {
        for (Cell cell : cells) {
            BlockPos pos = at(origin, facing, cell.right, cell.height, cell.back);
            if (!SapphireSignal.loaded(level, pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(cell.material)) {
                return false;
            }
        }
        return true;
    }

    /** 安装、选址、拆除都用同一组坐标变换 */
    public static BlockPos at(BlockPos origin, Direction facing, int right, int height, int back) {
        BlockPos across = origin.relative(facing.getCounterClockWise(), right);
        BlockPos behind = across.relative(facing.getOpposite(), back);
        return behind.above(height);
    }
}
