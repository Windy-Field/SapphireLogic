package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SapphireCodec;
import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.wire.PostRoute;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 两条紧贴的四位线跨过区块边界，另搭一台底接红石粉的编译码器作对照 */
final class PostTrial implements TrialPlan {
    private static final BlockPos FLOOR = new BlockPos(0, 183, 0);
    private static final BlockPos LEFT = FLOOR.west(5).above(2);
    private static final BlockPos RIGHT = FLOOR.east(5).above(2);
    private static final BlockPos BACK = FLOOR.north(7).above();
    private static final BlockPos SECOND = FLOOR.north();
    private static final int[] WEIGHTS = {8, 1, 2, 4};
    private static final int[] SHOTS = {45, 89, 146, 167, 191, 213, 225, 239};
    private static final int FIRST = 55;
    private static final int GAP = 5;
    private static final int SAVED = 13;
    private final FieldVisit visit;
    private final ServerLevel level;
    private final boolean reviewing;

    /** 两种安装包都从主世界直接读取方块和配方 */
    PostTrial(MinecraftServer server, boolean reviewing) {
        this.reviewing = reviewing;
        visit = new FieldVisit(server, false);
        level = server.overworld();
        EditionTrial.check(visit);
    }

    /** 每次输入后等待编码、接线柱和译码器依次更新 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("tp @s 0.5 183 5.5 180 8");
            visit.command("gamemode survival");
            if (!reviewing) {
                place();
            }
            checkRotation();
        }
        if (tick == 48) {
            check(SAVED, RIGHT);
            System.out.println("POST SAVED review=" + reviewing + " signal=" + SAVED);
        }
        if (tick >= FIRST && tick < FIRST + 16 * GAP) {
            int value = (tick - FIRST) / GAP;
            int age = (tick - FIRST) % GAP;
            if (age == 0) {
                input(LEFT, value, 1);
                input(BACK, value, 2);
            } else if (age == GAP - 1) {
                check(value, RIGHT);
                int measured = level.getBlockState(BACK.below()).getValue(BlockStateProperties.POWER);
                visit.expect(measured == value, "原来的红石接口读数变成了 " + measured);
                System.out.println("POST CHECK input=" + value + " output=" + read(FLOOR) + " dust=" + measured);
            }
        }
        if (tick == 140) {
            input(LEFT, 5, 1);
            visit.command("tp @s 0.5 183 3.5 180 21");
        }
        if (tick == 157) {
            check(5, RIGHT);
            level.destroyBlock(FLOOR, false);
        }
        if (tick == 165) {
            visit.expect(read(FLOOR.east()) == 0 && read(FLOOR.west()) == 5, "断线后两端没有分开");
            checkDecoder(RIGHT, 0);
        }
        if (tick == 171) {
            use(FLOOR.west(), Direction.EAST, WorkbenchMenu.stack("signal_post", 1));
            visit.expect(visit.player.getMainHandItem().isEmpty(), "补线没有消耗接线柱");
        }
        if (tick == 177) {
            check(5, RIGHT);
            codec(RIGHT, true);
        }
        if (tick == 185) {
            visit.expect(read(FLOOR) == 0, "两个编码器相对时保留了旧读数");
            codec(LEFT, false);
            input(LEFT, 0, 1);
            input(RIGHT, 10, 1);
        }
        if (tick == 197) {
            check(10, LEFT);
            input(RIGHT, 0, 1);
            codec(RIGHT, false);
            codec(LEFT, true);
            input(LEFT, SAVED, 1);
            visit.command("tp @s 0.5 183 5.5 180 9");
        }
        if (tick == 203) {
            visit.command("tp @s 0.5 183 2.5 180 31");
        }
        if (tick == 214) {
            visit.command("tp @s 0.5 183 5.5 180 9");
            lamps(RIGHT);
        }
        if (tick == 230) {
            visit.command("gamemode spectator");
            visit.command("tp @s 0.5 184 0.5 180 90");
        }
        if (tick == 248) {
            check(SAVED, RIGHT);
            return visit.report();
        }
        return false;
    }

    /** 拍下接线、读数、断线和反向传输时的实际画面 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 6 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 主线两头各转一个直角，再沿竖直的接线柱把信号送到上一层 */
    private void place() {
        visit.command("fill -8 182 -10 8 182 6 minecraft:smooth_quartz");
        for (int offset = -5; offset <= 5; offset = offset + 1) {
            post(FLOOR.east(offset), PostRoute.EAST_WEST);
        }
        // 只剩一个接头时，空手点上面应保留已接通的一侧
        use(LEFT.below(2), Direction.UP, ItemStack.EMPTY);
        use(RIGHT.below(2), Direction.UP, ItemStack.EMPTY);
        post(LEFT.below(), PostRoute.UP_DOWN);
        post(RIGHT.below(), PostRoute.UP_DOWN);
        codec(LEFT, true);
        codec(RIGHT, false);
        input(LEFT, SAVED, 1);
        lamps(RIGHT);
        parallelLine();
        level.setBlockAndUpdate(BACK.below(), Blocks.REDSTONE_WIRE.defaultBlockState());
        codec(BACK, true);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pin = BACK.relative(side);
            level.setBlockAndUpdate(pin.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(pin, block("sapphire_dust"));
        }
    }

