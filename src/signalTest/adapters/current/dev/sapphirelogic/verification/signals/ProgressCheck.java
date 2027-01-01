package dev.sapphirelogic.verification.signals;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import dev.sapphirelogic.tools.progress.CircuitProgress;
import dev.sapphirelogic.tools.wire.WireLayers;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 使用游戏里的真实方块、菜单和进度管理器检查玩家操作，不直接授予测试结果 */
final class ProgressCheck {
    private static final BlockPos FIRST = new BlockPos(29, 90, 31);
    private static final String[] GATES = {
            "and_gate", "and_gate", "or_gate", "not_gate", "nand_gate", "nor_gate", "xor_gate", "xnor_gate"
    };
    private final ServerLevel level;
    private final ServerPlayer player;
    private final Circuit circuit;

    /** 在时序实验下方占用一层临时试验台，方块横跨区块边界 */
    ProgressCheck(GameTestHelper game) {
        level = game.getLevel();
        // 原版测试玩家有独立的进度存档和消息连接，能接收方块操作提示
        player = game.makeMockServerPlayerInLevel();
        circuit = new Circuit(level, FIRST, Direction.NORTH);
    }

    /** 正常完成、重复点击和旁观者都要检查，结束后释放背包与试验台 */
    void verify(GameTestHelper game) {
        player.snapTo(FIRST.getX(), FIRST.getY() + 1, FIRST.getZ());
        try {
            new WorldNamesCheck(level).verify(player);
            checkInventory();
            checkGates();
            checkRegister();
            checkTape();
            checkCrossing();
            ServerPlayer observer = (ServerPlayer) game.makeMockServerPlayer(GameType.SPECTATOR);
            CircuitProgress.award(observer, "crossing");
            require(!done(observer, "crossing"), "旁观者取得了交叉线进度");
            System.out.println("LAB PROGRESS OK inventory gates memory tape crossing spectator");
        } finally {
            player.containerMenu = player.inventoryMenu;
            player.getInventory().clearContent();
            circuit.clear();
            level.getServer().getPlayerList().remove(player);
        }
    }

