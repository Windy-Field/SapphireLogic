package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 在独立的空中场地逐条铺回原楼梯，用正常站立的玩家实际走上和走下 */
final class StairWalker {
    private static final BlockPos ORIGIN = new BlockPos(8, 188, 8);
    private static final double STRIDE = 0.10;
    private static final int FLAGS = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS;
    private final ServerPlayer player;
    private final ServerLevel level;
    private int duration;
    private int lanes;
    private int treads;
    private int failures;

    /** 场地只在专用测试世界中使用 */
    StairWalker(ServerPlayer player) {
        this.player = player;
        level = player.level();
    }

    /** 同一条直道的两端都要能出发，保留前后楼板和所有头顶装饰 */
    void walk(StairModel model, BlockPos first, Direction facing, int steps, int gap) {
        int length = (steps - 1) * gap + 1;
        prepare(model, first, facing, length, steps);
        boolean loft = model.state(first).is(Blocks.SPRUCE_STAIRS) && steps == 5;
        int end = length - 1;
        if (loft) {
            end = length;
        }
        BlockPos start = ORIGIN.relative(facing.getOpposite());
        BlockPos finish = ORIGIN.relative(facing, end).above(steps);
        boolean up = cross(start, finish, facing);
        boolean down = cross(finish, start, facing.getOpposite());
        if (!up || !down) {
            failures = failures + 1;
            System.out.println("STAIR BLOCKED " + model.name() + " " + first + " " + facing
                    + " steps=" + steps + " up=" + up + " down=" + down);
        }
        lanes = lanes + 1;
        treads = treads + steps;
    }

    /** 不能因漏扫模板而得到零次检查全通过的结论 */
    void finish() {
        System.out.println("STAIR WALKS lanes=" + lanes + " steps=" + treads + " failures=" + failures);
        if (lanes < 40 || treads < 213 || failures != 0) {
            throw new IllegalStateException("楼梯通行检查失败 " + failures + " / " + lanes);
        }
    }

    /** 直接取模板中的方块状态，以免重新计算屋顶或漏掉低梁 */
    private void prepare(StairModel model, BlockPos first, Direction facing, int length, int steps) {
        for (int offset = -2; offset <= length + 1; offset = offset + 1) {
            for (int rise = -1; rise <= steps + 3; rise = rise + 1) {
                BlockPos source = first.relative(facing, offset).above(rise);
                BlockPos target = ORIGIN.relative(facing, offset).above(rise);
                BlockState state = model.state(source);
                level.setBlock(target, state, FLAGS);
            }
        }
        // 野外建筑最低一级的下层地面由地形提供，模板有时只含楼梯本身
        BlockPos floor = ORIGIN.relative(facing.getOpposite()).below();
        if (level.isEmptyBlock(floor)) {
            level.setBlock(floor, Blocks.STONE.defaultBlockState(), FLAGS);
        }
    }

    /** 起步后只施加水平移动和重力，抬脚、碰头、落地均由原版处理 */
    boolean cross(BlockPos start, BlockPos finish, Direction direction) {
        return cross(start, finish, direction, STRIDE);
    }

    /** 演练跨站用时可指定每刻的水平位移，台阶与障碍仍交给原版结算 */
    boolean cross(BlockPos start, BlockPos finish, Direction direction, double stride) {
        duration = 0;
        Vec3 initial = Vec3.atBottomCenterOf(start);
        player.setPos(initial);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.resetFallDistance();
        if (!level.noCollision(player, player.getBoundingBox())) {
            System.out.println("STAIR START BLOCKED " + start);
            return false;
        }
        int distance = Math.abs(finish.getX() - start.getX()) + Math.abs(finish.getZ() - start.getZ());
        double vertical = -0.08;
        int maxTicks = distance * 15 + 15;
        for (int tick = 0; tick < maxTicks; tick = tick + 1) {
            double moved = player.position().subtract(initial).horizontalDistance();
            double speed = Math.min(stride, Math.max(0, distance - moved));
            double before = moved;
            player.move(MoverType.SELF, new Vec3(direction.getStepX() * speed, vertical, direction.getStepZ() * speed));
            moved = player.position().subtract(initial).horizontalDistance();
            duration = tick + 1;
            if (moved >= distance - 0.001 && Math.abs(player.getY() - finish.getY()) < 0.01) {
                return true;
            }
            if (player.onGround()) {
                vertical = -0.08;
                if (speed > 0.01 && moved - before < 0.001) {
                    System.out.println("STAIR STOP " + player.position() + " direction=" + direction);
                    return false;
                }
            } else {
                vertical = (vertical - 0.08) * 0.98;
            }
        }
        System.out.println("STAIR END " + player.position() + " expected=" + finish);
        return false;
    }

    /** 返回上一段路线实际执行的移动次数 */
    int ticks() {
        return duration;
    }
}
