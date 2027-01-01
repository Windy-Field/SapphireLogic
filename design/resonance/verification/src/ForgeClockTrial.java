package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.converter.SignalPost;
import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.tools.logic.GateBlock;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 在隔离客户端直接量三路 Q 输出。最后断开一只与门，检验是否仍有隐藏倒计时 */
final class ForgeClockTrial implements TrialPlan {
    private static final int FIRST = 160;
    private static final int INTERVAL = 240;
    private static final int DURATION = 200;
    private static final int DECK = -7;
    private static final int[] COLUMNS = {-10, 2, 15};
    private static final int[] ROWS = {-22, 3, -22};
    private final FieldVisit visit;
    private final boolean kiln;
    private final boolean useDelay;
    private volatile Floor floor;
    private boolean opened;

    /** 两个种子分别覆盖高炉和穹顶，始终从实际生成的地坪确定计时板的位置 */
    ForgeClockTrial(MinecraftServer server, boolean kiln, boolean useDelay) {
        visit = new FieldVisit(server, false);
        this.kiln = kiln;
        this.useDelay = useDelay;
    }

    /** 仅为拍摄隐藏客户端的地坪，服务端仍使用完整场地 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 121 && !opened && floor != null) {
            floor.showTimers();
            opened = true;
        }
        // 供电时服务端会重新同步亮起的地面线，取景前只隐藏这些遮挡物
        if (floor != null && tick >= FIRST && (tick - FIRST) % INTERVAL == 14) {
            floor.hideSurface();
        }
        if (tick == FIRST + 48 || tick == FIRST + 145 || tick == FIRST + INTERVAL + 172) {
            if (tick > previous) {
                return tick;
            }
        }
        return 0;
    }

    /** 三个正常周期后做一次断线复测，不打开任何玩家的正式存档 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            visit.command("time of sapphirelogic:resonance set 1600");
            var search = new SiteSearch(visit.level, "induction_forge");
            floor = new Floor(visit, search, search.forge(kiln), useDelay);
        }
        if (floor != null) {
            floor.inspect(tick);
        }
        if (tick == FIRST + 4 * INTERVAL - 1) {
            return visit.report();
        }
        return false;
    }

    /** 从蓝钮到地下计数器再回到地面，所有读数均来自真实方块 */
    private static final class Floor extends ForgeFloor {
        private static final int GATES_PER_ROW = 7;
        private final boolean useDelay;
        private ForgeMeter meter;
        private BlockState disconnected;
        private int rising;
        private int pulses;
        private int highTicks;
        private int floorTicks;
        private int postTicks;
        private int lastCount;
        private boolean previousClock;
        private boolean previousOutput;

        /** 先在结构上空等区块加载 */
        Floor(FieldVisit visit, SiteSearch search, ChunkPos pos, boolean useDelay) {
            super(visit, search, pos);
            this.useDelay = useDelay;
            overview(0, 34, 0);
        }

        /** 开关和玩家走同一条交互路径，每一轮都包含一次试图续时的重复按键 */
        @Override
        void inspect(int tick) {
            if (tick == 112) {
                inspectFloor();
                protect();
                if (useDelay) {
                    replaceFeedback();
                }
                for (int column : LINES) {
                    place(gap(column), "sapphire_dust");
                }
                meter = new ForgeMeter(this, LINES.length);
                overview(0, 34, 0);
            }
            if (tick < FIRST) {
                return;
            }
            int round = (tick - FIRST) / INTERVAL;
            int age = (tick - FIRST) % INTERVAL;
            int index = round % LINES.length;
            int column = LINES[index];
            if (age == 0) {
                start(index, round == LINES.length);
            }
            if (age == 64) {
                panel(column, true);
                overview(COLUMNS[index] - 2, 13, ROWS[index] + 9);
            }
            measure(index, age);
            meter.sample();
            if (age == 20 || age == 190) {
                meter.verify(column);
            }
            if (age == 210) {
                if (disconnected == null) {
                    meter.verify(ForgeMeter.OFF);
                    visit.expect(highTicks == DURATION && pulses == 7, "供电时长或上升沿数量不对 " + highTicks + "/" + pulses);
                    visit.expect(postTicks == DURATION && floorTicks == DURATION, "接线柱和地面脉宽不符");
                    visit.expect(lastCount == 0, "复位后没有清空三位计数器");
                } else {
                    visit.expect(highTicks > DURATION && previousOutput, "与门断开后仍然在两百刻自动断电");
                    meter.verify(column);
                    panel(column, false);
                }
                System.out.println("FORGE CLOCK panel=" + column + " high=" + highTicks + " pulses=" + pulses
                        + " post=" + postTicks + " floor=" + floorTicks + " disconnected=" + (disconnected != null));
            }
            if (age == 230 && disconnected != null) {
                meter.verify(ForgeMeter.OFF);
                visit.expect(!previousOutput, "提前复位没有真正清空地下存储板");
                visit.level.setBlockAndUpdate(timeout(index), disconnected);
                System.out.println("FORGE CLOCK orange reset confirmed");
            }
        }

