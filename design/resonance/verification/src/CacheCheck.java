package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 用同一套柜位检查固定村和旋转后的野外村庄 */
final class CacheCheck {
    /** 磨坊和桥下保留线索，另外六处没抽中时由木板补齐 */
    static void village(FieldVisit visit, SiteFrame frame) {
        inspect(visit, frame.at(18, 6, -18), "mill", null);
        inspect(visit, frame.at(-5, -3, 10), "bridge", null);
        inspect(visit, frame.at(-18, 1, -22), "lodge", Blocks.SPRUCE_PLANKS);
        inspect(visit, frame.at(18, 8, 16), "tower", Blocks.SPRUCE_PLANKS);
        inspect(visit, frame.at(23, 1, -18), "mill_annex", Blocks.SPRUCE_PLANKS);
        inspect(visit, frame.at(14, 1, 24), "net_house", Blocks.SPRUCE_PLANKS);
        inspect(visit, frame.at(30, 1, 24), "grain_house", Blocks.SPRUCE_PLANKS);
        inspect(visit, frame.at(46, 1, 24), "dye_house", Blocks.SPRUCE_PLANKS);
    }

    /** 主站保留修线材料和读窗手记，五座附岛和两个分馆单独抽取 */
    static void station(FieldVisit visit, SiteFrame frame) {
        inspect(visit, frame.at(-8, 1, 44), "relay", null);
        inspect(visit, frame.at(-55, 1, 0), "archive", null);
        inspect(visit, frame.at(0, 1, -9), "tide_gate", Blocks.POLISHED_BLACKSTONE);
        inspect(visit, frame.at(53, 1, -4), "observatory", Blocks.POLISHED_BLACKSTONE);
        inspect(visit, frame.at(-28, -6, 30), "willow", Blocks.DARK_PRISMARINE);
        inspect(visit, frame.at(28, 2, -23), "willow", Blocks.DARK_PRISMARINE);
        inspect(visit, frame.at(25, -4, 30), "needle", Blocks.DARK_PRISMARINE);
        inspect(visit, frame.at(-25, 5, -22), "needle", Blocks.DARK_PRISMARINE);
        inspect(visit, frame.at(4, -10, -31), "needle", Blocks.DARK_PRISMARINE);
    }

    /** 空位必须有指定的填充方块，必出箱子用空参数禁止替换 */
    static void inspect(FieldVisit visit, BlockPos pos, String name, Block filling) {
        var state = visit.level.getBlockState(pos);
        var content = visit.level.getBlockEntity(pos);
        if (filling != null && state.is(filling)) {
            visit.expect(content == null, "空位残留方块实体 " + name + " " + pos);
            System.out.println("CACHE filled " + name + " " + pos);
            return;
        }
        if (!(content instanceof RandomizableContainer container)) {
            visit.expect(false, "箱位放错方块 " + name + " " + pos + " " + state);
            return;
        }
        var table = container.getLootTable();
        if (table == null) {
            visit.expect(false, "缺少战利品表 " + name + " " + pos);
            return;
        }
        String expected = "sapphirelogic:chests/resonance/" + name;
        visit.expect(table.identifier().toString().equals(expected), "箱子与建筑不符 " + table + " " + pos);
        visit.expect(state.getMenuProvider(visit.level, pos) != null, "无法开箱 " + name + " " + pos);
        var lid = visit.level.getBlockState(pos.above());
        visit.expect(!lid.isRedstoneConductor(visit.level, pos.above()), "箱盖被挡 " + pos);
        System.out.println("CACHE present " + name + " " + pos);
    }
}
