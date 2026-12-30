package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

import java.util.List;

/** 读取原版的锻场记录，保护范围只取厂房本身，不包含周围修坡的地基 */
public final class ForgeArea {
    static final Identifier CUT_COPPER = Identifier.parse("minecraft:waxed_cut_copper");
    private static final int SPARES = 2;
    public static final int TRACK_GAP = 14;
    static final List<Integer> COLUMNS = List.of(-TRACK_GAP, 0, TRACK_GAP);
    static final int BOARD_ROW = -22;
    static final int SOCKET_ROW = -20;
    private static final int LINK_END = 4;
    private static final int LAST_ROW = 19;
    private static final int LEGACY_WIRES = 355;
    private static final int LEGACY_GAPS = 3;
    private static final Identifier LEGACY_CORNER = Identifier.parse("minecraft:waxed_oxidized_cut_copper");
    private static final int LEGACY_EDGE = 21;
    private static final int LEGACY_DIAMOND = 9;
    private static final int LEGACY_RADIUS = 3;
    private final PoolElementStructurePiece piece;
    private final ServerLevel level;
    private final BoundingBox bounds;
    private final Rotation turn;
    final BlockPos center;
    final boolean routed;
    final boolean physicalTimer;

    /** 以锻场的实际模板角点和朝向还原电路所在平面 */
    private ForgeArea(ServerLevel level, PoolElementStructurePiece piece) {
        this.level = level;
        this.piece = piece;
        bounds = piece.getBoundingBox();
        turn = piece.getRotation();
        center = piece.getPosition().offset(ForgeDrawing.origin(bounds.getYSpan()).rotate(turn));
        physicalTimer = hasTimer(piece);
        // 旧锻场的中央没有这扇异或门，仍按旧图纸的原有粉线和缺口计算上限
        BlockPos junction = at(0, -1);
        routed = physicalTimer || SapphireSignal.loaded(level, junction)
                && level.getBlockState(junction).getBlock() instanceof GateBlock;
    }

    /** 按生成时使用的模板区分新旧接法，不能因某个区块暂未加载就启动旧倒计时 */
    private static boolean hasTimer(PoolElementStructurePiece piece) {
        if (piece.getElement() instanceof SinglePoolElement element) {
            var name = element.getTemplateLocation();
            return name != null && name.getPath().endsWith("_timed");
        }
        return false;
    }

    /** 只处理谐振界中已经生成的锻场，不把普通玩家建筑识别成挑战区 */
    public static ForgeArea find(ServerLevel level, BlockPos pos) {
        var piece = ChallengeSite.forge(level, pos);
        if (piece == null) {
            return null;
        }
        return new ForgeArea(level, piece);
    }

    /** 额度以整座锻场的原始图纸为准，拆线、补线和揭盖都不会改变上限 */
    public int limit() {
        if (!routed) {
            return LEGACY_WIRES + LEGACY_GAPS + SPARES;
        }
        ForgeDrawing drawing = ForgeDrawing.find(level, piece);
        if (drawing == null) {
            return 0;
        }
        return drawing.repairedSize() + SPARES;
    }

    /** 图纸丢失或中央区块未加载时先保留线路，不能把原装粉线误判成玩家补线 */
    public boolean originalWire(BlockPos point) {
        if (!SapphireSignal.loaded(level, at(0, -1))) {
            return true;
        }
        BlockPos local = localPosition(point);
        if (!routed) {
            return legacyWire(point, local);
        }
        ForgeDrawing drawing = ForgeDrawing.find(level, piece);
        return drawing == null || drawing.original(local);
    }

    /** 1.15.0 和 1.15.1 的旧图纸用铜槽承托粉线，中央两枚菱形里的绿铜装饰要单独排除 */
    private boolean legacyWire(BlockPos point, BlockPos local) {
        if (local.getY() != 0) {
            return false;
        }
        int column = local.getX();
        int row = local.getZ();
        if (row == BOARD_ROW) {
            // 机柜内那一格粉线直接铺在黑石上，位于门和存储单元之间
            for (int lane : COLUMNS) {
                BlockPos board = boardAt(lane);
                if (board != null && board.distManhattan(point) == 1) {
                    return true;
                }
            }
        }
        if (Math.abs(column) > LEGACY_EDGE || Math.abs(row) > LEGACY_EDGE) {
            return false;
        }
        var tile = BuiltInRegistries.BLOCK.getKey(level.getBlockState(point.below()).getBlock());
        if (tile.equals(CUT_COPPER)) {
            return true;
        }
        int radius = Math.abs(column) + Math.abs(Math.abs(row) - LEGACY_DIAMOND);
        return tile.equals(LEGACY_CORNER) && radius != LEGACY_RADIUS;
    }

    /** 按入口和侧墙两个方向量出格数，转过九十度的锻场也能直接查原图 */
    private BlockPos localPosition(BlockPos point) {
        BlockPos delta = point.subtract(center);
        Direction east = turn.rotate(Direction.EAST);
        Direction south = front();
        int column = delta.getX() * east.getStepX() + delta.getZ() * east.getStepZ();
        int row = delta.getX() * south.getStepX() + delta.getZ() * south.getStepZ();
        return new BlockPos(column, delta.getY(), row);
    }

