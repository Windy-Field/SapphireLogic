package dev.sapphirelogic.tools.handbook;

import com.google.gson.Gson;
import dev.sapphirelogic.content.handbook.CircuitGuide;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 按实际加载的内容装订手册，物品索引和页码都指向同一份页面 */
public final class GuideBook {
    private static final Logger LOG = LoggerFactory.getLogger("sapphirelogic/handbook");
    private static final String ENTRY = "sapphirelogic:handbook";
    private static final Gson JSON = new Gson();
    final List<Chapter> chapters = new ArrayList<>();
    final List<Page> pages = new ArrayList<>();
    final List<Bookmark> items = new ArrayList<>();
    private final boolean english;
    private final boolean combined;

    /** 按客户端当前语言载入两版共用的内容，再交给已安装的扩展补充 */
    GuideBook() {
        String language = Component.translatable("sapphirelogic.handbook.language").getString();
        english = !language.equals("zh_cn");
        FabricLoader loader = FabricLoader.getInstance();
        combined = loader.isModLoaded("sapphirelogic_resonance");
        new CircuitGuide().addChapters(this);
        for (var entry : loader.getEntrypointContainers(ENTRY, GuideModule.class)) {
            int chapterCount = chapters.size();
            int pageCount = pages.size();
            int itemCount = items.size();
            try {
                entry.getEntrypoint().addChapters(this);
            } catch (RuntimeException | LinkageError problem) {
                // 整册扩展要么完整加入，要么退回原来的目录，不能留下指向空页的书签
                chapters.subList(chapterCount, chapters.size()).clear();
                pages.subList(pageCount, pages.size()).clear();
                items.subList(itemCount, items.size()).clear();
                String mod = entry.getProvider().getMetadata().getId();
                LOG.error("无法加载 {} 的手册章节，保留其余章节", mod, problem);
            }
        }
    }

    /** 从当前模组的文稿中选一章，顺序与手册的目录一致 */
    public void chapter(Volume volume, int index, List<Lesson> lessons) {
        ChapterText text = volume.chapters[index];
        if (text.pages.length != lessons.size()) {
            throw new IllegalStateException("手册图文页数不一致 " + text.title);
        }
        int first = pages.size();
        Chapter chapter = new Chapter(text.title, first, lessons.size(), item(lessons.get(0).icon));
        chapters.add(chapter);
        for (int i = 0; i < lessons.size(); i = i + 1) {
            pages.add(new Page(chapter, text.pages[i], lessons.get(i)));
        }
    }

    /** 物品可以直接指向某页里的特定例子 */
    public void index(String item, int page, int step) {
        if (step < 0 || step >= pages.get(page).lesson.steps) {
            throw new IllegalArgumentException("手册物品指向不存在的演示 " + item);
        }
        items.add(new Bookmark(item(item), page, step));
    }

    /** 附加册的页码从本体最后一页接着排 */
    public int pageCount() {
        return pages.size();
    }

    /** 正文独立于按钮翻译，保留作者的段落和换行 */
    public Volume read(String namespace) {
        String language = text("zh_cn", "en_us");
        String path = "/assets/" + namespace + "/handbook/" + language + ".json";
        try (InputStream stream = GuideBook.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("没有找到手册资源 " + path);
            }
            InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return new Volume(JSON.fromJson(reader, ChapterText[].class));
        } catch (IOException problem) {
            throw new IllegalStateException("无法读取手册 " + path, problem);
        }
    }

    /** 只有组合版才给出附加内容的操作提示 */
    public boolean combined() {
        return combined;
    }

    /** 每次打开手册时按当前语言选择按钮和图注 */
    public String text(String chinese, String translation) {
        if (english) {
            return translation;
        }
        return chinese;
    }

    /** 使用游戏已注册的物品制作书签，不生成可领取的道具 */
    static ItemStack item(String name) {
        return WorkbenchMenu.stack(name, 1);
    }

    /** 一册可由多个内容模块共同添加章节 */
    public static final class Volume {
        private final ChapterText[] chapters;

        /** 只在读取过程中保存原始章节，调用方按序选用 */
        private Volume(ChapterText[] chapters) {
            this.chapters = chapters;
        }
    }

    /** 一章对应文稿中的二级标题 */
    private static final class ChapterText {
        String title;
        PageText[] pages;
    }

    /** 一页中的各个状态对应不同的说明 */
    static final class PageText {
        String title;
        Part[] parts;
    }

    /** 第一段通常是全页简介，其他段落在操作后出现 */
    static final class Part {
        String title;
        String body;
    }

    /** 目录保留首尾范围，翻页时无需再次遍历整本书 */
    static final class Chapter {
        final String title;
        final int start;
        final int size;
        final ItemStack icon;

        /** 记下章节的首个页码和页数，目录只需读取这一段 */
        Chapter(String title, int start, int size, ItemStack icon) {
            this.title = title;
            this.start = start;
            this.size = size;
            this.icon = icon;
        }
    }

    /** 页面连接文稿和操作，不包含玩家本次阅读的临时状态 */
    static final class Page {
        final Chapter chapter;
        final PageText text;
        final Lesson lesson;

        /** 让对应章节的文稿和演示始终成对出现 */
        Page(Chapter chapter, PageText text, Lesson lesson) {
            this.chapter = chapter;
            this.text = text;
            this.lesson = lesson;
        }
    }

    /** 物品索引中的一个例子 */
    static final class Bookmark {
        final ItemStack icon;
        final int page;
        final int step;

        /** 在物品目录中点选图标时，直接跳到目标页的指定步骤 */
        Bookmark(ItemStack icon, int page, int step) {
            this.icon = icon;
            this.page = page;
            this.step = step;
        }
    }
}
