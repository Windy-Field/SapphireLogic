package dev.sapphirelogic.resonance.check;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

/** 在隔离的测试世界显示挑战提示和两页原版进度，实际解锁条件由服务器试验检查 */
final class ProgressTrial implements TrialPlan {
    private static final int TOAST = 98;
    private static final int CIRCUITS = 180;
    private static final int RESONANCE = 240;
    private final FieldVisit visit;
    private final MemoryTrial register;
    private final boolean combined;
    private boolean firstPage;
    private boolean secondPage;

    /** 组合版才有第二个页签，基础版不加载谐振界 */
    ProgressTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        combined = visit.level != null;
        register = new MemoryTrial(server, false, visit);
    }

    /** 先单独展示一次挑战，再把整棵进度树发给客户端检查布局 */
    @Override
    public boolean advance(int tick) {
        register.demonstrate(tick);
        if (tick == 135) {
            revealPages();
        }
        if (tick == RESONANCE + 25) {
            visit.checkProgress("all_gates", true);
            if (combined) {
                visit.checkProgress("tide_court", true);
                visit.checkProgress("listener", true);
            }
            return visit.report();
        }
        return false;
    }

    /** 实际操作的提示已经拍完，再在这个独立世界展开剩余节点，检查图标和连线 */
    private void revealPages() {
        var manager = visit.player.level().getServer().getAdvancements();
        var tracker = visit.player.getAdvancements();
        for (var entry : manager.getAllAdvancements()) {
            if (!entry.id().getNamespace().equals("sapphirelogic") || entry.value().display().isEmpty()) {
                continue;
            }
            for (String criterion : entry.value().criteria().keySet()) {
                tracker.award(entry, criterion);
            }
        }
    }

    /** 客户端收到完整数据后再打开界面，让游戏先绘制几帧再截图 */
    @Override
    public int photo(int tick, int previous) {
        Minecraft game = Minecraft.getInstance();
        if (tick >= CIRCUITS - 24 && !firstPage) {
            game.gui.toastManager().clear();
            game.gui.hud.getChat().clearMessages(false);
            show(game, "circuits", "thirteen");
            firstPage = true;
        }
        if (combined && tick >= RESONANCE - 24 && !secondPage) {
            show(game, "resonance", "listener");
            secondPage = true;
        }
        if (previous < TOAST && tick >= TOAST) {
            return TOAST;
        }
        if (previous < CIRCUITS && tick >= CIRCUITS) {
            return CIRCUITS;
        }
        if (combined && previous < RESONANCE && tick >= RESONANCE) {
            return RESONANCE;
        }
        return 0;
    }

    /** 从客户端同步结果检查翻译和挑战标题，防止服务器完成了进度而界面缺少对应节点 */
    private void show(Minecraft game, String tab, String challenge) {
        var progress = game.getConnection().getAdvancements();
        var root = progress.get(Identifier.parse("sapphirelogic:" + tab));
        var entry = progress.get(Identifier.parse("sapphirelogic:" + challenge));
        if (root == null || entry == null) {
            throw new IllegalStateException("客户端没有收到进度 " + tab);
        }
        var display = entry.value().display().orElseThrow();
        String title = display.title().getString();
        if (title.startsWith("advancements.")) {
            throw new IllegalStateException("客户端没有加载译名 " + title);
        }
        System.out.println("PROGRESS SCREEN " + tab + " " + title + " " + display.type());
        game.gui.setScreen(new LiveScreen(progress));
        progress.setSelectedTab(root, true);
    }

    /** 保持原版进度页的渲染，在单人测试过程中允许服务器继续计时 */
    private static final class LiveScreen extends AdvancementsScreen {
        /** 直接读取游戏同步的进度 */
        private LiveScreen(ClientAdvancements progress) {
            super(progress);
        }

        /** 打开进度后自动测试仍要切换页签并退出 */
        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
