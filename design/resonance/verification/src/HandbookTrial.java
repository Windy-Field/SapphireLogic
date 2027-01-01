package dev.sapphirelogic.resonance.check;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sapphirelogic.tools.handbook.HandbookScreen;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

/** 在新世界从真实配方取得书，用客户端的右键打开并逐页检查 */
final class HandbookTrial implements TrialPlan {
    private static final int START = 50;
    private static final int WAIT = 5;
    private static final int[] LIGHT_PAGES = {2, 15, 17, 22, 23, 26, 32, 33, 34, 35, 38, 46, 47, 48, 49, 50};
    private static final int ANGLES = 7;
    private final FieldVisit visit;
    private final boolean everyStep;
    private final boolean motion;
    private final boolean lighting;
    private final HandbookClicks clicks;
    private HandbookPause pause;
    private final ItemStack expected = WorkbenchMenu.stack("handbook", 1);
    private volatile boolean finished;
    private volatile String error;
    private int elapsed;
    private int page;
    private int step;
    private int shown;
    private int delay;
    private boolean opened;
    private int reopen;
    private int recorded;
    private int cover;
    private String lastTitle;

    /** 默认每页检查一个画面，完整模式依次查看每一步 */
    HandbookTrial(MinecraftServer server, String name) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        everyStep = name.contains("Full");
        motion = name.contains("Motion");
        lighting = name.contains("Light");
        if (name.contains("Pause")) {
            pause = new HandbookPause(this);
        }
        if (name.contains("Clicks")) {
            clicks = new HandbookClicks(this, visit.level != null);
        } else {
            clicks = null;
        }
    }

    /** 服务器只合成一次书。阅读结束后，确认玩家手中的物品没有减少 */
    @Override
    public boolean advance(int tick) {
        if (tick == START) {
            recipe();
        }
        if (error != null) {
            throw new IllegalStateException(error);
        }
        if (finished) {
            var stack = visit.player.getMainHandItem();
            visit.expect(stack.is(expected.getItem()) && stack.getCount() == 1, "翻书改变了物品");
            var other = visit.player.getOffhandItem();
            visit.expect(other.is(expected.getItem()) && other.getCount() == 1, "副手翻阅改变了物品");
            return visit.report();
        }
        return false;
    }

    /** 在背包格和工作台的不同位置各摆一次，排除误用粉末的情况 */
    private void recipe() {
        var gem = WorkbenchMenu.stack("sapphire", 1);
        var book = new ItemStack(Items.BOOK);
        var empty = ItemStack.EMPTY;
        var pocket = CraftingInput.of(2, 2, List.of(book, empty, empty, gem));
        var table = CraftingInput.of(3, 3, List.of(gem, empty, empty, empty, book, empty, empty, empty, empty));
        var wrong = CraftingInput.of(2, 1, List.of(book, WorkbenchMenu.stack("sapphire_dust", 1)));
        var manager = visit.player.level().getServer().getRecipeManager();
        for (var input : List.of(pocket, table)) {
            var match = manager.getRecipeFor(RecipeType.CRAFTING, input, visit.player.level()).orElseThrow();
            var result = match.value().assemble(input);
            visit.expect(result.is(expected.getItem()) && result.getCount() == 1, "手册配方产物不符");
            visit.expect(result.getMaxStackSize() == 1, "手册堆叠上限错误");
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, result);
        }
        var invalid = manager.getRecipeFor(RecipeType.CRAFTING, wrong, visit.player.level());
        visit.expect(invalid.isEmpty(), "蓝晶粉代替了蓝宝石");
        visit.player.setItemInHand(InteractionHand.OFF_HAND, expected.copy());
        visit.player.inventoryMenu.broadcastChanges();
        System.out.println("HANDBOOK RECIPE pocket table reject_dust");
    }

    /** 读书可能暂停本地服务器，因此翻页按客户端的游戏刻计时 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < START || finished || error != null) {
            return 0;
        }
        Minecraft game = Minecraft.getInstance();
        elapsed = elapsed + 1;
        if (reopen > 0) {
            return reopen(game);
        }
        if (!opened) {
            if (game.player.getMainHandItem().is(expected.getItem())) {
                if (motion && cover < 110) {
                    cover = cover + 1;
                    if (cover % 2 == 0) {
                        return 5000 + cover / 2;
                    }
                    return 0;
                }
                game.gameMode.useItem(game.player, InteractionHand.MAIN_HAND);
                opened = true;
            } else if (elapsed > 160) {
                error = "没有收到合成的手册";
            }
            return 0;
        }
        if (!(game.gui.screen() instanceof HandbookScreen screen)) {
            error = "右键没有打开手册";
            return 0;
        }
        if (clicks != null || pause != null) {
            return clickFrame(screen);
        }
        if (motion) {
            return motionFrame(screen);
        }
        if (lighting) {
            return lightFrame(screen);
        }
        delay = delay + 1;
        if (delay < WAIT) {
            return 0;
        }
        if (delay == WAIT) {
            int frame = (page + 1) * 100 + step;
            shown = shown + 1;
            if (step == 0) {
                System.out.println("HANDBOOK PAGE " + (page + 1) + " steps=" + screen.stepCount());
            }
            return frame;
        }
        delay = 0;
        if (everyStep && step + 1 < screen.stepCount()) {
            step = step + 1;
            screen.showStep(step);
        } else {
            page = page + 1;
            step = 0;
            if (page < screen.pageCount()) {
                screen.showPage(page);
            } else {
                startReopen(screen);
                int expectedPages = 23;
                if (visit.level != null) {
                    expectedPages = 50;
                }
                if (page != expectedPages) {
                    error = "书页数量不符合版别";
                }
                System.out.println("HANDBOOK CHECK pages=" + page + " frames=" + shown);
            }
        }
        return 0;
    }

    /** 右键不应触发关闭，左键操作则用画面和读屏信息逐一核实 */
    private int clickFrame(HandbookScreen screen) {
        recorded = recorded + 1;
        if (recorded == 2) {
            var close = pointer(screen, 452, 14);
            var right = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT, 0);
            screen.mouseClicked(new MouseButtonEvent(close.x(), close.y(), right), false);
        }
        if (pause == null && recorded % WAIT != 0) {
            return 0;
        }
        try {
            int screenshot;
            if (pause != null) {
                screenshot = pause.next(screen);
            } else {
                screenshot = clicks.next(screen);
            }
            if (screenshot == 0) {
                startReopen(screen);
            }
            return screenshot;
        } catch (IllegalStateException failure) {
            error = failure.getMessage();
            screen.onClose();
            return 0;
        }
    }

    /** 让相机转满一圈，逐面核对机壳、活动件和电路，起点和终点应当一致 */
    private int lightFrame(HandbookScreen screen) {
        int interval = recorded / WAIT;
        int index = interval / ANGLES;
        int angle = interval % ANGLES;
        if (index == LIGHT_PAGES.length || LIGHT_PAGES[index] > screen.pageCount()) {
            startReopen(screen);
            return 0;
        }
        int number = LIGHT_PAGES[index];
        if (recorded % WAIT == 0) {
            if (angle == 0) {
                screen.showPage(number - 1);
                screen.showStep(0);
            } else {
                double turn = scale(screen) * 360 / (ANGLES - 1);
                var handle = pointer(screen, 310, 155);
                screen.mouseDragged(handle, turn, 0);
            }
        }
        recorded = recorded + 1;
        if (recorded % WAIT == 0) {
            return number * 100 + angle;
        }
        return 0;
    }

    /** 先拍快捷栏和手里的书，再连续记录游戏里绘制的纸带或水轮 */
    private int motionFrame(HandbookScreen screen) {
        recorded = recorded + 1;
        if (recorded == 1) {
            int target = 13;
            if (screen.pageCount() > 23) {
                target = 31;
            }
            screen.showPage(target);
        }
        if (recorded > 108) {
            startReopen(screen);
        } else if (recorded % 2 == 0) {
            return 6000 + recorded / 2;
        }
        return 0;
    }

    /** 先记住最后一页的名称，之后分两次用不同的手右键 */
    private void startReopen(HandbookScreen screen) {
        lastTitle = screen.getNarrationMessage().getString().split(" ", 2)[0];
        boolean handled = screen.mouseClicked(pointer(screen, 452, 14), false);
        if (!handled || Minecraft.getInstance().gui.screen() == screen) {
            error = "手册右上角的关闭按钮没有生效";
            screen.onClose();
            return;
        }
        reopen = 1;
    }

    /** 检查关闭后恢复上次阅读位置，以及键盘、拖动、物品索引和滚轮操作 */
    private int reopen(Minecraft game) {
        int action = reopen;
        reopen = reopen + 1;
        if (action == 3 || action == 28) {
            if (game.gui.screen() != null) {
                error = "关闭手册后没有回到游戏";
                return 0;
            }
            InteractionHand hand = InteractionHand.MAIN_HAND;
            if (action == 28) {
                hand = InteractionHand.OFF_HAND;
            }
            game.gameMode.useItem(game.player, hand);
            return 0;
        }
        if (action < 6 || (action > 24 && action < 32)) {
            return 0;
        }
        if (!(game.gui.screen() instanceof HandbookScreen screen)) {
            error = "再次右键没有打开手册";
            return 0;
        }
        if (action == 6) {
            if (!screen.getNarrationMessage().getString().startsWith(lastTitle)) {
                error = "重新翻开后没有保留页码";
            }
            screen.keyPressed(new KeyEvent(InputConstants.KEY_SPACE, 0, 0, false));
        } else if (action == 9) {
            screen.keyPressed(new KeyEvent(InputConstants.KEY_DOWN, 0, 0, false));
        } else if (action == 12) {
            var pointer = pointer(screen, 320, 140);
            if (!screen.mouseDragged(pointer, 26, 6)) {
                error = "不能转动手册内的展示台";
            }
        } else if (action == 15) {
            screen.mouseClicked(pointer(screen, 123, 42), false);
        } else if (action == 18) {
            screen.mouseScrolled(20, 68, 0, -1);
        } else if (action == 21) {
            return 7001;
        } else if (action == 22) {
            screen.mouseClicked(pointer(screen, 76, 62), false);
        } else if (action == 24) {
            screen.onClose();
        } else if (action == 32) {
            return 7002;
        } else if (action == 34) {
            screen.onClose();
            finished = true;
            System.out.println("HANDBOOK REOPEN main_hand off_hand keyboard rotate index");
        }
        return 0;
    }

    /** 按书页上的位置定位，独立验证界面缩放后的命中范围 */
    MouseButtonEvent pointer(HandbookScreen screen, int x, int y) {
        double scale = scale(screen);
        double mouseX = screen.width / 2.0 + (x - 238) * scale;
        double mouseY = screen.height / 2.0 + (y - 160) * scale;
        var left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
        if (!left.isLeftMouse()) {
            throw new IllegalStateException("手册测试没有使用游戏认可的左键");
        }
        return new MouseButtonEvent(mouseX, mouseY, left);
    }

    /** 将书页上的距离换成实际拖动的像素数 */
    private double scale(HandbookScreen screen) {
        return Math.min(1.5, Math.min((screen.width - 6.0) / 476, (screen.height - 6.0) / 320));
    }
}
