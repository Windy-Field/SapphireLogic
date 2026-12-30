package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import dev.sapphirelogic.tools.signal.SapphireLamp;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 从现场读十二盏灯，核对钟面、开关和建筑保护。坐标独立于巨像的控制程序 */
final class ClockChecks {
    private final Expedition court;
    private final FieldVisit visit;
    private final BlockPos[] markers = new BlockPos[12];
    private int previous = -1;

    /** 顺时针从十二点开始读表，测试也随世界中实际的拼图方向旋转 */
    ClockChecks(Expedition court) {
        this.court = court;
        visit = court.visit;
        int[] offsets = {0, 5, 9, 10, 9, 5, 0, -5, -9, -10, -9, -5};
        for (int index = 0; index < markers.length; index = index + 1) {
            int rise = offsets[(index + 3) % markers.length];
            markers[index] = court.at(offsets[index], 22 + rise, -21);
        }
    }

    /** 读实际灯光，逐刻排除换拍后上一盏灯的余亮。首刻允许电路在刻末完成更新 */
    void display(Phase phase, int measure, int beat, int age) {
        int bright = -1;
        for (int index = 0; index < markers.length; index = index + 1) {
            var state = visit.level.getBlockState(markers[index]);
            if (!(state.getBlock() instanceof SapphireLamp)) {
                if (age == 3) {
                    visit.expect(false, "钟面缺少时标 " + index + " " + state);
                }
            } else if (state.getValue(BlockStateProperties.LIT)) {
                visit.expect(bright < 0, "同一刻亮了两个时标 " + bright + " 和 " + index);
                bright = index;
            }
        }
        if (bright != previous) {
            System.out.println("CLOCK DIAL " + phase + " age=" + age + " lamp=" + bright);
            previous = bright;
        }
        if (age < 2) {
            return;
        }
        int expected = -1;
        if (phase == Phase.WAKE) {
            expected = 0;
        } else if (phase == Phase.STALLED) {
            expected = measure * 3 % 12;
        } else if (beat > 0) {
            expected = ((measure - 1) * 3 + beat) % 12;
        }
        if (age == 6 && expected >= 0) {
            hand(expected);
        }
        visit.expect(bright == expected, "时标不符 " + phase + " 第 " + age + " 刻，预期 " + expected + " 实际 " + bright);
    }

    /** 每拍核对六个实体的实际角度，整座建筑旋转后也要指向正在亮的时标 */
    private void hand(int hour) {
        int pieces = 0;
        var axle = new AABB(court.at(0, 22, -19)).inflate(10);
        Vec3 center = Vec3.atCenterOf(court.at(0, 22, -19));
        Direction right = court.turn.rotate(Direction.EAST);
        double angle = hour * Math.TAU / 12;
        for (Display.BlockDisplay part : visit.level.getEntitiesOfClass(Display.BlockDisplay.class, axle)) {
            if (part.entityTags().contains("sapphirelogic.clock_hand")) {
                pieces = pieces + 1;
                double offset = Math.IEEEremainder(part.getXRot() - hour * 30, 180);
                visit.expect(Math.abs(offset) < 0.01, "指针停在错误的时标 " + part.getXRot());
                Vec3 delta = part.position().subtract(center);
                double across = delta.x * right.getStepX() + delta.z * right.getStepZ();
                double radius = Math.hypot(across, delta.y);
                visit.expect(Math.abs(across - Math.sin(angle) * radius) < 0.02, "指针横坐标不符");
                visit.expect(Math.abs(delta.y - Math.cos(angle) * radius) < 0.02, "指针高度不符");
                visit.expect(!part.getBlockState().isAir(), "指针缺少实物材质");
            }
        }
        visit.expect(pieces == 6, "指针零件数量 " + pieces);
    }

    /** 保护只跟随自然建筑，区内不能破坏或改线，在外侧放置同一种物品应当成功 */
    void protection() {
        var player = visit.player;
        var level = visit.level;
        BlockPos plate = court.at(-8, 2, 9);
        BlockPos lever = court.at(-12, 2, 9);
        BlockPos post = court.at(0, 32, -22);
        BlockPos floor = court.at(0, 1, 8);
        visit.expect(level.getBlockState(post).getBlock() instanceof SignalPost, "钟面背后的接线柱缺失");
        for (BlockPos point : new BlockPos[]{plate, lever, post, floor, markers[0]}) {
            var state = level.getBlockState(point);
            visit.expect(ChallengeSite.clock(level, point) != null, "保护边界漏掉方块 " + point);
            boolean removed = player.gameMode.destroyBlock(point);
            visit.expect(!removed && level.getBlockState(point) == state, "玩家能在钟庭敲掉 " + point);
        }
        use(plate, Direction.UP, ItemStack.EMPTY, true);
        use(lever, Direction.UP, ItemStack.EMPTY, false);
        use(post, Direction.UP, new ItemStack(Items.REDSTONE), false);
        use(floor, Direction.UP, new ItemStack(Items.STONE), false);
        use(floor, Direction.UP, WorkbenchMenu.stack("sapphire_dust", 1), false);
        var target = court.at(26, 5, 0);
        Direction outward = court.turn.rotate(Direction.EAST);
        var support = target.relative(outward);
        visit.expect(ChallengeSite.clock(level, support) == null, "建筑外的普通区域也被锁住");
        var original = level.getBlockState(support);
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        use(support, outward.getOpposite(), new ItemStack(Items.STONE), false);
        boolean pushable = PistonBaseBlock.isPushable(level.getBlockState(support), level, support,
                outward.getOpposite(), false, outward.getOpposite());
        visit.expect(!pushable, "活塞可以把方块推进钟庭");
        var outside = support.above();
        var previousState = level.getBlockState(outside);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
        press(support, Direction.UP);
        visit.expect(level.getBlockState(outside).is(Blocks.COBBLESTONE), "建筑外放置被阻止");
        level.setBlockAndUpdate(outside, previousState);
        level.setBlockAndUpdate(support, original);
        // 在金座边引爆，确认爆炸不会把按钮、盖板和存储板炸成掉落物
        var before = level.getBlockState(plate);
        Vec3 impact = Vec3.atCenterOf(plate);
        level.explode(null, impact.x, impact.y, impact.z, 3, Level.ExplosionInteraction.TNT);
        visit.expect(level.getBlockState(plate) == before, "爆炸破坏了盖板");
        System.out.println("CLOCK GUARD break place cover post lever border piston blast");
    }

    /** 右键前后同时检查点击位置、真正落点和手持物数量 */
    private void use(BlockPos point, Direction side, ItemStack stack, boolean sneak) {
        var player = visit.player;
        var level = visit.level;
        var before = level.getBlockState(point);
        var next = level.getBlockState(point.relative(side));
        int count = stack.getCount();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(sneak);
        press(point, side);
        player.setShiftKeyDown(false);
        visit.expect(level.getBlockState(point) == before, "改动了钟庭机关 " + point);
        visit.expect(level.getBlockState(point.relative(side)) == next, "在钟庭内放下了方块 " + point);
        visit.expect(stack.getCount() == count, "拒绝放置后扣除了材料");
    }

    /** 走玩家的物品交互入口，不能绕过模组右键事件 */
    private void press(BlockPos point, Direction side) {
        var player = visit.player;
        Vec3 location = Vec3.atCenterOf(point).relative(side, 0.5);
        var hit = new BlockHitResult(location, side, point, false);
        player.gameMode.useItemOn(player, visit.level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }
}
