package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.BeaconRay;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** 验证栈台上的逐光鳐会寻找实际亮起的指示灯，熄灯后能回到原来的泊位 */
final class RayTrial implements TrialPlan {
    private static final int[] SHOTS = {100, 132, 205, 230, 312, 339, 396, 476};
    private final FieldVisit visit;
    private Pier pier;

    /** 从没有预置建筑的世界开始 */
    RayTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 从两个方向拍摄亮灯和滑翔时的鳍纹 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 8 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 通过自然结构记录找到甲板，后续只操作栈台自带的两只拉杆 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("time of sapphirelogic:resonance set 2700");
            SiteSearch search = new SiteSearch(visit.level, "sky_dock");
            pier = new Pier(visit, search, search.find(0, 0));
        }
        if (pier != null) {
            pier.inspect(tick);
        }
        if (tick > 495) {
            return visit.report();
        }
        return false;
    }

    /** 以甲板正中的岩层为基准，适配旋转后不同的栈台 */
    private static final class Pier extends Expedition {
        private BeaconRay ray;

        /** 岛基的底部比地坪低十二格 */
        Pier(FieldVisit visit, SiteSearch search, ChunkPos position) {
            super(visit, search, position, 12);
            view(16, 14, 30, 0, 9, 0);
        }

        /** 左灯亮后改开右灯，确认移开旧光源后不会继续守在原处 */
        @Override
        void inspect(int tick) {
            if (tick == 110) {
                var residents = visit.level.getEntitiesOfClass(BeaconRay.class, room());
                visit.expect(residents.size() == 1, "栈台的逐光鳐数量不对 " + residents.size());
                ray = residents.getFirst();
                visit.expect(!ray.isBright(), "两灯熄灭时鳍纹仍在发光");
                view(2, 5, 7, 0, 5, 0);
            }
            if (tick == 140) {
                pull(-3);
                view(0, 5, 3, -3, 5, -1);
            }
            if (tick == 220) {
                inspectLight(-3);
                view(-1, 3, 4, -3, 5, -1);
            }
            if (tick == 245) {
                pull(-3);
                pull(3);
                view(0, 5, 4, 3, 5, -1);
            }
            if (tick == 320) {
                inspectLight(3);
                view(1, 4, -4, 3, 5, -1);
            }
            if (tick == 350) {
                pull(3);
            }
            if (tick == 361) {
                visit.expect(ray.isBright(), "逐光鳐熄灯后没有余光");
            }
            if (tick == 383) {
                visit.expect(!ray.isBright(), "逐光鳐没有恢复普通体色");
                view(0, 6, 9, 0, 4, 3);
            }
            if (tick == 454) {
                Vec3 berth = Vec3.atCenterOf(at(0, 5, 0));
                visit.expect(ray.position().distanceTo(berth) < 2.55, "逐光鳐无法返回泊位 " + ray.position());
                view(-8, 7, 11, 0, 4, 0);
            }
        }

        /** 通过灯的真实方块状态和生物到灯的距离核对追光 */
        private void inspectLight(int x) {
            BlockPos lamp = at(x, 3, -1);
            boolean lit = visit.level.getBlockState(lamp).getValue(BlockStateProperties.LIT);
            boolean other = visit.level.getBlockState(at(-x, 3, -1)).getValue(BlockStateProperties.LIT);
            double distance = Vec3.atCenterOf(lamp).add(0, 1.8, 0).distanceTo(ray.position());
            visit.expect(lit && !other, "栈台两路指示灯串线");
            visit.expect(ray.isBright() && distance < 1.7, "逐光鳐没有靠近引航灯 " + distance + " " + ray.position());
            System.out.println("RAY light=" + x + " distance=" + distance + " bright=" + ray.isBright());
        }

        /** 通过拉杆更新粉线，保留灯本身的四刻熄灭延迟 */
        private void pull(int x) {
            var pos = at(x, 3, 1);
            var state = visit.level.getBlockState(pos);
            LeverBlock lever = (LeverBlock) state.getBlock();
            lever.pull(state, visit.level, pos, null);
        }
    }
}
