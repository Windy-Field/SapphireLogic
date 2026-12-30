package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.engineering.GatePanel;
import dev.sapphirelogic.resonance.content.engineering.GateUnit;
import dev.sapphirelogic.resonance.content.engineering.SluiceGate;
import dev.sapphirelogic.resonance.tools.engineering.StructurePattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 四个朝向共用同一套通道尺寸，测试水流、开关、遇阻保护和拆除 */
final class SluiceTrial implements TrialPlan {
    private static final int[] FRAMES = {146, 176, 224, 266, 365, 457};
    private static final BlockPos CONTROL = new BlockPos(0, 163, 0);
    private final WorksYard yard;
    private final FieldVisit visit;
    private final BlockPos signal = CONTROL.above();

    /** 只在隔离的试验台运行 */
    SluiceTrial(MinecraftServer server) {
        yard = new WorksYard(server);
        visit = yard.visit;
    }

    /** 依次拍摄关闭、升起一半和完全打开的状态 */
    @Override
    public int photo(int tick, int previous) {
        for (int time : FRAMES) {
            if (tick >= time && previous < time && tick < time + 6) {
                return time;
            }
        }
        return 0;
    }

    /** 两种信号各执行一次，随后撤去支撑、模拟堵塞并拆机 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            yard.arrive();
        }
        if (tick == 78) {
            setup();
        }
        if (tick == 114) {
            expectClosed(true);
            visit.command("fill -1 161 -4 1 161 -4 minecraft:water");
        }
        if (tick == 164) {
            visit.expect(visit.level.getFluidState(CONTROL.below(2).south()).isEmpty(), "关闸漏水");
            put(signal, "sapphirelogic:sapphire_block");
        }
        if (tick == 177) {
            var gate = (GateUnit) visit.level.getBlockEntity(CONTROL);
            double now = visit.level.getGameTime();
            visit.expect(gate.lift(now + 0.5) > gate.lift(now), "闸板帧间没有移动");
        }
        if (tick == 218) {
            expectClosed(false);
            visit.expect(!visit.level.getFluidState(CONTROL.below(2).south()).isEmpty(), "开闸未通水");
        }
        if (tick == 235) {
            visit.level.removeBlock(signal, false);
        }
        if (tick == 272) {
            expectClosed(true);
            put(signal, "minecraft:redstone_block");
        }
        if (tick == 306) {
            expectClosed(false);
            put(CONTROL.below(), "minecraft:barrel");
            visit.level.removeBlock(signal, false);
        }
        if (tick == 341) {
            expectClosed(false);
            visit.expect(visit.level.getBlockState(CONTROL.below()).is(Blocks.BARREL), "闸板覆盖了箱子");
            visit.level.removeBlock(CONTROL.below(), false);
            visit.command("tp @s 4.4 163 4.7 144 26");
        }
        if (tick >= 382) {
            interaction(tick);
        }
        if (tick == 670) {
            return visit.report();
        }
        return false;
    }

    /** 用一条三格宽的原版水渠检查水流是否被阻断 */
    private void setup() {
        yard.floor();
        visit.command("fill -2 161 -5 2 161 -5 minecraft:stone_bricks");
        visit.command("fill -2 161 10 2 161 10 minecraft:stone_bricks");
        for (int x : new int[]{-2, 2}) {
            visit.command("fill " + x + " 161 -4 " + x + " 161 9 minecraft:stone_bricks");
        }
        frame(CONTROL, Direction.SOUTH);
        frame(new BlockPos(6, 163, -5), Direction.WEST);
        frame(new BlockPos(-6, 163, -5), Direction.EAST);
        frame(new BlockPos(6, 163, 6), Direction.NORTH);
        visit.command("tp @s 1.1 162.75 6.9 174 16");
    }

    /** 用玩家可以取得的原木搭建带双立柱的横梁 */
    private void frame(BlockPos origin, Direction front) {
        for (int x : new int[]{-2, -1, 1, 2}) {
            put(StructurePattern.at(origin, front, x, 0, 0), "minecraft:stripped_spruce_log");
        }
        for (int x : new int[]{-2, 2}) {
            for (int y : new int[]{-1, -2}) {
                put(StructurePattern.at(origin, front, x, y, 0), "minecraft:stripped_spruce_log");
            }
        }
        yard.machine(origin, SluiceGate.ID, front);
    }

    /** 检查转向后的闸片、手控、活物保护、恢复静水源和拆机清场 */
    private void interaction(int tick) {
        if (tick == 382) {
            expectClosed(true);
            for (var pos : new BlockPos[]{new BlockPos(6, 163, -5), new BlockPos(-6, 163, -5), new BlockPos(6, 163, 6)}) {
                visit.expect(panel(pos.below(2)), "旋转后的挡水片缺失 " + pos);
            }
            visit.command("gamemode creative");
            yard.click(CONTROL, ItemStack.EMPTY, false);
        }
        if (tick == 420) {
            expectClosed(false);
            visit.command("tp @s 0.5 161 0.5 180 8");
            yard.click(CONTROL, ItemStack.EMPTY, false);
        }
        if (tick == 431) {
            expectClosed(false);
            visit.command("tp @s 0.5 161 4.5 180 8");
        }
        if (tick == 480) {
            expectClosed(true);
            visit.level.removeBlock(CONTROL.east(2).below(), false);
        }
        if (tick == 520) {
            expectClosed(false);
            put(CONTROL.below(2), "minecraft:water");
            put(CONTROL.east(2).below(), "minecraft:spruce_log");
        }
        if (tick == 560) {
            expectClosed(true);
            visit.level.destroyBlock(CONTROL, true, visit.player);
        }
        if (tick == 562) {
            expectClosed(false);
            visit.expect(visit.level.getFluidState(CONTROL.below(2)).isSource(), "拆除未恢复原水源");
        }
        if (tick == 650) {
            expectClosed(false);
        }
    }

    /** 下闸必须有完整的六片挡板，收闸时不允许残留任何一片 */
    private void expectClosed(boolean closed) {
        int count = 0;
        for (int x = -1; x <= 1; x = x + 1) {
            for (int row = 1; row <= 2; row = row + 1) {
                if (panel(CONTROL.offset(x, -row, 0))) {
                    count = count + 1;
                }
            }
        }
        int expected = 0;
        if (closed) {
            expected = 6;
        }
        System.out.println("SLUICE panels=" + count + " expected=" + expected);
        visit.expect(count == expected, "闸板数量异常");
    }

    /** 核对真实挡水方块，不依赖客户端动画 */
    private boolean panel(BlockPos pos) {
        return visit.level.getBlockState(pos).getBlock() instanceof GatePanel;
    }

    /** 通过正常方块更新放置材料与信号源 */
    private void put(BlockPos pos, String name) {
        var material = BuiltInRegistries.BLOCK.getValue(Identifier.parse(name));
        visit.level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_ALL);
    }
}
