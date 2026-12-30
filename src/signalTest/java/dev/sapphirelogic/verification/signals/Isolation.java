package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.tools.compat.ProtectedNames;
import dev.sapphirelogic.tools.wire.SavedWire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** 红蓝两线紧贴并排，对照直连红石灯、转换器输出、蓝晶灯和普通漏斗 */
final class Isolation extends Scenario {
    /** 先分开开关，再同时供电和断开 */
    Isolation() {
        super("isolation", 46);
        checkNames();
    }

    /** 两盏红石灯中，只有经过转换器的一盏能被蓝晶拉杆控制 */
    void build(Circuit board) {
        board.control("sapphire_lever", -4, 0);
        board.support(board.at(-4, 1));
        BlockState lever = Blocks.LEVER.defaultBlockState();
        lever = lever.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        board.put(board.at(-4, 1), lever.setValue(BlockStateProperties.HORIZONTAL_FACING, board.front));
        for (int step = -3; step <= 3; step = step + 1) {
            board.wire(step, 0);
            board.support(board.at(step, 1));
            board.put(board.at(step, 1), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        board.put(board.at(4, 0), Blocks.REDSTONE_LAMP.defaultBlockState());
        board.put(board.at(4, 1), GameBridge.block("sapphire_lamp").defaultBlockState());
        board.support(board.at(-1, -1));
        Direction input = board.front.getClockWise();
        board.put(board.at(-1, -1), board.device("signal_bridge", input, true));
        board.put(board.at(-1, -2), Blocks.REDSTONE_LAMP.defaultBlockState());
        board.put(board.at(1, -1), Blocks.HOPPER.defaultBlockState());
        board.watch("blue", 3, 0);
        board.watch("red", 3, 1);
        board.watch("red_lamp", 4, 0);
        board.watch("blue_lamp", 4, 1);
        board.watch("bridged_lamp", -1, -2);
        board.watch("hopper_enabled", 1, -1);
    }

    /** 分别检查先放灯再通电、先通电再放灯，以及原版电源对灯的控制 */
    void change(Circuit board, int tick) {
        boolean both = tick >= 30 && tick < 36;
        board.drive(-4, 0, both || tick >= 2 && tick < 8);
        board.drive(-4, 1, both || tick >= 16 && tick < 22);
        if (tick == 4) {
            checkTip(board, board.front);
            place(board, 3, Blocks.REDSTONE_LAMP);
            place(board, -3, Blocks.IRON_TRAPDOOR);
        } else if (tick == 6) {
            checkPlaced(board, false, true);
            SavedWire.restore(board.level, board.at(3, 0), board.front.getCounterClockWise());
        } else if (tick == 13) {
            checkPlaced(board, false, false);
            checkTip(board, board.front.getCounterClockWise());
        } else if (tick == 16) {
            board.put(board.at(3, -2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        } else if (tick == 18) {
            checkPlaced(board, true, false);
        } else if (tick == 22) {
            board.put(board.at(3, -2), Blocks.AIR.defaultBlockState());
        } else if (tick == 31) {
            checkPlaced(board, false, true);
        }
    }

    /** 轮流改变朝向，检查通电的线头没有朝红石灯伸出连接线 */
    private void checkTip(Circuit board, Direction towardLamp) {
        BlockState dust = board.level.getBlockState(board.at(3, 0));
        var side = dust.getBlock().getStateDefinition().getProperty(towardLamp.getName());
        if (side == null || !RedstoneSide.NONE.equals(dust.getValue(side))) {
            throw new IllegalStateException("蓝晶粉仍向红石灯接线 " + board.front);
        }
    }

    /** 让方块自己计算放置状态，避免直接写默认值掩盖落地瞬间的误亮 */
    private void place(Circuit board, int forward, Block block) {
        BlockPos pos = board.at(forward, -1);
        board.support(pos);
        var context = new DirectionalPlaceContext(board.level, pos, Direction.DOWN, new ItemStack(block), Direction.UP);
        BlockState state = block.getStateForPlacement(context);
        if (state == null) {
            throw new IllegalStateException("设备没有可用的落点 " + pos);
        }
        if (block == Blocks.REDSTONE_LAMP && state.getValue(BlockStateProperties.LIT)) {
            throw new IllegalStateException("先通电再放灯时出现误亮");
        }
        board.put(pos, state);
    }

    /** 蓝晶线可以控制铁活板门，旁边的红石灯只听红石块 */
    private void checkPlaced(Circuit board, boolean light, boolean open) {
        var lamp = board.level.getBlockState(board.at(3, -1));
        var hatch = board.level.getBlockState(board.at(-3, -1));
        if (lamp.getValue(BlockStateProperties.LIT) != light) {
            throw new IllegalStateException("灯的亮灭与红石块不一致 " + board.front);
        }
        if (hatch.getValue(BlockStateProperties.OPEN) != open) {
            throw new IllegalStateException("铁活板门未跟随蓝晶线 " + board.front);
        }
    }

    /** 译名、注册名和原版特例都应识别，不能因为模组名带 redstone 就隔离其他设备 */
    private void checkNames() {
        String id = "sapphirelogic_signal_lab:panel";
        String key = "block.sapphirelogic_signal_lab.panel";
        if (!ProtectedNames.redstone(id, key) || !ProtectedNames.contains(id, key)) {
            throw new IllegalStateException("中文译名没有同时保护接线和配方");
        }
        if (!ProtectedNames.redstoneId("trial:compact_red_stone_lamp")
                || !ProtectedNames.redstoneId("minecraft:repeater")
                || !ProtectedNames.redstoneId("minecraft:comparator")) {
            throw new IllegalStateException("漏掉了红石专用器件");
        }
        if (ProtectedNames.redstoneId("redstone_tools:iron_door")
                || ProtectedNames.redstone("sapphirelogic_signal_lab:test", "block.sapphirelogic_signal_lab.test")) {
            throw new IllegalStateException("误隔离了普通设备或蓝晶设备");
        }
    }
}
