package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 四位寄存器横跨区块边界，保持时钟为高并更改输入后再读档 */
final class MemoryTrial implements TrialPlan {
    private static final BlockPos FIRST = new BlockPos(46, 181, 32);
    private static final BlockPos BENCH = FIRST.offset(-3, 0, 2);
    private static final BlockPos CLOCK = FIRST.west(2);
    private static final BlockPos RESET = FIRST.east(5);
    private static final String WORD = "1101";
    private static final int[] PHOTOS = {117, 148, 183, 251, 285, 341};
    private final FieldVisit visit;
    private final ServerLevel level;
    private final boolean reviewing;
    private final WideRegister wide;
    private volatile boolean diagramOpened;
    private volatile boolean diagramClosed;
    private volatile boolean tableOpened;

    /** 只使用主世界，基础版与组合版的验证路径相同 */
    MemoryTrial(MinecraftServer server, boolean reviewing) {
        this(server, reviewing, new FieldVisit(server, false));
    }

    /** 进度页试验复用同一座四位电路和同一份错误记录 */
    MemoryTrial(MinecraftServer server, boolean reviewing, FieldVisit visit) {
        this.visit = visit;
        level = server.overworld();
        wide = new WideRegister(visit, level, FIRST.below(9));
        this.reviewing = reviewing;
        EditionTrial.check(visit);
    }

