package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.memory.RegisterLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** 在演示台下方临时铺一排十六位，测完移走，避免干扰上面的手动操作 */
final class WideRegister {
    private static final String FIRST_WORD = "1010101001010101";
    private static final String SECOND_WORD = "0101010110101010";
    private final FieldVisit visit;
    private final ServerLevel level;
    private final BlockPos first;
    private final Block cell = block("memory_cell");
    private final Block dust = block("sapphire_dust");
    private final Block source = block("sapphire_block");

    /** 使用当前实例的主世界和独立测试区域 */
    WideRegister(FieldVisit visit, ServerLevel level, BlockPos first) {
        this.visit = visit;
        this.level = level;
        this.first = first;
    }

    /** 先排除红石误触，再给相反的两种数据各打一次时钟 */
    void advance(int tick) {
        if (tick == 72) {
            install();
            setData(FIRST_WORD);
        }
        if (tick == 80) {
            put(first.west(), Blocks.REDSTONE_BLOCK);
        }
        if (tick == 85) {
            verify("0000000000000000");
            put(first.west(), source);
        }
        if (tick == 90) {
            verify(FIRST_WORD);
            setData(SECOND_WORD);
        }
        if (tick == 95) {
            verify(FIRST_WORD);
            put(first.west(), Blocks.AIR);
        }
        if (tick == 100) {
            put(first.west(), source);
        }
        if (tick == 105) {
            verify(SECOND_WORD);
            removeSupport();
        }
        if (tick == 107) {
            checkDrop();
        }
        if (tick == 114) {
            clear();
        }
    }

    /** 每根粉线分别有两格输入和两格输出，前后各十六根紧贴 */
    private void install() {
        for (int bit = 0; bit < FIRST_WORD.length(); bit = bit + 1) {
            BlockPos pos = first.east(bit);
            for (int offset = -2; offset <= 2; offset = offset + 1) {
                BlockPos contact = pos.south(offset);
                put(contact.below(), Blocks.STONE);
                if (offset != 0) {
                    put(contact, dust);
                }
            }
            put(pos, cell);
            if (bit > 0) {
                RegisterLinks.toggle(level, pos.west(), pos);
            }
        }
    }

    /** 蓝宝石块表示一，空气表示零，外侧没有共用的粉线 */
    private void setData(String word) {
        for (int bit = 0; bit < word.length(); bit = bit + 1) {
            Block input = Blocks.AIR;
            if (word.charAt(bit) == '1') {
                input = source;
            }
            put(first.east(bit).south(3), input);
        }
    }

    /** 每一位的晶体和相隔两格的输出线都必须与上一次写入一致 */
    private void verify(String word) {
        for (int bit = 0; bit < word.length(); bit = bit + 1) {
            BlockPos pos = first.east(bit);
            boolean expected = word.charAt(bit) == '1';
            boolean stored = level.getBlockState(pos).getValue(MemoryBoard.OUTPUT);
            boolean output = level.getBlockState(pos.north(2)).getValue(BlockStateProperties.POWERED);
            visit.expect(stored == expected && output == expected, "十六位寄存器第 " + bit + " 位有误");
        }
        System.out.println("MEMORY WIDE expected=" + word);
    }

    /** 移走一块正在输出高电平的板子下方的支撑 */
    private void removeSupport() {
        put(first.east(7).below(), Blocks.AIR);
    }

    /** 支撑掉落不应复制存储数据，也不能让接缝跨过中间的空位 */
    private void checkDrop() {
        BlockPos gap = first.east(7);
        visit.expect(level.isEmptyBlock(gap), "失去支撑后板子仍然悬空");
        visit.expect(!level.getBlockState(gap.west()).getValue(MemoryBoard.RIGHT), "左侧残留接缝");
        visit.expect(!level.getBlockState(gap.east()).getValue(MemoryBoard.LEFT), "右侧残留接缝");
        int count = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(gap).inflate(3))) {
            ItemStack drop = entity.getItem();
            if (drop.is(cell.asItem())) {
                count = count + drop.getCount();
                visit.expect(ItemStack.isSameItemSameComponents(drop, new ItemStack(cell)), "掉落物继承了连接状态");
                entity.discard();
            }
        }
        visit.expect(count == 1, "存储板掉落数量错误 " + count);
    }

    /** 只清理测试台占用的位置，先移走设备再移走石头 */
    private void clear() {
        put(first.west(), Blocks.AIR);
        for (int bit = 0; bit < FIRST_WORD.length(); bit = bit + 1) {
            BlockPos pos = first.east(bit);
            put(pos.south(3), Blocks.AIR);
            for (int offset = -2; offset <= 2; offset = offset + 1) {
                put(pos.south(offset), Blocks.AIR);
                put(pos.south(offset).below(), Blocks.AIR);
            }
        }
    }

    /** 每次放置都发送正常的邻居更新 */
    private void put(BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    /** 查找本体里真正的输入和输出方块 */
    private Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
    }
}
