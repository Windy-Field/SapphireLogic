package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.content.converter.SignalPost;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 放置只认已经朝向这里的接头。之后可以用空手转弯，不会带着旁边一排一起改向 */
public final class PostControls implements UseBlockCallback {
    private static final Direction[] SIDES = Direction.values();

    /** 只有一个接头时沿原方向延伸，直接装在编译码器下面时向玩家站的一侧引出 */
    public static PostRoute placement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        Direction first = null;
        for (Direction side : SIDES) {
            if (PostLine.fits(level, pos, side)) {
                if (first != null) {
                    return PostRoute.between(first, side);
                }
                first = side;
            }
        }
        if (first == null) {
            return PostRoute.between(facing, facing.getOpposite());
        }
        if (first == Direction.UP && !(level.getBlockState(pos.above()).getBlock() instanceof SignalPost)) {
            return PostRoute.between(first, facing.getOpposite());
        }
        return PostRoute.between(first, first.getOpposite());
    }

    /** 点空面让接头朝向这一面。两端被其他柱子挡住时，潜行点柱身也能读数 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SignalPost)) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean powder = isDust(stack);
        if (!stack.isEmpty() && (!powder || player.isShiftKeyDown())) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) {
            return InteractionResult.SUCCESS;
        }
        PostRoute route = state.getValue(SignalPost.ROUTE);
        Direction face = hit.getDirection();
        if (!powder && (route.has(face) || player.isShiftKeyDown())) {
            show(user, state);
            return InteractionResult.SUCCESS;
        }
        if (!player.mayBuild() || !server.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (powder) {
            configure(server, user, hit, state, stack);
        } else {
            turn(server, hit, state);
        }
        return InteractionResult.SUCCESS;
    }

    /** 拿粉末点末端改接头，不消耗粉。潜行持粉时保留原版的贴面铺线 */
    private boolean isDust(ItemStack held) {
        if (held.is(Items.REDSTONE)) {
            return true;
        }
        return held.getItem() instanceof BlockItem block && block.getBlock() instanceof SapphireWireBlock;
    }

    /** 一头已接主线时自动选另一头，整排中间的柱子不能改成粉线口 */
    private void configure(ServerLevel level, ServerPlayer player, BlockHitResult hit,
                           BlockState state, ItemStack held) {
        BlockPos pos = hit.getBlockPos();
        PostRoute route = state.getValue(SignalPost.ROUTE);
        PostMode current = state.getValue(PostMode.MODE);
        Direction tip = PostMode.tip(state);
        if (current == PostMode.BUS) {
            boolean first = PostLine.fits(level, pos, route.first);
            boolean second = PostLine.fits(level, pos, route.second);
            if (first && second) {
                WirePlatform.show(player, Component.translatable("sapphirelogic.post.middle"));
                return;
            }
            tip = route.first;
            if (first || !second && hit.getDirection() == route.second) {
                tip = route.second;
            }
        }
        PostMode mode = PostMode.next(current, held);
        BlockState next = PostMode.configure(state, mode, tip);
        if (level.setBlockAndUpdate(pos, next)) {
            show(player, next);
        }
    }

    /** 空手转向时，原来接粉的铜套随外端一起转动 */
    private void turn(ServerLevel level, BlockHitResult hit, BlockState state) {
        PostRoute route = state.getValue(SignalPost.ROUTE);
        Direction keep = pivot(level, hit, route);
        Direction face = hit.getDirection();
        BlockState next = state.setValue(SignalPost.ROUTE, PostRoute.between(keep, face));
        Direction tip = PostMode.tip(state);
        if (tip != keep) {
            tip = face;
        }
        level.setBlockAndUpdate(hit.getBlockPos(), PostMode.configure(next, state.getValue(PostMode.MODE), tip));
    }

    /** 提示同时告诉玩家这格负责什么、当前传了多少 */
    private void show(ServerPlayer user, BlockState state) {
        String key = "sapphirelogic.post." + state.getValue(PostMode.MODE).getSerializedName();
        WirePlatform.show(user, Component.translatable(key, state.getValue(SignalPost.VALUE)));
    }

    /** 只有一边接通时保留这一边。两边状态相同时，保留离准星较近的接头 */
    private Direction pivot(Level level, BlockHitResult hit, PostRoute route) {
        BlockPos pos = hit.getBlockPos();
        boolean first = PostLine.fits(level, pos, route.first);
        boolean second = PostLine.fits(level, pos, route.second);
        if (first != second) {
            if (first) {
                return route.first;
            }
            return route.second;
        }
        Vec3 point = hit.getLocation();
        double firstDistance = point.distanceToSqr(Vec3.atCenterOf(pos.relative(route.first)));
        double secondDistance = point.distanceToSqr(Vec3.atCenterOf(pos.relative(route.second)));
        if (secondDistance < firstDistance) {
            return route.second;
        }
        return route.first;
    }
}
