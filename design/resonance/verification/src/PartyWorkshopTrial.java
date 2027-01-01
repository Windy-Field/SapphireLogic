package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.resonance.tools.travel.SafeLanding;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** 两人同刻操作同一台设备，核对个人界面、共享槽位、物品总数和进度 */
final class PartyWorkshopTrial implements TrialPlan {
    private static final BlockPos FLOOR = new BlockPos(0, 164, 0);
    private static final BlockPos BENCH = FLOOR.east(2).above();
    private static final BlockPos READER = FLOOR.west(2).above();
    private final FieldVisit visit;
    private TrialPlayer first;
    private TrialPlayer second;
    private ReaderMenu left;
    private ReaderMenu right;

    /** 独立测试客户端只负责加载区块，操作由两条不同的连接完成 */
    PartyWorkshopTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 本组以服务器物品、进度和菜单为准 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 等测试平台加载完成，再按时间切换到下一台机器 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            visit.command("execute in sapphirelogic:resonance run tp @s 0.5 168 6.5 180 35");
        }
        if (tick == 100) {
            prepare();
        }
        if (tick < 100) {
            return false;
        }
        first.receive();
        second.receive();
        if (tick == 105) {
            workbench();
        }
        if (tick == 111) {
            reader();
        }
        if (tick == 116) {
            removeTape();
        }
        if (tick == 125) {
            second.close();
            first.close();
            return visit.report();
        }
        return false;
    }

    /** 先让两位玩家出现在不同方格，再检查第三位访客的安全落点 */
    private void prepare() {
        for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-5, 0, -5), FLOOR.offset(5, 0, 5))) {
            visit.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        var bench = BuiltInRegistries.BLOCK.getValue(Identifier.parse("sapphirelogic:assembly_bench"));
        visit.level.setBlockAndUpdate(BENCH, bench.defaultBlockState());
        visit.level.setBlockAndUpdate(READER, ReaderModule.BLOCK.defaultBlockState());
        first = new TrialPlayer(visit.level, "SapphireAda", GameType.SURVIVAL, FLOOR.above());
        second = new TrialPlayer(visit.level, "SapphireBo", GameType.SURVIVAL, FLOOR.south().above());
        visit.expect(visit.level.players().contains(first.actor), "第一位玩家未加入维度");
        visit.expect(visit.level.players().contains(second.actor), "第二位玩家未加入维度");
        var feet = SafeLanding.find(visit.level, FLOOR.above());
        visit.expect(feet != null && !feet.equals(first.actor.blockPosition())
                && !feet.equals(second.actor.blockPosition()), "落点与站在平台上的玩家重叠");
        System.out.println("PARTY two independent connections ready at " + feet);
    }

    /** 两人打开同一方块，配方、材料和产物都必须只属于各自菜单 */
    private void workbench() {
        var provider = visit.level.getBlockState(BENCH).getMenuProvider(visit.level, BENCH);
        first.actor.openMenu(provider);
        second.actor.openMenu(provider);
        var owner = (WorkbenchMenu) first.actor.containerMenu;
        var other = (WorkbenchMenu) second.actor.containerMenu;
        visit.expect(owner != other, "装配台共用了同一菜单");
        int plan = owner.planIndex("and_gate");
        visit.expect(owner.clickMenuButton(first.actor, WorkbenchMenu.SELECT + plan), "第一位玩家不能选门");
        for (int index = 0; index < owner.inputCount(); index = index + 1) {
            owner.getSlot(index).set(owner.cost(index));
        }
        visit.expect(!other.canAssemble(), "另一位玩家读到了私有原料");
        visit.expect(!owner.clickMenuButton(second.actor, WorkbenchMenu.ASSEMBLE), "另一位玩家提交了装配");
        visit.expect(owner.clickMenuButton(first.actor, WorkbenchMenu.ASSEMBLE), "正常装配失败");
        visit.expect(first.achieved("first_gate") && !second.achieved("first_gate"), "装配进度串号");
        ItemStack stolen = owner.quickMoveStack(second.actor, owner.inputCount());
        visit.expect(stolen.isEmpty(), "其他玩家移动了装配台的产物");
        ItemStack leftover = other.cost(0).copy();
        int count = leftover.getCount();
        var ingredient = leftover.getItem();
        other.getSlot(0).set(leftover);
        first.actor.closeContainer();
        visit.expect(second.actor.getInventory().countItem(ingredient) == 0, "同伴关窗提前取走余料");
        second.actor.closeContainer();
        visit.expect(second.actor.getInventory().countItem(ingredient) == count, "余料没有退回原来的背包");
        visit.expect(first.actor.getInventory().countItem(ingredient) == 0, "余料串给另一位玩家");
        System.out.println("PARTY workbench inventories and awards checked");
    }

    /** 两人打开一台读带机，程序应共享，播放进度只授予操作人 */
    private void reader() {
        var unit = (ReaderEntity) visit.level.getBlockEntity(READER);
        unit.setItem(0, new ItemStack(Items.PAPER));
        first.actor.openMenu(unit);
        second.actor.openMenu(unit);
        left = (ReaderMenu) first.actor.containerMenu;
        right = (ReaderMenu) second.actor.containerMenu;
        visit.expect(left.clickMenuButton(first.actor, 0), "纸带打孔失败");
        visit.expect(left.code() == right.code() && right.ready(), "共享纸带未更新");
        visit.expect(!right.clickMenuButton(first.actor, ReaderMenu.PLAY), "借用其他玩家的菜单播放");
        visit.expect(left.clickMenuButton(first.actor, ReaderMenu.PLAY), "播放失败");
        visit.expect(first.achieved("eight_beats") && !second.achieved("eight_beats"), "播放进度串号");
    }

    /** 玩家不能借用他人窗口转移共享纸带，正常取走后另一个窗口应为空 */
    private void removeTape() {
        visit.expect(left.quickMoveStack(second.actor, 0).isEmpty(), "读带机允许使用他人的背包");
        visit.expect(!right.quickMoveStack(second.actor, 0).isEmpty(), "第二位玩家取不出共享纸带");
        visit.expect(left.quickMoveStack(first.actor, 0).isEmpty(), "同一张纸带被取出两次");
        visit.expect(!left.loaded() && !right.loaded(), "共享槽位还保留旧纸带");
        checkReadOnly();
        first.actor.closeContainer();
        second.actor.closeContainer();
        System.out.println("PARTY shared tape checked");
    }

    /** 原玩家再次打开同一台机器，旧按钮不能生效。超出交互距离和旁观模式也只能查看 */
    private void checkReadOnly() {
        first.actor.closeContainer();
        var unit = (ReaderEntity) visit.level.getBlockEntity(READER);
        first.actor.openMenu(unit);
        visit.expect(!left.clickMenuButton(first.actor, ReaderMenu.SPEED), "已经关闭的旧窗口仍能调速");
        second.stand(FLOOR.above().east(10));
        visit.expect(!right.clickMenuButton(second.actor, ReaderMenu.SPEED), "走远后仍能修改机器");
        first.actor.setGameMode(GameType.SPECTATOR);
        first.actor.openMenu(unit);
        var view = (ReaderMenu) first.actor.containerMenu;
        visit.expect(!view.clickMenuButton(first.actor, ReaderMenu.SPEED), "旁观者改变了机器档位");
    }
}
