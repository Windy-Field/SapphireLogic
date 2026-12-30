package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.resonance.tools.arena.ArenaRegistry;
import dev.sapphirelogic.resonance.tools.arena.ArenaSession;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.signal.SapphireButton;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.sapphirelogic.resonance.tools.worldgen.ForgeArea.BOARD_ROW;
import static dev.sapphirelogic.resonance.tools.worldgen.ForgeArea.COLUMNS;
import static dev.sapphirelogic.resonance.tools.worldgen.ForgeArea.SOCKET_ROW;

/** 机柜只管选区和换柜。蓝钮经接线柱启动地下计时板，计数到七后由板上的与门复位 */
public final class ForgePanels {
    private static final Identifier BULB = Identifier.parse("minecraft:waxed_copper_bulb");
    private static final int SIDE_REACH = 3;
    private final ServerLevel level;
    private final ForgeArea forge;

    /** 按实际建筑的朝向寻找三柜，避免在每次挖线时加载机柜 */
    private ForgePanels(ServerLevel level, ForgeArea forge) {
        this.level = level;
        this.forge = forge;
    }

    /** 按键、重载、到期和退场都从当前世界查同一座锻场 */
    public static ForgePanels find(ServerLevel level, BlockPos pos) {
        var forge = ForgeArea.find(level, pos);
        if (forge == null) {
            return null;
        }
        return new ForgePanels(level, forge);
    }

    /** 只允许当前登记的守卫接管机关。未修好的蓝钮不影响正在工作的那一路 */
    boolean select(BlockPos pressed) {
        ArenaSession session = ArenaRegistry.get(level).find(forge.center);
        if (session == null || !session.current() || !cabinetsLoaded()) {
            return false;
        }
        if (!(level.getEntity(session.owner) instanceof ArenaGuardian guardian)) {
            return false;
        }
        if (!guardian.binding().official() || guardian.binding().session() != session) {
            return false;
        }
        for (int index = 0; index < COLUMNS.size(); index = index + 1) {
            int column = COLUMNS.get(index);
            BlockPos board = forge.boardAt(column);
            if (board == null) {
                continue;
            }
            if (key(board, false).equals(pressed)) {
                if (!start(session, index, board)) {
                    return false;
                }
            } else if (key(board, true).equals(pressed)) {
                session.cycle.stop();
            } else {
                continue;
            }
            session.changed();
            // 被按的按钮仍由原版处理，其余两柜通过各自的复位端断电
            for (int other : COLUMNS) {
                if (other != column) {
                    reset(other);
                }
            }
            indicators(session);
            return true;
        }
        return false;
    }

    /** 排除仍在复位的机柜，确认门和断点都接好再消耗本轮机会 */
    private boolean start(ArenaSession session, int index, BlockPos board) {
        if (!session.cycle.available(index)) {
            return false;
        }
        var release = level.getBlockState(key(board, true));
        if (!(release.getBlock() instanceof SapphireButton) || release.getValue(BlockStateProperties.POWERED)) {
            return false;
        }
        if (forge.routed) {
            var load = new ForgeLoad(level, forge);
            int column = COLUMNS.get(index);
            if (!load.check(column, board, forge.at(column, SOCKET_ROW))) {
                return false;
            }
        }
        long now = level.getGameTime();
        if (!session.cycle.start(index, now)) {
            return false;
        }
        if (!forge.physicalTimer) {
            session.cycle.startLegacyTimer(now);
        }
        return true;
    }

    /** 读档、自然到时或骑士退场时，统一清除已经失效的输出 */
    public boolean restore(ArenaSession session) {
        if (!forge.center.equals(session.center) || !cabinetsLoaded()) {
            return false;
        }
        // 重新载入时保留三位计数器和主存储单元，不能因为没有截止时间就把实体计时器清零
        boolean expired = !forge.physicalTimer && !session.cycle.legacyPowered(level.getGameTime());
        if (!session.current() || expired) {
            for (int column : COLUMNS) {
                reset(column);
            }
            if (session.cycle.legacyPending()) {
                session.cycle.stop();
                session.changed();
            }
        }
        indicators(session);
        return true;
    }

    /** 不在只加载了一半的机柜之间切换，避免留下两条通电的回路 */
    private boolean cabinetsLoaded() {
        for (int column : COLUMNS) {
            if (!SapphireSignal.loaded(level, forge.at(column - SIDE_REACH, BOARD_ROW))
                    || !SapphireSignal.loaded(level, forge.at(column + SIDE_REACH, BOARD_ROW))) {
                return false;
            }
        }
        return true;
    }

    /** 每个柜顶只装一盏居中的铜灯。它显示选区资格，不给下方粉线供电 */
    private void indicators(ArenaSession session) {
        var bulb = BuiltInRegistries.BLOCK.getValue(BULB);
        var previous = BuiltInRegistries.BLOCK.getValue(ForgeArea.CUT_COPPER);
        for (int index = 0; index < COLUMNS.size(); index = index + 1) {
            BlockPos board = forge.boardAt(COLUMNS.get(index));
            if (board == null) {
                continue;
            }
            BlockPos position = board.above(2);
            var current = level.getBlockState(position);
            // 旧图纸只替换正对存储板的原装铜块，不动其他材料
            if (current.is(bulb) || current.is(previous)) {
                boolean ready = session.current() && session.cycle.available(index);
                var next = bulb.defaultBlockState().setValue(BlockStateProperties.LIT, ready);
                if (current != next) {
                    level.setBlockAndUpdate(position, next);
                }
            }
        }
    }

    /** 同一游戏刻中另一个玩家刚按下的时钟也需要复位 */
    private void reset(int x) {
        BlockPos board = forge.boardAt(x);
        if (board == null) {
            return;
        }
        var memory = level.getBlockState(board);
        BlockPos clock = key(board, false);
        BlockPos release = key(board, true);
        if (!SapphireSignal.loaded(level, clock) || !SapphireSignal.loaded(level, release)) {
            return;
        }
        var input = level.getBlockState(clock);
        boolean writing = input.getBlock() instanceof SapphireButton && input.getValue(BlockStateProperties.POWERED);
        boolean live;
        if (forge.physicalTimer) {
            live = memory.getValue(SignalPost.VALUE) > 0;
        } else {
            live = memory.getValue(MemoryBoard.OUTPUT);
        }
        if (!live && !writing) {
            return;
        }
        var state = level.getBlockState(release);
        if (state.getBlock() instanceof SapphireButton button && !state.getValue(BlockStateProperties.POWERED)) {
            button.press(state, level, release, null);
        }
    }

    /** 按端口朝向找到蓝色写入钮或橙色复位钮 */
    private BlockPos key(BlockPos board, boolean reset) {
        Direction front = forge.front();
        if (!forge.physicalTimer) {
            front = level.getBlockState(board).getValue(MemoryBoard.FRONT);
        }
        if (reset) {
            return board.relative(front.getClockWise());
        }
        return board.relative(front.getCounterClockWise());
    }
}
