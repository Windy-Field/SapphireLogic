package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.WireRoute;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 用生存物品逐层搭建直通、双弯和混合交叉，检查真实掉落及上层触电区域 */
final class CrossingTrial implements TrialPlan {
    private static final BlockPos STRAIGHT = new BlockPos(-4, 183, 0);
    private static final BlockPos CORNER = new BlockPos(4, 183, 0);
    private static final BlockPos MIXED = new BlockPos(0, 183, -6);
    private static final int[] SHOTS = {52, 84, 127, 146, 180, 220, 226, 250, 277, 303, 328};
    private final FieldVisit visit;
    private final ServerPlayer player;
    private final ServerLevel level;
    private final ItemStack dust = WorkbenchMenu.stack("sapphire_dust", 10);
    private final ItemStack cover = WorkbenchMenu.stack("insulating_cover", 6);
    private final Item coverItem = cover.getItem();
    private final ItemStack red = new ItemStack(Items.REDSTONE, 3);
    private final Block wire = ((BlockItem) dust.getItem()).getBlock();
    private volatile int clicks;
    private volatile boolean lostLayer;
    private volatile int confirmed;
    private int previousRedstone;
    private boolean sawDrop;
    private boolean pickedCover;
    private boolean pickedDust;

    /** 隔离试验放在主世界空中的石板上，基础版也能运行 */
    CrossingTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        player = visit.player;
        level = server.overworld();
    }

    /** 分别拍摄下层通电、上层通电和取下上层的状态 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 223 && tick < 238) {
            checkPrediction(MIXED, 0);
        }
        if (tick >= 291 && tick < 299 && !pickedCover) {
            Minecraft.getInstance().gameMode.handlePickItemFromBlock(STRAIGHT, false);
            pickedCover = true;
        }
        if (tick >= 334 && tick < 342 && !pickedDust) {
            Minecraft.getInstance().gameMode.handlePickItemFromBlock(STRAIGHT, false);
            pickedDust = true;
        }
        if (tick >= 300 && tick < 318) {
            checkPrediction(STRAIGHT, 1);
        }
        if (tick >= 325 && tick < 343) {
            checkPrediction(STRAIGHT, 2);
        }
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 8 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 操作之间至少等一个伤害周期，再核对生命值 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("difficulty normal");
            visit.command("tp @s -3.5 183 2.5 180 38");
            visit.command("fill -9 182 -10 9 182 5 minecraft:smooth_quartz");
            visit.command("gamemode survival");
            player.getFoodData().setFoodLevel(10);
            setup(STRAIGHT, false, false);
            setup(CORNER, true, false);
            setup(MIXED, false, true);
            visit.expect(dust.getCount() == 8 && cover.getCount() == 3 && red.getCount() == 2, "叠线消耗不符");
            checkSlope();
            power(STRAIGHT.west(3));
        }
        if (tick == 55) {
            check(STRAIGHT, WireRoute.EAST_WEST, true, false);
            player.setHealth(20);
            visit.command("tp @s -3.5 183.125 0.5 180 60");
        }
        if (tick == 81) {
            visit.expect(player.getHealth() == 20, "隔着盖板受到下层伤害");
            power(STRAIGHT.north(3));
        }
        if (tick == 94) {
            check(STRAIGHT, WireRoute.EAST_WEST, true, true);
            visit.expect(player.getHealth() == 18, "上层通电后应触电两次 " + player.getHealth());
            visit.expect(Math.abs(player.getY() - 183.125) < 0.001, "蓝晶粉把脚垫高了");
            visit.command("tp @s 4.5 183 2.5 180 39");
            power(CORNER.west(3));
        }
        if (tick == 130) {
            check(CORNER, WireRoute.SOUTH_WEST, true, false);
            power(CORNER.north(3));
            power(CORNER.west(3));
        }
        if (tick == 155) {
            check(CORNER, WireRoute.SOUTH_WEST, false, true);
            visit.command("tp @s 0.5 183 -3.5 180 39");
            power(MIXED.west(3));
            level.setBlockAndUpdate(MIXED.north(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }
        if (tick == 188) {
            check(MIXED, WireRoute.EAST_WEST, true, true);
            player.setHealth(20);
            visit.command("tp @s 0.5 183.125 -5.5 180 50");
        }
        if (tick == 215) {
            previousRedstone = player.getInventory().countItem(Items.REDSTONE);
            visit.expect(player.getHealth() == 20, "上层红石让被覆盖的蓝晶线伤人");
            visit.command("tp @s 0.5 183 -3.5 180 39");
        }
        if (tick >= 223 && tick < 241 && !sawDrop && clicks == 1) {
            var state = level.getBlockState(MIXED);
            if (state.getValue(CrossingBlock.TOP) == CrossingBlock.Surface.EMPTY) {
                checkRedstoneDrop();
                sawDrop = true;
                // 基础版走过去拾取，组合版后退一步，分别覆盖两种掉落去向
                if (visit.level == null) {
                    visit.command("tp @s 0.5 183.125 -5.5 180 60");
                } else {
                    visit.command("tp @s 0.5 183 -2.5 180 39");
                }
            }
        }
        if (tick == 241) {
            visit.expect(clicks == 1 && sawDrop, "客户端没有拆下红石层");
            checkEmpty(MIXED, WireRoute.EAST_WEST);
            checkRedstoneDrop();
            visit.command("tp @s 4.5 183 2.5 180 39");
            emptyHand();
            click(CORNER, true, 0.5, 0.5);
            checkEmpty(CORNER, WireRoute.SOUTH_WEST);
        }
        if (tick == 254) {
            emptyHand();
            click(CORNER, true, 0.5, 0.5);
            var state = level.getBlockState(CORNER);
            visit.expect(state.getBlock() == wire && !state.getValue(SapphireWireBlock.COVERED), "没有恢复原来的裸线");
            player.setItemInHand(InteractionHand.MAIN_HAND, cover);
            click(CORNER, false, 0.5, 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, dust);
            click(CORNER, true, 0.85, 0.15);
        }
        if (tick == 287) {
            check(CORNER, WireRoute.SOUTH_WEST, false, true);
            visit.expect(cover.isEmpty(), "最后一块盖板没有消耗");
            emptyHand();
            visit.command("gamemode creative");
            visit.command("tp @s -3.5 183 2.5 180 38");
        }
        if (tick == 299) {
            visit.expect(player.getMainHandItem().is(coverItem), "中键没有选到交叉点的盖板");
        }
        if (tick == 320) {
            visit.expect(clicks == 2, "客户端没有拆下蓝晶层");
            checkEmpty(STRAIGHT, WireRoute.EAST_WEST);
            visit.expect(level.getBlockState(STRAIGHT).getValue(SapphireWireBlock.POWERED), "下层断电");
        }
        if (tick == 346) {
            visit.expect(player.getMainHandItem().is(wire.asItem()), "拆除盖板后中键没有选到蓝晶粉");
            visit.expect(clicks == 3, "客户端没有拆下盖板");
            visit.expect(level.getBlockState(STRAIGHT).is(wire), "拆盖板误拆了底线");
            visit.expect(!lostLayer, "客户端在拆线期间把下层显示成了空气");
            visit.expect(confirmed == 3, "客户端没有同步逐层拆线的最终状态");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(STRAIGHT).inflate(2));
            visit.expect(drops.isEmpty(), "创造模式拆线时产生了额外掉落");
            return visit.report();
        }
        return false;
    }

    /** 红石粉可能在检查前就被玩家拾起，背包增加的数量和地面的数量相加应为一 */
    private void checkRedstoneDrop() {
        int collected = player.getInventory().countItem(Items.REDSTONE) - previousRedstone;
        int ground = 0;
        var area = new AABB(MIXED).inflate(3);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            ItemStack stack = item.getItem();
            visit.expect(stack.is(Items.REDSTONE), "拆红石层时掉落了其他物品 " + stack);
            ground = ground + stack.getCount();
        }
        System.out.println("CROSSING DROP ground=" + ground + " picked=" + collected);
        visit.expect(ground + collected == 1, "只应掉落一份上层粉末");
    }

    /** 客户端先实际发出左键操作，在服务端回包前和之后的每一刻都检查剩下的层 */
    private void checkPrediction(BlockPos pos, int step) {
        Minecraft game = Minecraft.getInstance();
        if (clicks == step) {
            game.gameMode.startDestroyBlock(pos, Direction.UP);
            clicks = clicks + 1;
            System.out.println("CROSSING CLIENT step=" + step + " immediate=" + game.level.getBlockState(pos));
        }
        var local = game.level.getBlockState(pos);
        boolean plate = local.getBlock() instanceof CrossingBlock;
        boolean wireLeft = step == 2 && local.is(wire);
        if (!plate && !wireLeft) {
            lostLayer = true;
        }
        boolean topRemoved = plate && local.getValue(CrossingBlock.TOP) == CrossingBlock.Surface.EMPTY;
        if (step == confirmed && (wireLeft || step < 2 && topRemoved)) {
            confirmed = confirmed + 1;
            System.out.println("CROSSING SYNC step=" + step + " final=" + local);
        }
    }

    /** 坡脚和坡顶都不能被交叉线替换，也不应该消耗手里的第二份粉 */
    private void checkSlope() {
        BlockPos low = STRAIGHT.south(5).west(3);
        BlockPos high = low.east().above();
        level.setBlockAndUpdate(high.below(), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(low, wire.defaultBlockState());
        level.setBlockAndUpdate(high, wire.defaultBlockState());
        int before = dust.getCount();
        for (BlockPos pos : new BlockPos[]{low, high}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, cover);
            click(pos, false, 0.5, 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, dust);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit);
            visit.expect(level.getBlockState(pos).getBlock() == wire, "交叉点截断了爬坡线");
            visit.expect(dust.getCount() == before, "爬坡接头误扣蓝晶粉");
        }
        emptyHand();
    }

    /** 每次先完成下层，再装盖板、铺上层，最后补上两侧的接头 */
    private void setup(BlockPos center, boolean bend, boolean mixed) {
        Direction bottom = Direction.EAST;
        Direction top = Direction.SOUTH;
        if (bend) {
            bottom = Direction.SOUTH;
            top = Direction.EAST;
        }
        level.setBlockAndUpdate(center, wire.defaultBlockState());
        arm(center, Direction.WEST, false);
        arm(center, bottom, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, cover);
        click(center, false, 0.5, 0.5);
        checkCoverPick(center);
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        if (mixed) {
            player.setItemInHand(InteractionHand.MAIN_HAND, red);
        }
        click(center, false, 0.5, 0.5);
        checkCoverPick(center);
        arm(center, Direction.NORTH, mixed);
        arm(center, top, mixed);
        var handle = (BlockItem) WorkbenchMenu.stack("sapphire_lever", 1).getItem();
        var state = handle.getBlock().defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        level.setBlockAndUpdate(center.west(3), state);
        if (!mixed) {
            level.setBlockAndUpdate(center.north(3), state);
        }
        emptyHand();
    }

    /** 检查刚盖好的、已有两层粉的和拆过上层的三种盖板，带数据选取时也只给物品 */
    private void checkCoverPick(BlockPos pos) {
        var state = level.getBlockState(pos);
        ItemStack picked = state.getCloneItemStack(level, pos, true);
        visit.expect(picked.is(coverItem) && picked.getCount() == 1, "中键选取盖板失败 " + state);
    }

    /** 让两种粉线分别接上两个相邻格，便于观察红石逐格衰减 */
    private void arm(BlockPos center, Direction direction, boolean redstone) {
        Block material = wire;
        if (redstone) {
            material = Blocks.REDSTONE_WIRE;
        }
        for (int distance = 1; distance <= 2; distance = distance + 1) {
            level.setBlockAndUpdate(center.relative(direction, distance), material.defaultBlockState());
        }
    }

    /** 从上方对准实际选框，让游戏确定板面高度，再走生存玩家的右键逻辑 */
    private void click(BlockPos pos, boolean sneak, double east, double south) {
        Vec3 end = Vec3.atLowerCornerOf(pos).add(east, 0, south);
        var ray = new ClipContext(end.add(0, 0.95, 0), end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
        var hit = level.clip(ray);
        visit.expect(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos), "未选中目标 " + pos);
        visit.expect(hit.getDirection() == Direction.UP, "未选中上表面 " + pos);
        var state = level.getBlockState(pos);
        boolean crossing = state.getBlock() instanceof CrossingBlock;
        if (crossing || state.getValue(SapphireWireBlock.COVERED)) {
            double height = hit.getLocation().y - pos.getY();
            visit.expect(Math.abs(height - 0.125) < 0.001, "板面高度不符 " + height);
            System.out.println("CROSSING SURFACE " + player.getMainHandItem() + " height=" + height);
        }
        player.setShiftKeyDown(sneak);
        ItemStack held = player.getMainHandItem();
        var result = player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
        visit.expect(result.consumesAction(), "未处理铺线或拆线 " + pos);
    }

    /** 真实拉杆触发电源更新 */
    private void power(BlockPos pos) {
        var state = level.getBlockState(pos);
        var handle = (LeverBlock) state.getBlock();
        handle.pull(state, level, pos, player);
    }

    /** 比较上下层状态，连支撑一起拆掉时掉落表应包含两份粉和一块盖板 */
    private void check(BlockPos pos, WireRoute lower, boolean below, boolean above) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CrossingBlock)) {
            throw new IllegalStateException("交叉点丢失 " + state);
        }
        visit.expect(state.getValue(CrossingBlock.LOWER) == lower, "下层接错 " + state);
        visit.expect(state.getValue(SapphireWireBlock.POWERED) == below, "下层电平 " + state);
        visit.expect((state.getValue(CrossingBlock.POWER) > 0) == above, "上层电平 " + state);
        visit.expect(level.isEmptyBlock(pos.above()), "交叉点占据上方方块");
        int blue = 0;
        int redstone = 0;
        int plates = 0;
        var drops = Block.getDrops(state, level, pos, null, player, ItemStack.EMPTY);
        for (ItemStack stack : drops) {
            if (stack.is(dust.getItem())) {
                blue = blue + stack.getCount();
            } else if (stack.is(Items.REDSTONE)) {
                redstone = redstone + stack.getCount();
            } else if (stack.is(coverItem)) {
                plates = plates + stack.getCount();
            }
        }
        visit.expect(plates == 1 && blue + redstone == 2, "叠线掉落数量 " + drops);
        visit.expect(pos.equals(MIXED) == (redstone == 1), "上层粉线类型 " + drops);
        System.out.println("CROSSING CHECK " + pos + " state=" + state + " drops=" + drops);
    }

    /** 移走上层后必须保留下层的独立接头 */
    private void checkEmpty(BlockPos pos, WireRoute lower) {
        checkCoverPick(pos);
        var state = level.getBlockState(pos);
        visit.expect(state.getValue(CrossingBlock.TOP) == CrossingBlock.Surface.EMPTY, "上层没拆掉");
        visit.expect(state.getValue(CrossingBlock.LOWER) == lower, "拆上层时串线");
        visit.expect(state.getValue(CrossingBlock.POWER) == 0, "空盖板保持了上层电平");
    }

    /** 手中不留粉线，避免下一次操作又把上层补回去 */
    private void emptyHand() {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