        /** 只在测试副本里把两列反相器换成等长延时，原来的计数器和复位线路保持原状 */
        private void replaceFeedback() {
            BlockItem item = (BlockItem) WorkbenchMenu.stack("sapphire_delay", 1).getItem();
            var delay = item.getBlock().defaultBlockState().setValue(DelayBody.DELAY, 2 * GATES_PER_ROW);
            delay = delay.setValue(BlockStateProperties.HORIZONTAL_FACING, turn.rotate(Direction.EAST));
            for (int index = 0; index < LINES.length; index = index + 1) {
                int left = COLUMNS[index] + 6;
                int front = ROWS[index] + 9;
                for (int row = 1; row <= GATES_PER_ROW; row = row + 1) {
                    removeInverter(at(left, DECK, front + row));
                    removeInverter(at(left + 2, DECK, front + row));
                }
                // 去掉原来绕回另一列的三格粉线，让一块延时器横跨两个接点
                for (int offset = 0; offset <= 2; offset = offset + 1) {
                    var bend = at(left + offset, DECK, front + GATES_PER_ROW + 1);
                    visit.expect(visit.level.getBlockState(bend).getBlock() instanceof SapphireWireBlock, "回路缺线");
                    visit.level.setBlockAndUpdate(bend, Blocks.AIR.defaultBlockState());
                }
                var middle = at(left + 1, DECK, front);
                visit.expect(visit.level.isEmptyBlock(middle), "延时板位置被占用 " + middle);
                var support = visit.level.getBlockState(at(left, DECK - 1, front));
                visit.level.setBlockAndUpdate(middle.below(), support);
                visit.level.setBlockAndUpdate(middle, delay);
                locked(middle);
            }
            System.out.println("FORGE CLOCK delay=14 cabinets=" + LINES.length);
        }

