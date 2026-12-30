package dev.sapphirelogic.tools.handbook;

import dev.sapphirelogic.content.item.HandbookItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import static dev.sapphirelogic.tools.handbook.BookStyle.*;

/** 手册的左右两页。目录和物品索引共用同一个演示进度 */
public final class HandbookScreen extends GuideScreenBase {
    private static final int PAGES = 1;
    private static final int ITEMS = 2;
    private static final int ROWS = 12;
    private static final int FOOTER = 289;
    private static final int ACTIONS = 216;
    private static int lastPage;

    private final GuideBook book = new GuideBook();
    private final ItemStack bookIcon = GuideBook.item(HandbookItems.ID);
    private final List<BookButton> buttons = new ArrayList<>();
    private final Map<Item, BookIcon> icons = new HashMap<>();
    private int selected;
    private int tab;
    private int itemOffset;
    private int focus = -1;
    private int left;
    private int top;
    private float scale = 1;
    private Playback animation;
    private Demo current;

    /** 书签只记录上次读到的页码，不在书上附加数据 */
    public HandbookScreen() {
        open(lastPage, 0);
    }

    /** 允许其他客户端界面跳转到指定页 */
    public void showPage(int index) {
        open(index, 0);
    }

    /** 当前版别实际装订的页数 */
    public int pageCount() {
        return book.pageCount();
    }

    /** 当前演示总步数，供键盘导航和界面测试使用 */
    public int stepCount() {
        return animation.lesson.steps;
    }

    /** 当前页面是否在自动推进，暂停和播放结束时都返回假 */
    public boolean isPlaying() {
        return animation.playing;
    }

    /** 查看指定步骤，保持书本和摄像机位置 */
    public void showStep(int step) {
        animation.inspect(step);
    }

    /** 只记录有效页码，换版别时也不会跳进不存在的章节 */
    private void open(int page, int step) {
        selected = Math.max(0, Math.min(book.pageCount() - 1, page));
        lastPage = selected;
        // 切换条目时只重置本页的进度，保留读者的暂停选择
        boolean play = animation == null || animation.playing || animation.ended;
        animation = new Playback(book.pages.get(selected).lesson(), step, play);
        buttons.clear();
        focus = -1;
    }

    /** 所有书页使用同一比例，缩小窗口时仍能看到完整的导航和演示 */
    @Override
    protected void init() {
        icons.clear();
        scale = Math.min(1.5F, Math.min((width - 6.0F) / WIDTH, (height - 6.0F) / HEIGHT));
        left = Math.round((width - WIDTH * scale) / 2);
        top = Math.round((height - HEIGHT * scale) / 2);
    }

    /** 由界面的游戏刻推进，来回翻页不消耗背包材料 */
    @Override
    public void tick() {
        animation.advance();
    }

    /** 目录、模型和解说从同一页的状态生成 */
    @Override
    void paint(BookCanvas canvas, int mouseX, int mouseY, float partial) {
        prepareControls(partial);
        canvas.begin(left, top, scale);
        binding(canvas);
        heading(canvas);
        drawPage(canvas, book.pages.get(selected));
        drawControls(canvas, mouseX, mouseY);
        canvas.end();
    }

    /** 切页和点击可能发生在两帧之间，按钮需要按当前页重新计算 */
    private void prepareControls(float partial) {
        var page = book.pages.get(selected);
        current = new Demo(book, page, animation, partial);
        buttons.clear();
        navigation();
        contents(page);
        actions();
        if (selected > 0) {
            button(PAGE, FOOTER, 58, 17, book.text("上一页", "Previous"), this::turnPage, -1);
        }
        if (selected + 1 < book.pageCount()) {
            button(PAGE + CONTENT - 58, FOOTER, 58, 17, book.text("下一页", "Next"), this::turnPage, 1);
        } else {
            button(PAGE + CONTENT - 58, FOOTER, 58, 17, book.text("回首页", "First"), this::showPage, 0);
        }
    }

    /** 书名和步数只负责显示 */
    private void heading(BookCanvas out) {
        out.icon(bookIcon, 13, 6);
        out.text(title.getString(), 34, 10, 116, PALE);
        String step = book.text("第 ", "Step ") + (animation.step + 1) + " / " + animation.lesson.steps;
        out.center(step, PAGE, 10, 61, AQUA);
    }

    /** 顶部铜扣旁的播放控件与下方翻页分开 */
    private void navigation() {
        var previous = button(229, 6, 49, 16, book.text("上一步", "Step back"), this::moveStep, -1);
        previous.enabled = animation.step > 0;
        String play = book.text("播放", "Play");
        if (animation.playing) {
            play = book.text("暂停", "Pause");
        } else if (animation.ended) {
            play = book.text("重播", "Replay");
        }
        button(281, 6, 50, 16, play, this::play, 0).selected = true;
        var next = button(334, 6, 49, 16, book.text("下一步", "Step next"), this::moveStep, 1);
        next.enabled = animation.step + 1 < animation.lesson.steps;
        button(386, 6, 48, 16, book.text("从头看", "Restart"), this::restart, 0);
        button(442, 6, 20, 16, "", this::closeBook, 0).mark = BookButton.Mark.CLOSE;
    }

