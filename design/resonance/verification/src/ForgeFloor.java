package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.tools.worldgen.ForgeArea;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 试玩存档和战斗测试沿用同一张图纸，也会核对旋转后的断点位置 */
abstract class ForgeFloor extends Expedition {
    static final int[] LINES = {-14, 0, 14};
    static final int PANEL = -22;
    static final int FAR_LAMP = -17;
    static final int LAMP = 20;
    static final int SOCKET = -20;
    static final int REPAIR_SUPPLY = LINES.length + 2;
    static final int WIRES = 435;

    /** 用自然生成的结构记录确定地基和朝向 */
    ForgeFloor(FieldVisit visit, SiteSearch search, ChunkPos position) {
        super(visit, search, position, search.forgeDepth(position));
    }

    /** 检查占地、初始线路和维修额度，返回控制柜开口所在的一侧 */
    int inspectFloor() {
        visit.expect(bounds.getXSpan() * bounds.getZSpan() == 55 * 56, "锻场外框尺寸错误");
        var forge = ForgeArea.find(visit.level, at(0, 2, 0));
        visit.expect(forge != null && forge.limit() == WIRES + REPAIR_SUPPLY, "锻场限额错误");
        visit.expect(ForgeArea.find(visit.level, at(27, 2, 0)) != null, "外廊没有受到保护");
        visit.expect(ForgeArea.find(visit.level, at(28, 2, 0)) == null, "保护区覆盖外侧地形");
        int wires = 0;
        for (int x = -27; x <= 27; x = x + 1) {
            for (int z = -27; z <= 28; z = z + 1) {
                BlockPos point = at(x, 2, z);
                var state = visit.level.getBlockState(point);
                if (state.getBlock() instanceof SapphireWireBlock) {
                    wires = wires + 1;
                    visit.expect(forge.originalWire(point), "图纸漏掉了原有粉线 " + point);
                    visit.expect(state.getValue(SapphireWireBlock.COVERED), "生成时有裸线");
                    visit.expect(!state.getValue(SapphireWireBlock.POWERED), "生成时已有线路供电");
                }
            }
        }
        visit.expect(wires == WIRES, "初始粉线数量异常 " + wires);
        for (int x : LINES) {
            BlockPos point = gap(x);
            visit.expect(visit.level.isEmptyBlock(point), "缺口位置错误 " + point);
            visit.expect(!forge.originalWire(point), "断点被误认成原装线路 " + point);
        }
        int side = 1;
        if (seat(0) < 0) {
            side = -1;
        }
        System.out.println("FORGE layout=" + side + " dust=" + wires + " rotation=" + turn);
        return side;
    }

    /** 把材料交到玩家手里，在实际地板上使用，经过锻场的放置保护 */
    void place(BlockPos point, String name) {
        var player = visit.player;
        ItemStack stack = WorkbenchMenu.stack(name, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = point.below();
        Vec3 top = Vec3.atCenterOf(floor).add(0, 0.5, 0);
        var hit = new BlockHitResult(top, Direction.UP, floor, false);
        player.gameMode.useItemOn(player, visit.level, stack, InteractionHand.MAIN_HAND, hit);
    }

    /** 机柜的排列左右镜像，存储板仍朝向场地里面 */
    int seat(int column) {
        var terminal = visit.level.getBlockState(at(column - 2, 2, PANEL)).getBlock();
        if (terminal instanceof MemoryBoard || terminal instanceof SignalPost) {
            return column - 2;
        }
        return column + 2;
    }

    /** 从同一个站位瞄准两只按钮，用实际的方块选框检查遮挡和生存触及距离 */
    void panel(int column, boolean on) {
        int seat = seat(column);
        int x = seat - 1;
        if (on) {
            x = seat + 1;
        }
        view(seat, 2, -19, x, 2, PANEL);
        BlockPos point = at(x, 2, PANEL);
        var player = visit.player;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var state = visit.level.getBlockState(point);
        Direction front = turn.rotate(Direction.SOUTH);
        visit.expect(state.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.WALL, "按钮没有装上墙");
        visit.expect(state.getValue(BlockStateProperties.HORIZONTAL_FACING) == front, "按钮没有朝向场内");
        Vec3 eye = player.getEyePosition();
        Vec3 target = state.getShape(visit.level, point).bounds().move(point).getCenter();
        var ray = new ClipContext(eye, target, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
        var hit = visit.level.clip(ray);
        visit.expect(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(point), "机罩挡住了按钮");
        double reach = eye.distanceTo(hit.getLocation());
        visit.expect(reach < 4.5 && hit.getDirection() == front, "按钮超出正面操作距离 " + reach);
        player.gameMode.useItemOn(player, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        System.out.println("FORGE BUTTON column=" + column + " blue=" + on + " distance=" + reach);
    }

    /** 在第一处分叉之前寻找断点，两种屋架的断点不在同一排 */
    BlockPos gap(int x) {
        for (int row = SOCKET + 1; row < FAR_LAMP; row = row + 1) {
            BlockPos point = at(x, 2, row);
            if (!wire(point)) {
                return point;
            }
        }
        throw new IllegalStateException("没有发现断点 " + x);
    }

    /** 以实际落地的方块判断此处是否已经铺线 */
    boolean wire(BlockPos point) {
        return visit.level.getBlockState(point).getBlock() instanceof SapphireWireBlock;
    }
}