        /** 确认坐标落在原来的非门上，再替换测试副本中的方块 */
        private void removeInverter(BlockPos pos) {
            var state = visit.level.getBlockState(pos);
            visit.expect(state.getBlock() instanceof GateBlock, "计时板缺少非门 " + pos);
            visit.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        /** 地上的接线柱和地下的粉线、交叉点与门都属于受保护的固定回路 */
        private void protect() {
            visit.command("gamemode creative");
            var actors = visit.level.getEntitiesOfClass(CopperKnight.class, room());
            visit.expect(actors.size() == 1 && actors.getFirst().phase() == Phase.SLEEP, "初始状态不对");
            for (int index = 0; index < LINES.length; index = index + 1) {
                BlockPos output = at(seat(LINES[index]), 2, PANEL);
                visit.expect(visit.level.getBlockState(output).getBlock() instanceof SignalPost, "面板缺少接线柱");
                locked(output);
                locked(at(COLUMNS[index], DECK, ROWS[index] + 3));
                locked(at(COLUMNS[index], DECK, ROWS[index] + 4));
                locked(at(COLUMNS[index] - 8, DECK + 3, ROWS[index] + 8));
                locked(timeout(index));
            }
        }

        /** 即使是创造玩家也不能在检修层改接内部线路 */
        private void locked(BlockPos pos) {
            var before = visit.level.getBlockState(pos);
            visit.expect(!before.isAir(), "检查点为空 " + pos);
            visit.player.gameMode.destroyBlock(pos);
            visit.expect(visit.level.getBlockState(pos) == before, "能拆掉计时器的元件 " + pos);
        }

        /** 只在最后一轮由测试夹具取下末级与门，玩家仍然不能拆动它 */
        private void start(int index, boolean disable) {
            if (disable) {
                BlockPos gate = timeout(index);
                disconnected = visit.level.getBlockState(gate);
                visit.expect(disconnected.getBlock() instanceof GateBlock, "找不到末级与门");
                visit.level.setBlockAndUpdate(gate, Blocks.AIR.defaultBlockState());
            }
            pulses = 0;
            highTicks = 0;
            floorTicks = 0;
            postTicks = 0;
            rising = -1;
            lastCount = -1;
            previousClock = true;
            previousOutput = false;
            panel(LINES[index], true);
            overview(0, 34, 0);
        }

        /** 逐刻读主存储器和三位计数，并确认未选中的两块板始终不输出 */
        private void measure(int index, int age) {
            int x = COLUMNS[index];
            int z = ROWS[index];
            boolean output = live(index);
            int column = LINES[index];
            var post = at(seat(column), 2, PANEL);
            if (visit.level.getBlockState(post).getValue(SignalPost.VALUE) > 0) {
                postTicks = postTicks + 1;
            }
            var input = at(column, 2, FAR_LAMP);
            if (visit.level.getBlockState(input).getValue(SapphireWireBlock.POWERED)) {
                floorTicks = floorTicks + 1;
            }
            var generator = at(x + 6, DECK, z + 6);
            boolean clock = visit.level.getBlockState(generator).getValue(BlockStateProperties.POWERED);
            if (output) {
                if (!previousOutput) {
                    rising = age;
                }
                highTicks = highTicks + 1;
                if (!previousClock && clock) {
                    pulses = pulses + 1;
                }
            }
            int value = count(x, z);
            if (output != previousOutput || value != lastCount) {
                System.out.println("FORGE BITS x=" + x + " age=" + age + " fromStart=" + (age - rising)
                        + " Q=" + output + " count=" + value);
            }
            for (int other = 0; other < LINES.length; other = other + 1) {
                if (other != index && live(other)) {
                    throw new IllegalStateException("未选机柜意外通电 " + other);
                }
            }
            previousOutput = output;
            previousClock = clock;
            lastCount = value;
        }

        /** 三块板分别代表一、二、四，读取时不依赖柜顶的选区灯 */
        private int count(int x, int z) {
            int value = 0;
            for (int bit = 0; bit < 3; bit = bit + 1) {
                var cell = at(x + 3 - 6 * bit, DECK, z + 9);
                if (visit.level.getBlockState(cell).getValue(MemoryBoard.OUTPUT)) {
                    value = value + (1 << bit);
                }
            }
            return value;
        }

        /** 从地下主存储单元的前端读取 Q */
        private boolean live(int index) {
            var cell = at(COLUMNS[index], DECK, ROWS[index] + 3);
            return visit.level.getBlockState(cell).getValue(MemoryBoard.OUTPUT);
        }

        /** 计数到七时，这只与门会把信号送到复位端 */
        private BlockPos timeout(int index) {
            return at(COLUMNS[index] - 6, DECK, ROWS[index] + 16);
        }

        /** 俯视时机柜在上方，入口在下方 */
        private void overview(int x, int height, int z) {
            var point = at(x, height, z);
            float yaw = turn.rotate(Direction.NORTH).toYRot();
            String position = (point.getX() + 0.5) + " " + point.getY() + " " + (point.getZ() + 0.5);
            visit.command("execute in sapphirelogic:resonance run tp @s " + position + " " + yaw + " 90");
        }

        /** 只刷新战斗层，已经隐藏的整片屋架不需要反复遍历 */
        private void hideSurface() {
            hide(1, 4);
        }

        /** 隐藏地面和屋架，保留机柜下面真实的接线柱 */
        private void showTimers() {
            hide(-1, 26);
        }

        /** 拍摄期间隐藏指定高度的客户端方块，服务器照常结算所有电平 */
        private void hide(int bottom, int top) {
            var world = Minecraft.getInstance().level;
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            for (BlockPos point : BlockPos.betweenClosed(at(-25, bottom, -25), at(25, top, 25))) {
                var state = world.getBlockState(point);
                if (!state.isAir() && !(state.getBlock() instanceof SignalPost)) {
                    world.setBlock(point, Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }
    }
}