    /** 左侧选项始终保留返回目录的入口 */
    private void contents(GuideBook.Page page) {
        String[] names = {book.text("章节", "Index"), book.text("本章", "Pages"), book.text("物品", "Items")};
        for (int index = 0; index < names.length; index = index + 1) {
            button(LEFT + 46 * index, 33, 44, 17, names[index], this::chooseTab, index).selected = tab == index;
        }
        if (tab == ITEMS) {
            showItems();
        } else if (tab == PAGES) {
            showLessons(page.chapter());
        } else {
            showChapters(page.chapter());
        }
    }

    /** 本版收录的章节直接按登记顺序排列 */
    private void showChapters(GuideBook.Chapter active) {
        for (int i = 0; i < book.chapters.size(); i = i + 1) {
            var chapter = book.chapters.get(i);
            BookButton link = bookmark(i, chapter.title(), this::chapter, chapter.start());
            link.icon = icon(chapter.icon());
            link.selected = active == chapter;
        }
    }

    /** 同一章中的每篇说明都使用对应的实物作为图标 */
    private void showLessons(GuideBook.Chapter chapter) {
        for (int i = 0; i < chapter.size(); i = i + 1) {
            int index = chapter.start() + i;
            var page = book.pages.get(index);
            BookButton link = bookmark(i, page.text().title, this::showPage, index);
            link.icon = icon(GuideBook.item(page.lesson().icon));
            link.selected = index == selected;
        }
    }

    /** 一次显示一页物品，名字跟随玩家的资源包 */
    private void showItems() {
        int end = Math.min(itemOffset + ROWS, book.items.size());
        for (int i = itemOffset; i < end; i = i + 1) {
            var item = book.items.get(i);
            BookButton link = bookmark(i - itemOffset, item.icon().getHoverName().getString(), this::item, i);
            link.icon = icon(item.icon());
            link.selected = item.page() == selected && item.step() == animation.step;
        }
        button(LEFT, FOOTER, 26, 17, "", this::shiftItems, -1).mark = BookButton.Mark.PREVIOUS;
        int right = LEFT + COLUMN - 26;
        button(right, FOOTER, 26, 17, "", this::shiftItems, 1).mark = BookButton.Mark.NEXT;
    }

    /** 图上方保留操作顺序，下方只显示当前操作对应的说明 */
    private void drawPage(BookCanvas out, GuideBook.Page page) {
        out.text(page.text().title, PAGE, 35, CONTENT - 87, BLUE);
        int number = selected - page.chapter().start() + 1;
        String pageNumber = number + " / " + page.chapter().size();
        out.center(pageNumber, PAGE + CONTENT - 60, 35, 60, COPPER);
        paragraph(out, current.lead, 49, 42);
        stage(out, current);
        out.text(current.subject, PAGE, 238, CONTENT, BLUE);
        paragraph(out, current.explanation, 250, 32);
        int total = animation.lesson.steps * animation.lesson.duration;
        int done = animation.step * animation.lesson.duration + animation.tick;
        out.rect(PAGE, 282, CONTENT * done / total, 2, HOVER);
        String footer = (selected + 1) + " / " + book.pageCount();
        if (tab == ITEMS) {
            int itemPages = (book.items.size() + ROWS - 1) / ROWS;
            footer = (itemOffset / ROWS + 1) + " / " + itemPages;
        }
        out.center(footer, LEFT + 26, FOOTER + 4, COLUMN - 52, COPPER);
    }

    /** 给每个开关分配相同的可点击宽度 */
    private void actions() {
        int count = current.choices.size();
        if (count == 0) {
            return;
        }
        int span = CONTENT + 2;
        for (int i = 0; i < count; i = i + 1) {
            var choice = current.choices.get(i);
            int start = i * span / count;
            int end = (i + 1) * span / count;
            BookButton control = button(PAGE + start, ACTIONS, end - start - 2, 17, choice.label(), this::choose, i);
            control.selected = choice.active();
        }
    }

    /** 用同一份按钮区域处理键盘高亮和鼠标悬停 */
    private void drawControls(BookCanvas out, int mouseX, int mouseY) {
        double x = (mouseX - left) / scale;
        double y = (mouseY - top) / scale;
        for (int i = 0; i < buttons.size(); i = i + 1) {
            BookButton control = buttons.get(i);
            BookStyle.button(out, control, i == focus || control.contains(x, y));
        }
    }

    /** 鼠标坐标先换回书页尺寸，再决定要执行哪个操作 */
    @Override
    boolean click(double x, double y, int button) {
        // 各版本的鼠标编号不同，左键按当前游戏提供的常量判断
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        focus = -1;
        prepareControls(0);
        double column = (x - left) / scale;
        double row = (y - top) / scale;
        for (BookButton target : buttons) {
            if (target.contains(column, row)) {
                target.press();
                return true;
            }
        }
        return inPicture(column, row);
    }

