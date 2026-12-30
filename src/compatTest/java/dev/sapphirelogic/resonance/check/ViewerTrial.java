package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerBook;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import dev.sapphirelogic.tools.viewer.ViewerTransfer;
import dev.sapphirelogic.tools.workbench.GateScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;

/** 同一个新世界由服务端检查真实扣料，客户端检查查看器索引和填料按钮 */
final class ViewerTrial implements TrialPlan {
    private static final int TIMEOUT = 950;
    private static final int RESULT_SLOT = 3;
    private static final String CELL = "memory_cell";
    private final FieldVisit visit;
    private final ViewerProbe viewer;
    private final boolean combined;
    private final ViewerCatalogCheck catalog;
    private volatile Stage stage = Stage.LOADING;
    private volatile String failure;
    private int filledAt;

    /** 只有收到另一端确认，才允许继续下一步 */
    private enum Stage {
        LOADING, MISSING, SUPPLY, READY, SENT, ASSEMBLED, COMPLETE
    }

    /** 每个实例只加载一种配方查看器，避免把其他查看器的输出当作验证结果 */
    ViewerTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        combined = visit.level != null;
        viewer = ViewerProbe.active();
        catalog = new ViewerCatalogCheck(viewer, combined);
    }

    /** 服务端打开真实菜单，并独立确认预览、填料、装配和锁定操作 */
    @Override
    public boolean advance(int tick) {
        if (failure != null) {
            throw new IllegalStateException(failure);
        }
        if (tick > TIMEOUT) {
            throw new IllegalStateException("查看器测试超时 " + stage);
        }
        if (tick == 55) {
            openBench();
        }
        if (stage == Stage.SUPPLY) {
            WorkbenchMenu menu = menu();
            require(menu.selection() == 0 && menu.fillRevision() == 0, "缺料时切换了成品");
            require(menu.getSlot(0).getItem().getCount() == 1, "缺料时搬走了物品");
            menu.getSlot(7).set(WorkbenchMenu.stack("sapphire_contact", 1));
            menu.broadcastChanges();
            stage = Stage.READY;
        }
        if (stage == Stage.SENT) {
            WorkbenchMenu current = menu();
            if (current.fillRevision() != 1) {
                return false;
            }
            assemble(current);
            stage = Stage.ASSEMBLED;
        }
        if (stage == Stage.COMPLETE) {
            WorkbenchMenu menu = menu();
            require(!menu.clickMenuButton(visit.player, menu.fillButton(0)), "有成品时仍能切换");
            require(menu.fillRevision() == 1, "重复提交了填料请求");
            visit.player.closeContainer();
            System.out.println("COMPAT PASS memory_cell transfer verified");
            return visit.report();
        }
        return false;
    }

    /** 客户端轮询真实查看器，等待服务器把操作结果同步回来 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < 65 || tick % 5 != 0 || failure != null) {
            return 0;
        }
        try {
            var game = Minecraft.getInstance();
            if (!(game.gui.screen() instanceof GateScreen screen)) {
                return 0;
            }
            if (stage == Stage.LOADING && (viewer == null || viewer.count("assembly") > 0)) {
                catalog.verify(screen.getMenu());
                if (FabricLoader.getInstance().isModLoaded("jade")) {
                    JadeProbe.check(game, combined);
                }
                stage = Stage.MISSING;
            }
            return testTransfer(screen, tick, previous);
        } catch (RuntimeException | LinkageError error) {
            error.printStackTrace();
            failure = "客户端兼容检查失败 " + error;
            return 0;
        }
    }

    /** 缺料时只询问，材料齐全后分别测试预览和真正的加号请求 */
    private int testTransfer(GateScreen screen, int tick, int previous) {
        WorkbenchMenu menu = screen.getMenu();
        if (stage == Stage.MISSING) {
            require(!transfer(screen, false), "缺少触点时仍提示可以填入");
            stage = Stage.SUPPLY;
        } else if (stage == Stage.READY && menu.getSlot(7).hasItem()) {
            require(transfer(screen, false), "材料已够却无法预检");
            require(menu.fillRevision() == 0 && menu.selection() == 0, "预览误改了菜单");
            stage = Stage.SENT;
            require(transfer(screen, true), "实际填料失败");
        } else if (stage == Stage.ASSEMBLED && menu.getSlot(RESULT_SLOT).hasItem()) {
            if (filledAt == 0) {
                filledAt = tick;
            }
            if (tick >= filledAt + 10 && previous == 0) {
                return tick;
            }
            if (tick >= filledAt + 20) {
                require(!transfer(screen, false), "成品未取走时仍可填料");
                stage = Stage.COMPLETE;
            }
        }
        return 0;
    }

    /** 没有安装查看器时只测试公共的菜单请求 */
    private boolean transfer(GateScreen screen, boolean execute) {
        if (viewer != null) {
            return viewer.transfer(screen, CELL, execute);
        }
        for (ViewerRecipe page : ViewerBook.load(ViewerGroup.ASSEMBLY)) {
            if (page.name.equals(CELL)) {
                return ViewerTransfer.request(screen.getMenu(), page, execute) == null;
            }
        }
        throw new IllegalStateException("缺少存储单元配方");
    }

    /** 先留下一个触点的缺口，防止预检测试一开始就满足条件 */
    private void openBench() {
        var player = visit.player;
        var level = player.level();
        BlockPos pos = player.blockPosition().east(2);
        level.setBlockAndUpdate(player.blockPosition().below(), Blocks.STONE.defaultBlockState());
        var station = ViewerGroup.ASSEMBLY.workstation();
        BlockItem item = (BlockItem) station.getItem();
        level.setBlockAndUpdate(pos, item.getBlock().defaultBlockState());
        player.openMenu(level.getBlockState(pos).getMenuProvider(level, pos));
        WorkbenchMenu menu = menu();
        menu.getSlot(0).set(WorkbenchMenu.stack("sapphire_dust", 1));
        menu.getSlot(4).set(WorkbenchMenu.stack("sapphire_dust", 1));
        menu.getSlot(5).set(WorkbenchMenu.stack("copper_wire", 3));
        menu.getSlot(6).set(WorkbenchMenu.stack("sapphire_contact", 3));
        menu.broadcastChanges();
    }

    /** 服务器使用正式装配动作，检查实际成品 */
    private void assemble(WorkbenchMenu menu) {
        require(menu.plan().result.equals(CELL), "填入了其他配方");
        require(menu.canAssemble(), "服务端缺少装配材料");
        require(menu.clickMenuButton(visit.player, WorkbenchMenu.ASSEMBLE), "装配按钮失败");
        var item = WorkbenchMenu.stack(CELL, 1);
        require(menu.getSlot(RESULT_SLOT).getItem().is(item.getItem()), "装配成品不正确");
        menu.broadcastChanges();
    }

    /** 只在服务端确认玩家仍在操作同一个装配台 */
    private WorkbenchMenu menu() {
        if (visit.player.containerMenu instanceof WorkbenchMenu bench) {
            return bench;
        }
        throw new IllegalStateException("检查期间装配台被关闭 " + stage);
    }

    /** 提供明确的试验中断原因 */
    private void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalStateException(message);
        }
    }
}
