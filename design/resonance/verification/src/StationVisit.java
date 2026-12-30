package dev.sapphirelogic.resonance.check;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 不使用解谜函数，只拉动自然结构自带的四个拉杆检查断环和回信箱 */
final class StationVisit extends Expedition {
    // 中心晶体和五枚铜扣中的 18 盏灯常亮，其余 99 盏由机关切换
    private static final int DECORATION = 18;
    private static final int RIM = 99;
    private final boolean returning;

    /** 整套浮岛的最低晶尖低于地坪十八格 */
    StationVisit(FieldVisit visit, SiteSearch search, ChunkPos position, boolean returning) {
        super(visit, search, position, 18);
        this.returning = returning;
    }

    /** 先试错误输入 12，再接通 13。取走箱子后反复通断不应再发放 */
    @Override
    void inspect(int time) {
        if (time == 0) {
            view(0, 57, 10, 0, 4, 4);
        }
        if (time == 145) {
            view(0, 14, 33, 0, 6, -2);
        }
        if (time == 180) {
            visit.expect(origin.getY() == 268, "潮汐站没有落在独立天空层");
            bridges();
            visit.expect(visit.level.isEmptyBlock(at(3, 1, -4)), "已领过回信箱又出现");
            if (!returning) {
                lever(-9);
                lever(-3);
            }
        }
        if (time == 211 && !returning) {
            visit.expect(!lit() && visit.level.isEmptyBlock(at(3, 1, -4)), "输入 12 意外触发");
            lever(9);
        }
        if (time == 241) {
            visit.expect(lit(), "13 号输入没有点亮输出灯");
            int light = lights();
            System.out.println("WILD CIRCUIT " + turn + " lit=" + lit() + " rim=" + light + " revisit=" + returning);
            visit.expect(light == DECORATION + RIM, "断环未随输出灯亮起");
            if (!returning) {
                cache(3, 1, -4, "thirteenth");
                visit.level.removeBlock(at(3, 1, -4), false);
            }
            view(12, 8, 27, 0, 12, -4);
        }
        if (time == 287) {
            lever(9);
        }
        if (time == 318) {
            int resting = lights();
            System.out.println("WILD REST lit=" + lit() + " decoration=" + resting);
            visit.expect(!lit() && resting == DECORATION, "断环没有熄灭");
            lever(9);
        }
        if (time == 354) {
            visit.expect(lit() && visit.level.isEmptyBlock(at(3, 1, -4)), "断电重连重复发奖");
            view(10, 84, 57, 0, 5, 10);
        }
    }

    /** 四岛三桥全部连通，独立分馆仍使用各自的战利品表 */
    private void bridges() {
        for (int x = -44; x <= 44; x = x + 1) {
            visit.expect(!visit.level.isEmptyBlock(at(x, 0, 0)), "东西桥面断开 " + x);
        }
        for (int z = 0; z <= 44; z = z + 1) {
            visit.expect(!visit.level.isEmptyBlock(at(0, 0, z)), "南桥断开 " + z);
        }
        CacheCheck.station(visit, this);
        hatch(0, 25, "south_bridge");
        hatch(25, 0, "east_bridge");
        hatch(-25, 0, "west_bridge");
    }

    /** 检修口与桥面齐平，翻开后玩家可以直接访问下方的箱子 */
    private void hatch(int x, int z, String name) {
        var cover = at(x, 0, z);
        var door = visit.level.getBlockState(cover);
        if (!door.is(Blocks.DARK_OAK_TRAPDOOR)) {
            visit.expect(false, "缺少桥面检修口 " + name);
            return;
        }
        visit.expect(!door.getValue(BlockStateProperties.OPEN), "桥面检修口未合上 " + name);
        visit.level.setBlockAndUpdate(cover, door.setValue(BlockStateProperties.OPEN, true));
        CacheCheck.inspect(visit, cover.below(), name, Blocks.DARK_PRISMARINE);
        visit.level.setBlockAndUpdate(cover, door);
    }

    /** 按机器实际的输入位拉动现有拉杆 */
    private void lever(int x) {
        var pos = at(x, 1, 12);
        var state = visit.level.getBlockState(pos);
        var lever = (LeverBlock) state.getBlock();
        lever.pull(state, visit.level, pos, null);
    }

    /** 读取真正的蓝晶指示灯，排除只有装饰环亮的情况 */
    private boolean lit() {
        return visit.level.getBlockState(at(0, 1, -5)).getValue(BlockStateProperties.LIT);
    }

    /** 只数断环正面的海晶灯 */
    private int lights() {
        int total = 0;
        for (int x = -17; x <= 17; x = x + 1) {
            for (int y = 1; y <= 34; y = y + 1) {
                if (visit.level.getBlockState(at(x, y, -5)).is(Blocks.SEA_LANTERN)) {
                    total = total + 1;
                }
            }
        }
        return total;
    }
}