    /** 让玩家站在台阶上俯看寄存器，先拨数据拉杆，再让时钟上升，最后空手读数 */
    void demonstrate(int tick) {
        if (tick == 15) {
            platform();
            BlockPos step = FIRST.offset(2, 0, 4);
            level.setBlockAndUpdate(step, Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(step.above(), Blocks.SMOOTH_STONE.defaultBlockState());
            visit.player.connection.teleport(48.0, 183.0, 36.2, 180, 44);
        }
        if (tick == 35) {
            buildRow();
            writeInputs(false);
        }
        if (tick == 52) {
            click(CLOCK, false, 0);
        }
        if (tick == 76) {
            checkWord(false);
            visit.checkProgress("thirteen", false);
            click(FIRST.east(2), false, 0);
            visit.checkProgress("thirteen", true);
        }
    }

    /** 先用装配台制作一块，再操作四块横向拼接的实物 */
    @Override
    public boolean advance(int tick) {
        if (reviewing) {
            return reload(tick);
        }
        if (tick == 18) {
            visit.command("gamemode spectator");
            visit.command("tp @s 44.5 181 36.4 155 25");
            visit.command("time set 3000");
            visit.command("weather clear");
        }
        wide.advance(tick);
        if (tick == 65) {
            platform();
        }
        if (tick == 88) {
            visit.command("gamemode survival");
            visit.command("tp @s 44.5 181 36.4 155 25");
            fillBench();
        }
        if (tick == 202) {
            finishBench();
            buildRow();
            visit.command("gamemode spectator");
            visit.command("tp @s 48 184.7 36.6 180 53");
        }
        if (tick == 220) {
            writeInputs(false);
        }
        if (tick == 230) {
            click(CLOCK, false, 0);
        }
        if (tick == 245) {
            checkWord(false);
        }
        if (tick == 263) {
            writeInputs(true);
        }
        if (tick == 280) {
            checkWord(false);
        }
        if (tick == 302) {
            visit.command("tp @s 46.8 182.3 34.4 -153 47");
        }
        if (tick == 363) {
            visit.command("gamemode creative");
            visit.command("tp @s 48 181 36.5 180 32");
            visit.command("give @s sapphirelogic:memory_cell 4");
            return visit.report();
        }
        return false;
    }

    /** 在存档副本中验证高电平不会触发第二次写入，下一次上升沿仍应正常工作 */
    private boolean reload(int tick) {
        if (tick == 50) {
            checkWord(false);
            click(CLOCK, false, 0);
        }
        if (tick == 58) {
            checkWord(false);
            click(CLOCK, false, 0);
        }
        if (tick == 70) {
            checkWord(true);
            click(RESET, false, 0);
        }
        if (tick == 80) {
            for (int bit = 0; bit < WORD.length(); bit = bit + 1) {
                var state = level.getBlockState(FIRST.east(bit));
                visit.expect(!state.getValue(MemoryBoard.OUTPUT), "读档后整排未复位");
            }
            return visit.report();
        }
        return false;
    }

    /** 屏幕切换只在客户端进行，原理图和状态表各留一张实机图 */
    @Override
    public int photo(int tick, int previous) {
        if (reviewing) {
            return 0;
        }
        if (tick >= 128 && tick < 146 && !diagramOpened) {
            diagramOpened = press("diagram");
        }
        if (tick >= 155 && tick < 167 && !diagramClosed) {
            diagramClosed = press("back");
        }
        if (tick >= 169 && tick < 180 && !tableOpened) {
            tableOpened = press("table");
        }
        for (int time : PHOTOS) {
            if (previous < time && tick >= time && tick < time + 10) {
                return time;
            }
        }
        return 0;
    }

    /** 使用装配台本身的按钮，检查切换视图前后的槽位状态 */
    private boolean press(String name) {
        Minecraft game = Minecraft.getInstance();
        var screen = game.gui.screen();
        if (screen == null || !(game.player.containerMenu instanceof WorkbenchMenu menu)) {
            return false;
        }
        if (!menu.plan().result.equals("memory_cell")) {
            return false;
        }
        String title = Component.translatable("sapphirelogic.bench." + name).getString();
        for (var control : screen.children()) {
            if (control instanceof Button button && button.getMessage().getString().equals(title)) {
                button.onPress(new KeyEvent(257, 0, 0, false));
                boolean active = !name.equals("diagram");
                for (int index = 0; index <= menu.inputCount(); index = index + 1) {
                    if (menu.getSlot(index).isActive() != active) {
                        return false;
                    }
                }
                return true;
            }
        }
        return false;
    }

    /** 浅色石台便于看清四根蓝晶线，边沿与外部电路保持距离 */
    private void platform() {
        for (int east = -6; east <= 9; east = east + 1) {
            for (int south = -6; south <= 7; south = south + 1) {
                Block material = Blocks.SMOOTH_STONE;
                if (east == -6 || east == 9 || south == -6 || south == 7) {
                    material = Blocks.STONE_BRICKS;
                }
                level.setBlockAndUpdate(FIRST.offset(east, -1, south), material.defaultBlockState());
            }
        }
        put(BENCH, "assembly_bench");
    }

    /** 从背包按真实配方按钮填入三种材料 */
    private void fillBench() {
        click(BENCH, false, 0);
        WorkbenchMenu menu = (WorkbenchMenu) visit.player.containerMenu;
        int index = menu.planIndex("memory_cell");
        visit.expect(index >= 0, "装配台缺少存储单元配方");
        for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
            visit.player.getInventory().add(menu.cost(index, slot));
        }
        boolean filled = menu.clickMenuButton(visit.player, menu.fillButton(index));
        visit.expect(filled && menu.canAssemble(), "无法自动填入存储单元配方");
    }