    /** 从实际模板读取朝向，不区分高炉和穹顶 */
    Direction front() {
        return turn.rotate(Direction.SOUTH);
    }

    /** 只允许沿本座建筑的战斗地面追踪粉线 */
    boolean insideFloor(BlockPos point) {
        return point.getY() == center.getY() && bounds.isInside(point);
    }

    /** 放线和选区共用一次实地计数，未载入全部区块时不能据此分配额度 */
    WireCount count() {
        WireCount result = new WireCount();
        int firstX = SectionPos.blockToSectionCoord(bounds.minX());
        int lastX = SectionPos.blockToSectionCoord(bounds.maxX());
        int firstZ = SectionPos.blockToSectionCoord(bounds.minZ());
        int lastZ = SectionPos.blockToSectionCoord(bounds.maxZ());
        for (int x = firstX; x <= lastX; x = x + 1) {
            for (int z = firstZ; z <= lastZ; z = z + 1) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    return null;
                }
                countWires(chunk, result);
            }
        }
        return result;
    }

    /** 每个区块只查找一次，贴着建筑外墙铺的线不占用场内额度 */
    private void countWires(LevelChunk chunk, WireCount result) {
        var area = chunk.getPos();
        int left = Math.max(bounds.minX(), area.getMinBlockX());
        int right = Math.min(bounds.maxX(), area.getMaxBlockX());
        int front = Math.max(bounds.minZ(), area.getMinBlockZ());
        int back = Math.min(bounds.maxZ(), area.getMaxBlockZ());
        int bottom = bounds.minY();
        int top = bounds.maxY();
        if (routed) {
            // 新锻场只能在地坪上铺粉，旧锻场可能还在别处有玩家加的线
            bottom = center.getY();
            top = bottom;
        }
        for (BlockPos pos : BlockPos.betweenClosed(left, bottom, front, right, top, back)) {
            var state = chunk.getBlockState(pos);
            if (state.getBlock() instanceof SapphireWireBlock) {
                result.total = result.total + 1;
                if (routed && state.getValue(SapphireWireBlock.POWERED)) {
                    result.live = result.live + 1;
                }
            }
        }
    }

    /** 断电区增减粉线时，也要避免让另一条正在通电的线路超过半场 */
    static final class WireCount {
        int total;
        private int live;

        /** 拆一格传入负一，铺一格传入一。全场断电时可以自由调整 */
        boolean allowsChange(int change) {
            return live == 0 || ForgeLoad.inRange(live, total + change);
        }
    }

    /** 中央分区电路与机柜里的短线固定，前后两排的粉线可以断电检修 */
    public boolean serviceWire(BlockPos point) {
        if (!routed) {
            return true;
        }
        BlockPos local = localPosition(point);
        int row = Math.abs(local.getZ());
        return local.getY() == 0 && row > LINK_END && row <= LAST_ROW;
    }

    /** 绿白边线分开六个检修区，跨区信号统一经过中央的门电路 */
    public boolean joinsLanes(BlockPos point) {
        Direction east = turn.rotate(Direction.EAST);
        int distance = point.getX() - center.getX();
        if (east.getAxis() == Direction.Axis.Z) {
            distance = point.getZ() - center.getZ();
        }
        int boundary = TRACK_GAP / 2;
        int column = Math.abs(distance);
        if (column != boundary && column != boundary + 1) {
            return false;
        }
        int step = 1;
        if (column > boundary) {
            step = -1;
        }
        if (distance < 0) {
            step = -step;
        }
        BlockPos other = point.relative(east.getAxis(), step);
        // 粉线还可以沿台阶爬一格，隔离时也要看台阶的上下两端
        for (int height = -1; height <= 1; height = height + 1) {
            var state = level.getBlockState(other.above(height));
            if (state.getBlock() instanceof SapphireWireBlock) {
                return true;
            }
        }
        return false;
    }

    /** 门只能装回三座机柜的凿纹铜座上 */
    public boolean socket(BlockPos point) {
        int row = BOARD_ROW;
        if (routed) {
            row = SOCKET_ROW;
        }
        for (int x : COLUMNS) {
            if (at(x, row).equals(point)) {
                return true;
            }
        }
        return false;
    }

    /** 新版机柜中间是地下计时板的输出接线柱，旧机柜仍能直接读到存储单元 */
    BlockPos boardAt(int x) {
        for (int side : new int[]{-2, 2}) {
            BlockPos point = at(x + side, BOARD_ROW);
            if (!SapphireSignal.loaded(level, point)) {
                continue;
            }
            var block = level.getBlockState(point).getBlock();
            if (physicalTimer && block instanceof SignalPost) {
                return point;
            }
            if (!physicalTimer && block instanceof MemoryBoard) {
                return point;
            }
        }
        return null;
    }

    /** 将图纸上的线路坐标换成当前世界里的坐标 */
    BlockPos at(int x, int z) {
        return center.offset(new BlockPos(x, 0, z).rotate(turn));
    }
}
