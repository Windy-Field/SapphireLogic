package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.workbench.GateScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;

/** 用正式的物品标签和查看器拍摄装配、切换配方和替代材料三张图 */
final class BenchAlbum implements TrialPlan {
    private static final BlockPos BENCH = new BlockPos(0, 180, 0);
    private static final String FIRST = "and_gate";
    private static final String SECOND = "nand_gate";
    private static final int[] SHOTS = {118, 182, 252};
    private final FieldVisit visit;
    private final ViewerProbe viewer;
    private volatile boolean requested;
    private volatile boolean opened;

    /** 只有测试实例安装了真实查看器才允许进入这一组场景 */
    BenchAlbum(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        viewer = ViewerProbe.active();
        if (viewer == null) {
            throw new IllegalStateException("装配截图需要配方查看器");
        }
    }

    /** 先提供两份材料，让玩家在同一个窗口里依次查看与门和与非门 */
    @Override
    public boolean advance(int tick) {
        if (tick == 16) {
            visit.command("gamemode spectator");
            visit.command("tp @s 0.5 180 2.6 180 30");
            visit.command("time set 2500");
            visit.command("weather clear");
        }
        if (tick == 54) {
            openBench();
        }
        if (tick == 170) {
            WorkbenchMenu menu = (WorkbenchMenu) visit.player.containerMenu;
            visit.expect(requested && menu.plan().result.equals(SECOND), "查看器没有切换装配目标");
            visit.expect(menu.canAssemble() && menu.fillRevision() == 2, "材料没有按配方放入");
        }
        if (tick == 277) {
            visit.expect(opened, "替代材料页没有打开");
            return visit.report();
        }
        return false;
    }

    /** 通过查看器自己的转移入口进行补料，等界面更新完成再截图 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < 70) {
            return 0;
        }
        Minecraft game = Minecraft.getInstance();
        game.mouseHandler.onMove(game.getWindow().handle(), 3, 3, 0, 0);
        if (tick >= 136 && !requested && game.gui.screen() instanceof GateScreen screen) {
            if (viewer.count("assembly") > 0) {
                requested = viewer.transfer(screen, SECOND, true);
            }
        }
        if (tick >= 207 && !opened && viewer.count("alternatives") > 0) {
            viewer.show("alternatives");
            opened = true;
        }
        for (int shot : SHOTS) {
            if (tick >= shot && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 从当前注册的工作站打开菜单，使用它给出的原料数量 */
    private void openBench() {
        var level = visit.player.level();
        for (BlockPos pos : BlockPos.betweenClosed(BENCH.offset(-5, -1, -5), BENCH.offset(5, -1, 5))) {
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        var station = (BlockItem) ViewerGroup.ASSEMBLY.workstation().getItem();
        level.setBlockAndUpdate(BENCH, station.getBlock().defaultBlockState());
        visit.command("gamemode survival");
        var player = visit.player;
        player.openMenu(level.getBlockState(BENCH).getMenuProvider(level, BENCH));
        WorkbenchMenu menu = (WorkbenchMenu) player.containerMenu;
        for (String gate : new String[]{FIRST, SECOND}) {
            int index = menu.planIndex(gate);
            for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
                player.getInventory().add(menu.cost(index, slot));
            }
        }
        int button = menu.fillButton(menu.planIndex(FIRST));
        visit.expect(menu.clickMenuButton(player, button) && menu.canAssemble(), "装配台没有填好与门原料");
        menu.broadcastChanges();
    }
}
