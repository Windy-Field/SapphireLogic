package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.wire.PostMode;
import dev.sapphirelogic.tools.wire.PostRoute;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 实际拿两种粉末切换接头，让一条四位线传强度 13，旁边另一条只传开关 */
final class PostEndsTrial implements TrialPlan {
    private static final BlockPos BLUE = new BlockPos(0, 183, 0);
    private static final BlockPos RED = BLUE.north();
    private static final int HALF = 3;
    private static final BlockPos BLUE_LAMP = BLUE.east(6);
    private final FieldVisit visit;
    private final ServerLevel level;
    private final ItemStack sapphire = WorkbenchMenu.stack("sapphire_dust", 4);
    private final ItemStack redstone = new ItemStack(Items.REDSTONE, 4);
    private final BlockState blueDust = block("sapphire_dust");

    /** 全部材料都来自当前安装包 */
    PostEndsTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        level = server.overworld();
        EditionTrial.check(visit);
    }

    /** 接收端最后才换模式，按顺序检查异色隔离、断电和恢复普通接头 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("fill -10 182 -5 10 182 7 minecraft:smooth_quartz");
            visit.command("tp @s 0.5 184 5.5 180 18");
            visit.command("gamemode survival");
            line(BLUE, sapphire);
            line(RED, redstone);
            place(BLUE.west(4), sapphire.copy());
            place(BLUE.east(4), sapphire.copy());
            place(BLUE.east(5), sapphire.copy());
            place(BLUE_LAMP, WorkbenchMenu.stack("sapphire_lamp", 1));
            // 另一盏灯只紧挨红石灯，专门检查蓝晶灯原来就有的红石输入
            place(RED.east(5).north(), WorkbenchMenu.stack("sapphire_lamp", 1));
            for (int step = 6; step >= 4; step = step - 1) {
                place(RED.west(step), redstone.copy());
            }
            place(RED.east(4), redstone.copy());
            place(RED.east(5), new ItemStack(Items.REDSTONE_LAMP));
            level.setBlockAndUpdate(BLUE.west(5), block("sapphire_block"));
            level.setBlockAndUpdate(RED.west(7), Blocks.REDSTONE_BLOCK.defaultBlockState());
            tap(BLUE, Direction.UP, redstone);
            visit.expect(mode(BLUE) == PostMode.BUS, "中间一根可以被手里的粉误改");
            checkRotations();
        }
        if (tick == 62) {
            check(true, 13);
            visit.command("tp @s 4.5 183 2.5 180 31");
        }
        if (tick == 86) {
            level.setBlockAndUpdate(BLUE.west(5), Blocks.AIR.defaultBlockState());
        }
        if (tick == 100) {
            check(false, 13);
            level.setBlockAndUpdate(BLUE.west(5), block("sapphire_block"));
            level.setBlockAndUpdate(RED.west(7), Blocks.AIR.defaultBlockState());
        }
        if (tick == 116) {
            check(true, 0);
            level.setBlockAndUpdate(RED.west(7), Blocks.REDSTONE_BLOCK.defaultBlockState());
            tap(RED.east(HALF), Direction.UP, sapphire);
            tap(RED.east(HALF), Direction.UP, sapphire);
            level.setBlockAndUpdate(RED.east(4), blueDust);
            level.setBlockAndUpdate(BLUE.east(4), Blocks.AIR.defaultBlockState());
        }
        if (tick == 135) {
            visit.expect(mode(RED.east(HALF)) == PostMode.BLUE_OUT, "蓝晶输出切换失败");
            visit.expect(!blue(RED.east(4)) && power(RED) == 0, "异色接头互相传电");
            tap(RED.east(HALF), Direction.UP, sapphire);
            visit.expect(mode(RED.east(HALF)) == PostMode.BUS, "第三次点击没有恢复普通接头");
            visit.expect(sapphire.getCount() == 4 && redstone.getCount() == 4, "调节接头扣除了粉末");
            visit.command("tp @s 0.5 184 5.5 180 19");
        }
        if (tick == 149) {
            level.setBlockAndUpdate(RED.east(4), Blocks.AIR.defaultBlockState());
            place(RED.east(4), redstone.copy());
            place(BLUE.east(4), sapphire.copy());
            tap(RED.east(HALF), Direction.UP, redstone);
            tap(RED.east(HALF), Direction.UP, redstone);
        }
        if (tick == 160) {
            check(true, 13);
            return visit.report();
        }
        return false;
    }

    /** 近景核对箭头和粉末的衔接，远景核对并排时两种套环能否分辨 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : new int[]{51, 80, 109, 126, 156}) {
            if (tick >= shot && tick < shot + 6 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 左端点一次作输入，右端点两次作输出 */
    private void line(BlockPos center, ItemStack dust) {
        for (int step = -HALF; step <= HALF; step = step + 1) {
            BlockState post = block("signal_post").setValue(SignalPost.ROUTE, PostRoute.EAST_WEST);
            level.setBlockAndUpdate(center.east(step), post);
        }
        tap(center.west(HALF), Direction.WEST, dust);
        tap(center.east(HALF), Direction.EAST, dust);
        tap(center.east(HALF), Direction.EAST, dust);
    }

    /** 原版红石粉的默认状态是孤立的点，需按物品实际落点计算方向和邻居更新 */
    private void place(BlockPos pos, ItemStack held) {
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        var click = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        BlockItem item = (BlockItem) held.getItem();
        var result = item.place(new BlockPlaceContext(click));
        visit.expect(result.consumesAction(), "铺设测试电路失败 " + pos);
    }

    /** 从游戏交互入口操作，保留手中堆叠数用来检查有没有多扣材料 */
    private void tap(BlockPos pos, Direction side, ItemStack dust) {
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        Vec3 point = Vec3.atCenterOf(pos).relative(side, 0.5);
        var hit = new BlockHitResult(point, side, pos, false);
        var result = player.gameMode.useItemOn(player, level, dust, InteractionHand.MAIN_HAND, hit);
        visit.expect(result.consumesAction(), "接头交互失败 " + pos);
    }

    /** 随结构转动时不能把接粉的一端翻到另一头 */
    private void checkRotations() {
        BlockState original = level.getBlockState(BLUE.west(HALF));
        for (PostRoute route : PostRoute.values()) {
            BlockState state = original.setValue(SignalPost.ROUTE, route);
            for (Rotation rotation : Rotation.values()) {
                Direction expected = rotation.rotate(PostMode.tip(state));
                visit.expect(PostMode.tip(state.rotate(rotation)) == expected, "转向后接头错位 " + route);
            }
        }
    }

    /** 分别读入、输出和灯的状态，避免柱身数字正确却没有驱动外部线路 */
    private void check(boolean high, int strength) {
        System.out.println("POST ENDS blue=" + blue(BLUE.east(4)) + " red=" + power(RED.east(4)));
        System.out.println("POST BLUE OUTPUT " + level.getBlockState(BLUE.east(4))
                + " lamp=" + level.getBlockState(BLUE_LAMP) + " vanilla=" + level.hasNeighborSignal(BLUE_LAMP));
        System.out.println("POST RED OUTPUT " + level.getBlockState(RED.east(4))
                + " lamp=" + level.getBlockState(RED.east(5)) + " vanilla=" + level.hasNeighborSignal(RED.east(5)));
        visit.expect(blue(BLUE.west(4)) == high && blue(BLUE.east(4)) == high, "蓝晶接头两端不同步");
        visit.expect(power(RED.west(4)) == strength && power(RED.east(4)) == strength, "红石强度不符");
        visit.expect(level.getBlockState(BLUE_LAMP).getValue(BlockStateProperties.LIT) == high, "蓝晶灯亮灭不符");
        boolean lit = level.getBlockState(RED.east(5)).getValue(BlockStateProperties.LIT);
        visit.expect(lit == (strength != 0), "红石灯亮灭不符");
        BlockPos shared = RED.east(5).north();
        boolean neighbor = level.getBlockState(shared).getValue(BlockStateProperties.LIT);
        visit.expect(neighbor == level.hasNeighborSignal(shared), "紧贴受充能方块的蓝晶灯没有跟随红石输入");
        visit.expect(!level.hasNeighborSignal(BLUE_LAMP), "独立灯不应受到相邻红石灯的供电");
    }

    /** 当前接头的用途 */
    private PostMode mode(BlockPos pos) {
        return level.getBlockState(pos).getValue(PostMode.MODE);
    }

    /** 蓝晶粉只记录开关 */
    private boolean blue(BlockPos pos) {
        return level.getBlockState(pos).getValue(BlockStateProperties.POWERED);
    }

    /** 红石粉和四位接线柱都保存 0 到 15 的强度 */
    private int power(BlockPos pos) {
        return level.getBlockState(pos).getValue(BlockStateProperties.POWER);
    }

    /** 只有正式登记了背包物品的方块才能放到这座测试台上 */
    private BlockState block(String id) {
        BlockItem item = (BlockItem) WorkbenchMenu.stack(id, 1).getItem();
        return item.getBlock().defaultBlockState();
    }
}