    /** 拖动只改变预览镜头，不会转动世界里的方块 */
    @Override
    boolean drag(double x, double y, int button, double dx, double dy) {
        double row = (y - top) / scale;
        double column = (x - left) / scale;
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !inPicture(column, row)) {
            return false;
        }
        animation.turn = animation.turn + (float) (dx / scale);
        animation.tilt = Math.min(54, Math.max(-65, animation.tilt + (float) (dy / scale)));
        return true;
    }

    /** 点击和拖动共用图框的内边界，留白处不接收操作 */
    private boolean inPicture(double column, double row) {
        boolean insideWidth = column >= PAGE && column < PAGE + CONTENT;
        boolean insideHeight = row >= PICTURE_TOP && row < PICTURE_TOP + PICTURE_HEIGHT;
        return insideWidth && insideHeight;
    }

    /** 目录区的滚轮只改变物品列表，正文区的滚轮翻动整页 */
    @Override
    boolean scroll(double x, double delta) {
        int direction = 1;
        if (delta > 0) {
            direction = -1;
        }
        if (tab == ITEMS && (x - left) / scale < PAGE) {
            shiftItems(direction);
        } else {
            turnPage(direction);
        }
        return true;
    }

    /** 方向键切换书页与步骤，空格暂停，Tab 和回车操作按钮 */
    @Override
    boolean key(int code) {
        if (code == InputConstants.KEY_TAB || code == InputConstants.KEY_RETURN) {
            prepareControls(0);
        }
        if (code == InputConstants.KEY_LEFT) {
            turnPage(-1);
        } else if (code == InputConstants.KEY_RIGHT) {
            turnPage(1);
        } else if (code == InputConstants.KEY_UP) {
            moveStep(-1);
        } else if (code == InputConstants.KEY_DOWN) {
            moveStep(1);
        } else if (code == InputConstants.KEY_SPACE) {
            animation.toggle();
        } else if (code == InputConstants.KEY_TAB && !buttons.isEmpty()) {
            do {
                focus = (focus + 1) % buttons.size();
            } while (!buttons.get(focus).enabled);
        } else if (code == InputConstants.KEY_RETURN && focus >= 0 && focus < buttons.size()) {
            buttons.get(focus).press();
        } else {
            return false;
        }
        return true;
    }

    /** 使用读屏时同时读出正在查看的条目和当前演示步骤 */
    @Override
    public Component getNarrationMessage() {
        if (current == null) {
            return title;
        }
        return Component.literal(book.pages.get(selected).text().title + " " + current.lead + " " + current.explanation);
    }

    /** 同一件物品只在首次出现在左页时测量，重载资源后重新计算 */
    private BookIcon icon(ItemStack stack) {
        Item item = stack.getItem();
        BookIcon icon = icons.get(item);
        if (icon == null) {
            icon = new BookIcon(stack);
            icons.put(item, icon);
        }
        return icon;
    }

    /** 在左页创建一个书签 */
    private BookButton bookmark(int row, String name, IntConsumer action, int value) {
        return button(LEFT, 54 + row * 19, COLUMN, 18, name, action, value);
    }

    /** 记录一个在本帧有效的操作位置 */
    private BookButton button(int x, int y, int width, int height, String name, IntConsumer action, int value) {
        var target = new BookButton(x, y, width, height, name, action, value);
        buttons.add(target);
        return target;
    }

    /** 切换左页时保持右页的演示 */
    private void chooseTab(int target) {
        tab = target;
        focus = -1;
    }

    /** 选中一章后显示这一章里的所有页面 */
    private void chapter(int first) {
        showPage(first);
        chooseTab(PAGES);
    }

    /** 直接跳到选定物品对应的场景 */
    private void item(int index) {
        var entry = book.items.get(index);
        open(entry.page(), entry.step());
    }

    /** 循环浏览物品列表，不改变演示 */
    private void shiftItems(int delta) {
        int count = (book.items.size() + ROWS - 1) / ROWS;
        int page = Math.floorMod(itemOffset / ROWS + delta, count);
        itemOffset = page * ROWS;
    }

    /** 翻页时按手册的阅读顺序进入相邻章节 */
    private void turnPage(int delta) {
        showPage(selected + delta);
    }

    /** 手动选择操作或步骤 */
    private void choose(int index) {
        var choice = current.choices.get(index);
        if (choice.jump()) {
            animation.inspect(choice.result());
        } else {
            animation.change(choice.result());
        }
    }

    /** 在当前页逐步观察 */
    private void moveStep(int delta) {
        int target = animation.step + delta;
        if (target >= 0 && target < animation.lesson.steps) {
            animation.inspect(target);
        }
    }

    /** 在当前位置停下或继续演示 */
    private void play(int unused) {
        animation.toggle();
    }

    /** 回到本页第一步，并保留玩家选择的视角 */
    private void restart(int unused) {
        animation.inspect(0);
        animation.elapsed = 0;
        animation.tick = 0;
        animation.playing = true;
    }

    /** 原版关闭界面时自动还原鼠标状态 */
    private void closeBook(int unused) {
        onClose();
    }
}