    /** 副线始终传递 2，紧贴主线的每一位都不应因主线变化而改变 */
    private void parallelLine() {
        for (int offset = -2; offset <= 2; offset = offset + 1) {
            post(SECOND.east(offset), PostRoute.EAST_WEST);
        }
        post(SECOND.west(3), PostRoute.EAST_UP);
        post(SECOND.east(3), PostRoute.WEST_UP);
        BlockPos start = SECOND.west(3).above();
        codec(start, true);
        codec(SECOND.east(3).above(), false);
        input(start, 2, 1);
    }

    /** 选择编码或译码，四个蓝晶触点始终朝向相同的方向 */
    private void codec(BlockPos pos, boolean encoding) {
        String command = "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        visit.command(command + " sapphirelogic:sapphire_codec[encoding=" + encoding + ",facing=north]");
    }

    /** 设置真实接线柱，读数由游戏内线路自行计算 */
    private void post(BlockPos pos, PostRoute route) {
        level.setBlockAndUpdate(pos, block("signal_post").setValue(SignalPost.ROUTE, route));
    }

    /** 电源放在触点旁边，底接红石粉的对照组在中间再留一格走蓝晶粉 */
    private void input(BlockPos pos, int value, int distance) {
        Direction side = Direction.NORTH;
        for (int weight : WEIGHTS) {
            BlockState state = Blocks.AIR.defaultBlockState();
            if ((value & weight) != 0) {
                state = block("sapphire_block");
            }
            level.setBlockAndUpdate(pos.relative(side, distance), state);
            side = side.getClockWise();
        }
    }

    /** 在译码器四面各放一盏灯，便于肉眼核对四个独立输出 */
    private void lamps(BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(pos.relative(side), block("sapphire_lamp"));
        }
    }

    /** 从实际右键入口转向或补线，不能直接写入预期的结果 */
    private void use(BlockPos pos, Direction side, ItemStack held) {
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Vec3 point = Vec3.atCenterOf(pos).relative(side, 0.5);
        var hit = new BlockHitResult(point, side, pos, false);
        var result = player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hit);
        visit.expect(result.consumesAction(), "操作接线柱失败 " + pos);
    }

    /** 查完整条主线和贴邻的第二条线，不能只看端点 */
    private void check(int value, BlockPos output) {
        for (int offset = -5; offset <= 5; offset = offset + 1) {
            visit.expect(read(FLOOR.east(offset)) == value, "主线偏移 " + offset + " 预期 " + value);
        }
        visit.expect(read(LEFT.below()) == value && read(RIGHT.below()) == value, "竖直转向失败");
        checkDecoder(output, value);
        visit.expect(read(SECOND) == 2, "并排接线柱串线");
        checkDecoder(SECOND.east(3).above(), 2);
    }

    /** 每一位必须从正确的朝向发出，不能只核对内部保存的整数 */
    private void checkDecoder(BlockPos pos, int expected) {
        var state = level.getBlockState(pos);
        var codec = (SapphireCodec) state.getBlock();
        Direction face = Direction.NORTH;
        for (int weight : WEIGHTS) {
            boolean high = (expected & weight) != 0;
            visit.expect(codec.outputs(state, face) == high, "译码端口 " + weight + " 不符，输入 " + expected);
            face = face.getClockWise();
        }
    }

    /** 遍历全部十五种走向，确认结构旋转和镜像保留读数与两端位置 */
    private void checkRotation() {
        for (PostRoute route : PostRoute.values()) {
            BlockState state = block("signal_post").setValue(SignalPost.ROUTE, route);
            state = state.setValue(SignalPost.VALUE, SAVED);
            for (Rotation turn : Rotation.values()) {
                var moved = state.rotate(turn);
                var path = moved.getValue(SignalPost.ROUTE);
                visit.expect(path.has(turn.rotate(route.first)) && path.has(turn.rotate(route.second)), "旋转错位");
                visit.expect(moved.getValue(SignalPost.VALUE) == SAVED, "旋转丢失读数");
            }
            for (Mirror mirror : Mirror.values()) {
                visit.expect(state.mirror(mirror).mirror(mirror) == state, "镜像错位 " + route);
            }
        }
    }

    /** 从方块状态取值，缺少柱子时单独报告 */
    private int read(BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SignalPost)) {
            visit.expect(false, "缺少接线柱 " + pos);
            return -1;
        }
        return state.getValue(SignalPost.VALUE);
    }

    /** 读取当前安装包的方块，防止替身掩盖注册问题 */
    private BlockState block(String name) {
        Identifier id = Identifier.parse("sapphirelogic:" + name);
        return BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
    }
}
