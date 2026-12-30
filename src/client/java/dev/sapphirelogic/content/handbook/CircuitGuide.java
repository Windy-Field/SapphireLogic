package dev.sapphirelogic.content.handbook;

import dev.sapphirelogic.content.item.HandbookItems;
import dev.sapphirelogic.tools.handbook.GuideBook;
import dev.sapphirelogic.tools.handbook.GuideModule;
import dev.sapphirelogic.tools.handbook.Lesson;

import java.util.List;

/** 两个版别共用的六章，方法顺序和中文、英文文稿的顺序一致 */
public final class CircuitGuide implements GuideModule {
    static final String READER = "sapphirelogic_resonance:tape_reader";
    static final String TAPE = "sapphirelogic_resonance:punched_tape";

    /** 每页指定代表物品、步骤数和真实模型的搭建方法 */
    @Override
    public void addChapters(GuideBook book) {
        var volume = book.read("sapphirelogic");
        book.chapter(volume, 0, List.of(
                new Lesson("sapphire_lamp", 4, Basics::line),
                new Lesson("sapphire_ore", 3, Basics::ore),
                new Lesson("sapphire_contact", 3, Basics::parts),
                new Lesson("sapphire_lever", 3, Basics::sources),
                new Lesson("sapphire_torch", 2, Basics::torch)));
        book.chapter(volume, 1, List.of(
                new Lesson("signal_post", 4, PostGuide::line),
                new Lesson("sapphire_dust", 4, Wiring::neighbors),
                new Lesson("signal_post", 4, PostGuide::turn),
                new Lesson("signal_bridge", 3, Wiring::bridges)));
        book.chapter(volume, 2, List.of(
                new Lesson("assembly_bench", 4, Logic::bench),
                new Lesson("and_gate", 7, Logic::gates),
                new Lesson("xor_gate", 3, Logic::crossed)));
        book.chapter(volume, 3, List.of(
                new Lesson("amethyst_oscillator", 8, Timing::clock),
                new Lesson(READER, 3, 80, Timing::tape),
                new Lesson("sapphire_delay", 3, 64, DelayGuide::show)));
        book.chapter(volume, 4, List.of(
                new Lesson("memory_cell", 6, Storage::cell),
                new Lesson("memory_cell", 6, Storage::row),
                new Lesson("sapphire_codec", 4, Storage::codec)));
        book.chapter(volume, 5, List.of(
                new Lesson("minecraft:crafting_table", 4, Reference::materials),
                new Lesson("assembly_bench", 4, Reference::transfer),
                new Lesson(HandbookItems.ID, 3, Reference::reading),
                new Lesson("insulating_cover", 5, 88, WireSafety::show),
                new Lesson("insulating_cover", 5, 94, WireCrossing::show)));
        items(book);
    }

    /** 每个可取得的物品只出现一次，逻辑门直接跳到对应真值 */
    private void items(GuideBook book) {
        book.index(HandbookItems.ID, 0, 0);
        book.index("sapphire", 1, 0);
        book.index("sapphire_ore", 1, 0);
        book.index("deepslate_sapphire_ore", 1, 1);
        book.index("sapphire_dust", 0, 0);
        book.index("copper_wire", 2, 0);
        book.index("sapphire_contact", 2, 1);
        book.index("sapphire_lever", 3, 0);
        book.index("sapphire_button", 3, 1);
        book.index("sapphire_block", 3, 2);
        book.index("sapphire_torch", 4, 0);
        book.index("sapphire_lamp", 0, 1);
        book.index("signal_post", 5, 0);
        book.index("signal_bridge", 8, 0);
        book.index("assembly_bench", 9, 0);
        for (int i = 0; i < Logic.names.size(); i = i + 1) {
            book.index(Logic.names.get(i), 10, i);
        }
        book.index("amethyst_oscillator", 12, 0);
        book.index(READER, 13, 0);
        book.index(TAPE, 13, 1);
        book.index("sapphire_delay", 14, 0);
        book.index("memory_cell", 15, 0);
        book.index("sapphire_codec", 17, 0);
        book.index("insulating_cover", 21, 3);
    }
}
