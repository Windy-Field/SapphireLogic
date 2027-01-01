package dev.sapphirelogic.resonance.check;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

import java.io.IOException;

/** 在新世界放置正式的水工坊，并用遗迹战利品表生成一本原版手记 */
final class WorldTextTrial implements TrialPlan {
    private static final BlockPos OLD_GUIDE = new BlockPos(52, 182, 34);
    private static final BlockPos CONTROL_SIGN = new BlockPos(26, 210, 39);
    private static final String SIGN_TITLE = "sign.sapphirelogic.steps.1";
    private static final String BOOK_NAME = "story.sapphirelogic.sanctum.title";
    private static final String FIRST_PAGE = "story.sapphirelogic.sanctum.page.1";
    private static final int SIGN_PHOTO = 125;
    private static final int BOOK_PHOTO = 175;
    private final FieldVisit visit;
    private volatile boolean checked;
    private volatile boolean opened;
    private volatile String error;

    /** 服务端仅负责创建场景和确认客户端的检查结果 */
    WorldTextTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
    }

    /** 只使用实际模板和战利品，缺少文本时用例失败 */
    @Override
    public boolean advance(int tick) {
        if (error != null) {
            throw new IllegalStateException(error);
        }
        if (tick == 24) {
            visit.command("gamemode spectator");
            visit.command("time set 3000");
            visit.command("weather clear");
            visit.command("tp @s 52.5 181.3 36.3 180 15");
        }
        if (tick == 62) {
            visit.command("place template sapphirelogic:waterworks 37 172 23");
            visit.command("place template sapphirelogic:computer/part_7 0 180 32 none none 1 0 strict");
            visit.expect(visit.player.level().isEmptyBlock(OLD_GUIDE), "水工坊残留教学牌");
            visit.command("loot give @s loot sapphirelogic:chests/resonance/resonance_sanctum");
            visit.command("tp @s 52.5 181.3 36.3 180 15");
        }
        if (tick == 107) {
            visit.command("tp @s 26.5 210 41.7 180 21");
        }
        if (tick == 200) {
            visit.expect(checked && opened, "客户端未能读到计算机控制标签和手记");
            return visit.report();
        }
        return false;
    }

    /** 客户端加载好区块后读回方块实体，再打开背包里的成书 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < 90 || error != null) {
            return 0;
        }
        Minecraft game = Minecraft.getInstance();
        try {
            if (!checked && game.level.getBlockEntity(CONTROL_SIGN) instanceof SignBlockEntity sign) {
                checkSign(sign);
                WorldTextLayout.check(game, sign.getMaxTextLineWidth());
                checked = true;
            }
            if (tick >= 140 && !opened && checked) {
                openBook(game);
                opened = true;
            }
        } catch (IOException | RuntimeException problem) {
            error = "语言检查失败 " + problem;
            return 0;
        }
        if (tick >= SIGN_PHOTO && previous < SIGN_PHOTO && checked) {
            return SIGN_PHOTO;
        }
        if (tick >= BOOK_PHOTO && previous < BOOK_PHOTO && opened) {
            return BOOK_PHOTO;
        }
        return 0;
    }

    /** 如果原版读取结构失败，标牌通常会变成四个空行 */
    private void checkSign(SignBlockEntity sign) {
        var lines = sign.getText(SignTextSlot.FRONT).getMessages(false);
        checkText(lines.getFirst(), SIGN_TITLE);
        for (Component line : lines) {
            System.out.println("COMPAT SIGN " + line.getString());
        }
    }

    /** 用原版书本窗口确认书名和页面仍是翻译组件 */
    private void openBook(Minecraft game) {
        var inventory = game.player.getInventory();
        for (int index = 0; index < inventory.getContainerSize(); index = index + 1) {
            var stack = inventory.getItem(index);
            if (!stack.is(Items.WRITTEN_BOOK)) {
                continue;
            }
            checkText(stack.getHoverName(), BOOK_NAME);
            var book = BookViewScreen.BookAccess.fromItem(stack);
            checkText(book.getPage(0), FIRST_PAGE);
            System.out.println("COMPAT BOOK " + stack.getHoverName().getString() + " pages=" + book.getPageCount());
            game.gui.setScreen(new PreviewBook(book));
            return;
        }
        throw new IllegalStateException("遗迹战利品中缺少手记");
    }

    /** 阅读时让本地服务器继续计时，确保截图后能自动退出测试世界 */
    private static final class PreviewBook extends BookViewScreen {
        /** 书页来自刚领到的手记，绘制沿用游戏原来的界面 */
        private PreviewBook(BookAccess book) {
            super(book);
        }

        /** 只有隔离测试客户端里的这本书会保持游戏运行 */
        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    /** 禁止测试用例用原始语言键替代真实的翻译 */
    private void checkText(Component actual, String key) {
        String expected = Component.translatable(key).getString();
        if (expected.equals(key) || !actual.getString().equals(expected)) {
            throw new IllegalStateException(key + " 显示错误 " + actual.getString());
        }
    }
}