    /** 原版背包条件必须认蓝宝石，不认石头 */
    private void checkInventory() {
        var inventory = player.getInventory();
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, inventory, new ItemStack(Items.STONE));
        require(!done(player, "circuits"), "普通石头解锁了蓝晶页");
        ItemStack gem = WorkbenchMenu.stack("sapphire", 1);
        inventory.add(gem.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, inventory, gem);
        require(done(player, "circuits"), "蓝宝石没有解锁蓝晶页");
    }

    /** 每次都经过装配按钮，缺材料和重复的与门不能提前满足七种门 */
    private void checkGates() {
        BlockPos pos = FIRST.west(2);
        BlockState state = GameBridge.block("assembly_bench").defaultBlockState();
        circuit.support(pos);
        circuit.put(pos, state);
        var provider = state.getMenuProvider(level, pos);
        for (int index = 0; index < GATES.length; index = index + 1) {
            WorkbenchMenu menu = (WorkbenchMenu) provider.createMenu(index, player.getInventory(), player);
            player.containerMenu = menu;
            int plan = menu.planIndex(GATES[index]);
            require(plan >= 0, "没有装配方案 " + GATES[index]);
            require(menu.clickMenuButton(player, WorkbenchMenu.SELECT + plan), "无法选择装配方案");
            require(!menu.clickMenuButton(player, WorkbenchMenu.ASSEMBLE), "缺料时装配成功");
            require(!done(player, "all_gates"), "没有集齐七种门就解锁了挑战");
            for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
                menu.getSlot(slot).set(menu.cost(slot));
            }
            require(menu.clickMenuButton(player, WorkbenchMenu.ASSEMBLE), "装配失败 " + GATES[index]);
            require(done(player, "first_gate"), "装配后没有记录第一道门");
            player.containerMenu = player.inventoryMenu;
        }
        require(done(player, "all_gates"), "集齐七种门后仍未完成");
    }

    /** 点击中央只接唯一可选边，两侧都有板时保持原状，再从中间读出 1101 */
    private void checkRegister() {
        String word = "1101";
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int bit = 0; bit < word.length(); bit = bit + 1) {
            BlockPos pos = FIRST.east(bit);
            circuit.support(pos);
            BlockState state = GameBridge.block("memory_cell").defaultBlockState();
            circuit.put(pos, state.setValue(MemoryBoard.OUTPUT, word.charAt(bit) == '1'));
        }
        click(FIRST, true, 0);
        click(FIRST.east(), true, 0);
        BlockState middle = level.getBlockState(FIRST.east());
        require(middle.getValue(MemoryBoard.LEFT), "中央点击没有接到唯一邻居");
        require(!middle.getValue(MemoryBoard.RIGHT), "两侧都有板时误改了接缝");
        click(FIRST.east(), true, 0.35);
        click(FIRST.east(3), true, 0);
        require(!done(player, "thirteen"), "自动拼接时提前授予读数进度");
        click(FIRST.east(2), false, 0);
        require(done(player, "thirteen"), "没有从中间一位读到十三");
        require(!done(player, "hold_bit"), "选中的 Q 为 0 也算保持成功");
        click(FIRST, false, 0);
        require(done(player, "hold_bit"), "D 灭而 Q 亮时没有记录保持");
        int experience = player.totalExperience;
        click(FIRST, false, 0);
        require(player.totalExperience == experience, "重复查看寄存器时重复发放经验");
    }

    /** 全空纸带不会解锁，快捷启动和菜单启动都应记录有亮灭变化的程序 */
    private void checkTape() {
        BlockPos pos = FIRST.south(2);
        circuit.support(pos);
        circuit.put(pos, ReaderModule.BLOCK.defaultBlockState());
        ReaderEntity reader = (ReaderEntity) level.getBlockEntity(pos);
        reader.setItem(0, new ItemStack(Items.PAPER));
        require(reader.press(0), "无法在白纸上打孔");
        require(reader.press(0), "无法制备空白程序");
        click(pos, true, 0);
        require(!done(player, "eight_beats"), "空白纸带也解锁了节拍");
        click(pos, true, 0);
        require(reader.press(0), "无法编排纸带");
        click(pos, true, 0);
        require(done(player, "eight_beats"), "潜行播放没有记录节拍");

        // 撤销一次已完成的条件，模拟同一玩家用菜单重新挑战
        var manager = level.getServer().getAdvancements();
        var entry = manager.get(Identifier.parse("sapphirelogic:eight_beats"));
        player.getAdvancements().revoke(entry, "action");
        var menu = reader.createMenu(1, player.getInventory(), player);
        player.containerMenu = menu;
        require(menu.clickMenuButton(player, ReaderMenu.PLAY), "菜单无法暂停");
        require(!done(player, "eight_beats"), "暂停也解锁了节拍");
        require(menu.clickMenuButton(player, ReaderMenu.PLAY), "菜单无法播放");
        require(done(player, "eight_beats"), "菜单播放没有记录节拍");
        player.containerMenu = player.inventoryMenu;
    }

    /** 只安装盖板时仍是一层线，在盖板上加红石粉后才算两层 */
    private void checkCrossing() {
        BlockPos pos = FIRST.north(2);
        circuit.wire(pos);
        WireLayers layers = new WireLayers();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, WorkbenchMenu.stack("insulating_cover", 1));
        layers.interact(player, level, InteractionHand.MAIN_HAND, hit);
        require(!done(player, "crossing"), "只盖绝缘盖板就记录了交叉");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.REDSTONE));
        layers.interact(player, level, InteractionHand.MAIN_HAND, hit);
        require(done(player, "crossing"), "实际铺上第二层后未解锁");
    }

    /** 由原版方块状态分发点击，偏移量决定点击哪一侧 */
    private void click(BlockPos pos, boolean sneak, double offset) {
        player.setShiftKeyDown(sneak);
        Vec3 point = Vec3.atCenterOf(pos).add(offset, 0, 0);
        BlockHitResult hit = new BlockHitResult(point, Direction.UP, pos, false);
        level.getBlockState(pos).useWithoutItem(level, player, hit);
        player.setShiftKeyDown(false);
    }

    /** 从个人进度读取实际完成状态，数据包缺失时直接报告注册名 */
    private boolean done(ServerPlayer user, String name) {
        var manager = level.getServer().getAdvancements();
        var entry = manager.get(Identifier.parse("sapphirelogic:" + name));
        require(entry != null, "未加载进度 " + name);
        var progress = user.getAdvancements().getOrStartProgress(entry);
        return progress.isDone();
    }

    /** 每个失败原因对应一次具体玩家操作 */
    private void require(boolean success, String reason) {
        if (!success) {
            throw new IllegalStateException(reason);
        }
    }
}