    /** 验证成品和材料的数量，随后关闭窗口 */
    private void finishBench() {
        WorkbenchMenu menu = (WorkbenchMenu) visit.player.containerMenu;
        visit.expect(diagramOpened && diagramClosed, "原理图切换后槽位状态错误");
        visit.expect(tableOpened, "客户端没有打开存储单元真值表");
        visit.expect(menu.clickMenuButton(visit.player, WorkbenchMenu.ASSEMBLE), "装配失败");
        var output = menu.getSlot(menu.inputCount());
        ItemStack result = output.getItem().copy();
        visit.expect(result.is(block("memory_cell").asItem()) && result.getCount() == 1, "存储单元产物不符");
        visit.expect(!menu.canAssemble(), "重复消费了一份材料");
        for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
            visit.expect(menu.getSlot(slot).getItem().isEmpty(), "装配后还留有原料 " + slot);
        }
        visit.player.closeContainer();
        visit.expect(visit.player.getInventory().countItem(result.getItem()) == 1, "关闭窗口后成品没有回到背包");
        System.out.println("MEMORY BENCH crafted=" + result + " table=" + tableOpened);
    }

    /** 每个接缝只点一次，并从相反方向拆开再接回中间一对 */
    private void buildRow() {
        for (int bit = 0; bit < WORD.length(); bit = bit + 1) {
            BlockPos cell = FIRST.east(bit);
            put(cell, "memory_cell");
            put(cell.south(), "sapphire_dust");
            lever(cell.south(2));
            put(cell.north(), "sapphire_dust");
            put(cell.north(2), "sapphire_lamp");
            if (bit > 0) {
                click(cell.west(), true, 0.35);
            }
        }
        click(FIRST.east(2), true, -0.35);
        var open = level.getBlockState(FIRST.east(1));
        visit.expect(!open.getValue(MemoryBoard.RIGHT), "反向点击没有断开接缝");
        click(FIRST.east(2), true, -0.35);
        put(CLOCK.east(), "sapphire_dust");
        put(RESET.west(), "sapphire_dust");
        lever(CLOCK);
        lever(RESET);
    }

    /** 保持时钟为高，再把四个输入拨到与现有输出相反的状态 */
    private void writeInputs(boolean inverse) {
        for (int bit = 0; bit < WORD.length(); bit = bit + 1) {
            boolean high = WORD.charAt(bit) == '1';
            if (high || inverse) {
                click(FIRST.east(bit).south(2), false, 0);
            }
        }
    }

    /** 逐位核对两侧接缝、晶体值和前方独立的输出粉线 */
    private void checkWord(boolean inverse) {
        StringBuilder bits = new StringBuilder();
        for (int bit = 0; bit < WORD.length(); bit = bit + 1) {
            BlockPos cell = FIRST.east(bit);
            var state = level.getBlockState(cell);
            boolean expected = WORD.charAt(bit) == '1';
            if (inverse) {
                expected = !expected;
            }
            boolean high = state.getValue(MemoryBoard.OUTPUT);
            if (high) {
                bits.append('1');
            } else {
                bits.append('0');
            }
            visit.expect(high == expected, "存储错误 " + cell);
            visit.expect(state.getValue(MemoryBoard.LEFT) == (bit > 0), "左接缝错误 " + cell);
            visit.expect(state.getValue(MemoryBoard.RIGHT) == (bit < WORD.length() - 1), "右接缝错误 " + cell);
            var wire = level.getBlockState(cell.north());
            visit.expect(wire.getValue(BlockStateProperties.POWERED) == expected, "前端串电 " + cell);
        }
        System.out.println("MEMORY WORD " + bits + " reloaded=" + reviewing);
    }

    /** 从底板上方靠近左或右接缝的位置发起真正的空手交互 */
    private void click(BlockPos pos, boolean shift, double offset) {
        ItemStack saved = visit.player.getMainHandItem();
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        visit.player.setShiftKeyDown(shift);
        Vec3 point = Vec3.atBottomCenterOf(pos).add(offset, 0.19, 0);
        var hit = new BlockHitResult(point, Direction.UP, pos, false);
        level.getBlockState(pos).useWithoutItem(level, visit.player, hit);
        visit.player.setShiftKeyDown(false);
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, saved);
    }

    /** 放置落地拉杆并朝向寄存器正面 */
    private void lever(BlockPos pos) {
        var state = block("sapphire_lever").defaultBlockState();
        state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    /** 安装使用默认状态的底板、导线与灯 */
    private void put(BlockPos pos, String name) {
        level.setBlockAndUpdate(pos, block(name).defaultBlockState());
    }

    /** 使用本体命名空间在当前版本的注册表查找方块 */
    private Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:" + name));
    }
}
