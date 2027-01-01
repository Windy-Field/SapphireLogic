package dev.sapphirelogic.resonance.content.handbook;

import dev.sapphirelogic.tools.handbook.GuideBook;
import dev.sapphirelogic.tools.handbook.GuideModule;
import dev.sapphirelogic.tools.handbook.Lesson;

import java.util.List;

/** 组合版的六章随谐振界加载，基础电路不直接访问这里的模型或类 */
public final class ResonanceGuide implements GuideModule {
    static final String MOD = "sapphirelogic_resonance";
    static final String ID = MOD + ":";

    /** 先装订各章，再把材料、机器和创造专用的刷怪蛋交给索引 */
    @Override
    public void addChapters(GuideBook book) {
        int first = book.pageCount();
        var volume = book.read(MOD);
        book.chapter(volume, 0, List.of(
                new Lesson(ID + "resonance_core", 4, Travel::repair),
                new Lesson(ID + "core_fragment", 3, Travel::home),
                new Lesson("minecraft:compass", 4, Travel::village),
                new Lesson("sapphire", 6, Travel::market)));
        book.chapter(volume, 1, List.of(
                new Lesson(ID + "dusk_bell", 13, Wildlife::biomes),
                new Lesson(ID + "amber_reed", 3, Wildlife::garden),
                new Lesson(ID + "glimmer_hart_spawn_egg", 7, Wildlife::animals),
                new Lesson(ID + "rust_warden_spawn_egg", Wildlife.ENEMIES.size(), Wildlife::enemies)));
        book.chapter(volume, 2, List.of(
                new Lesson(ID + "water_wheel", 3, 90, Waterworks::drive),
                new Lesson(ID + "stone_mill", 5, 136, Waterworks::grind),
                new Lesson(ID + "sluice_gate", 4, Waterworks::sluice)));
        book.chapter(volume, 3, List.of(
                new Lesson(ID + "sapphire_dynamo", 4, Power::electricity),
                new Lesson(ID + "sapphire_cell", 3, Power::network),
                new Lesson(ID + "resonance_lift", 4, Power::lift)));
        book.chapter(volume, 4, List.of(
                new Lesson(ID + "resonance_kiln", 3, 86, Crystals::pulse),
                new Lesson(ID + "resonant_lens", 4, 182, Crystals::lens),
                new Lesson(ID + "resonant_sapphire", 2, Crystals::products)));
        book.chapter(volume, 5, List.of(
                new Lesson("minecraft:bell", 3, TideStation::clues),
                new Lesson("and_gate", 3, TideStation::relay),
                new Lesson("sapphire_lamp", 6, TideStation::archive),
                new Lesson("sapphire_lever", 4, TideStation::ring),
                new Lesson("sapphire_button", 7, 108, CalculatorLesson::show),
                new Lesson("memory_cell", 5, TideStation::program),
                new Lesson(ID + "beacon_ray_spawn_egg", 4, 72, ClockGuide::dock),
                new Lesson(ID + "pendulum_colossus_spawn_egg", ClockGuide.STEPS, ClockGuide.DURATION, ClockGuide::court),
                new Lesson(ID + "copper_knight_spawn_egg", ForgeGuide.STEPS, ForgeGuide.DURATION, ForgeGuide::show),
                new Lesson("minecraft:name_tag", ListenerGuide.STEPS, ListenerGuide.DURATION, ListenerGuide::show)));
        materials(book, first);
        eggs(book, first + 3, Travel.MERCHANTS);
        eggs(book, first + 6, Wildlife.ANIMALS);
        eggs(book, first + 7, Wildlife.ENEMIES);
        book.index(ID + "beacon_ray_spawn_egg", book.pageCount() - 4, 0);
        book.index(ID + "pendulum_colossus_spawn_egg", book.pageCount() - 3, 0);
        book.index(ID + "copper_knight_spawn_egg", book.pageCount() - 2, 0);
        book.index("minecraft:name_tag", book.pageCount() - 1, 0);
    }

    /** 每种材料指向第一次需要它的场景或对应产物 */
    private void materials(GuideBook book, int first) {
        book.index(ID + "core_fragment", first, 0);
        book.index(ID + "resonance_core", first, 1);
        book.index(ID + "dusk_bell", first + 5, 0);
        book.index(ID + "amber_reed", first + 5, 1);
        book.index(ID + "windplume", first + 5, 2);
        book.index(ID + "drive_shaft", first + 8, 0);
        book.index(ID + "water_wheel", first + 8, 0);
        book.index(ID + "mill_wheel", first + 8, 1);
        book.index(ID + "stone_mill", first + 9, 0);
        book.index(ID + "flour", first + 9, 0);
        book.index(ID + "sluice_gate", first + 10, 0);
        book.index(ID + "sapphire_dynamo", first + 11, 0);
        book.index(ID + "sapphire_cell", first + 11, 1);
        book.index(ID + "sapphire_motor", first + 11, 2);
        book.index(ID + "resonance_lift", first + 13, 0);
        book.index(ID + "resonance_kiln", first + 14, 0);
        book.index(ID + "amethyst_grit", first + 16, 0);
        book.index(ID + "resonant_sapphire", first + 14, 1);
        book.index(ID + "resonant_lens", first + 15, 2);
    }

    /** 顺序与生物的演示步骤一致，查看时不会消耗刷怪蛋 */
    private void eggs(GuideBook book, int page, List<String> species) {
        for (int i = 0; i < species.size(); i = i + 1) {
            book.index(ID + species.get(i) + "_spawn_egg", page, i);
        }
    }
}
