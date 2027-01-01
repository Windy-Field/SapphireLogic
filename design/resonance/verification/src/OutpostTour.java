package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.material.Fluids;

/** 按原版结构记录定位地面遗迹和散落小岛，核对门前台阶、桥墩和各自的藏箱 */
final class OutpostTour implements TrialPlan {
    private static final int INTERVAL = 176;
    private static final Target[] DESTINATIONS = {
            new Target("waystation", 1, 0, 2, -3, Blocks.SPRUCE_PLANKS,
                    new Angle(10, 7, 18, 6, 0), new Angle(0, 2, 4, 3, -3)),
            new Target("wind_lookout", 1, 1, 2, 0, Blocks.POLISHED_TUFF,
                    new Angle(9, 9, 19, 8, 0), new Angle(-11, 9, -16, 7, 0)),
            new Target("sky_dock", 12, 0, 3, -4, Blocks.SPRUCE_PLANKS,
                    new Angle(13, 13, 25, 10, 0), new Angle(-3, 4, 7, 4, -3)),
            new Target("prism_arch", 13, 0, 0, -5, Blocks.SMOOTH_QUARTZ,
                    new Angle(10, 10, 22, 6, 0), new Angle(0, 2, 8, 7, 0)),
            new Target("bell_tower", 4, 0, 5, -4, null),
            new Target("loom_house", 4, 3, 2, -4, null),
            new Target("tide_weir", 18, -15, 5, -1, null),
            new Target("outcrop", 5, 0, 0, 2, Blocks.SMOOTH_BASALT),
            new Target("needle", 8, 0, 0, 2, Blocks.DARK_PRISMARINE),
            new Target("willow", 10, 0, 1, 1, Blocks.DARK_PRISMARINE),
            new Target("relay", 10, -8, 1, 0, Blocks.POLISHED_TUFF),
            new Target("archive", 12, -11, 1, 0, Blocks.BOOKSHELF),
            new Target("observatory", 12, 9, 1, -4, Blocks.POLISHED_BLACKSTONE)
    };

    private final FieldVisit visit;
    private Stop current;

    /** 每个地点只从自然生成的方块中取样 */
    OutpostTour(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 远距离抽样时也从原版定位结果恢复箱位，每座岛都使用相同的检查 */
    static BlockPos inspectNearest(FieldVisit visit, String name, int east, int south) {
        for (Target target : DESTINATIONS) {
            if (target.name.equals(name)) {
                var search = new SiteSearch(visit.level, name);
                var chunk = search.find(east, south);
                var stop = new Stop(visit, search, chunk, target);
                return stop.inspectCache();
            }
        }
        throw new IllegalArgumentException("没有登记地标 " + name);
    }

    /** 前后两张照片分别查看正面和背面 */
    @Override
    public int photo(int tick, int previous) {
        if (tick < 25) {
            return 0;
        }
        int elapsed = (tick - 25) % INTERVAL;
        int time = tick - elapsed;
        for (int photo : new int[]{105, 165}) {
            int due = time + photo;
            if (previous < due && tick >= due && tick < due + 6) {
                return due;
            }
        }
        return 0;
    }

    /** 以入口为中心，按原版定位分别查找，期间不放置建筑和战利品 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
        }
        if (tick < 25) {
            return false;
        }
        int index = (tick - 25) / INTERVAL;
        int time = (tick - 25) % INTERVAL;
        if (index == DESTINATIONS.length) {
            return visit.report();
        }
        if (time == 0) {
            Target target = DESTINATIONS[index];
            var search = new SiteSearch(visit.level, target.name);
            current = new Stop(visit, search, search.find(0, 0), target);
            visit.command("time of sapphirelogic:resonance set 3200");
        }
        current.inspect(time);
        return false;
    }

    /** 摄影机对准中线，近景可以对准室内柜架 */
    private static final class Angle {
        private final int x;
        private final int y;
        private final int z;
        private final int aimY;
        private final int aimZ;

        /** 用相对建筑中心的机位和镜头高度拍摄同一座地标 */
        private Angle(int x, int y, int z, int aimY, int aimZ) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.aimY = aimY;
            this.aimZ = aimZ;
        }

        /** 观察方向由建筑在世界里的实际朝向决定 */
        void show(Stop stop) {
            stop.view(x, y, z, 0, aimY, aimZ);
        }
    }

    /** 每座地标的地坪深度、柜位、填充方块和两处拍摄位置 */
    private static final class Target {
        private final String name;
        private final int depth;
        private final int chestX;
        private final int chestY;
        private final int chestZ;
        private final Block filling;
        private final Angle front;
        private final Angle detail;

        /** 常规地标从相对的两角拍摄 */
        Target(String name, int depth, int chestX, int chestY, int chestZ, Block filling) {
            this(name, depth, chestX, chestY, chestZ, filling, new Angle(19, 14, 32, 6, 0),
                    new Angle(-26, 18, -29, 4, 0));
        }

        /** 按地标填写地坪深度、补给箱位置、填充方块和全景及细节机位 */
        private Target(String name, int depth, int chestX, int chestY, int chestZ, Block filling, Angle front,
                       Angle detail) {
            this.name = name;
            this.depth = depth;
            this.chestX = chestX;
            this.chestY = chestY;
            this.chestZ = chestZ;
            this.filling = filling;
            this.front = front;
            this.detail = detail;
        }
    }

    /** 入口在本地方向，旋转后再检查实际建筑 */
    private static final class Stop extends Expedition {
        private final Target target;

        /** 进入原版找到的起始区块，保留本次观察对象 */
        Stop(FieldVisit visit, SiteSearch search, ChunkPos chunk, Target target) {
            super(visit, search, chunk, target.depth);
            this.target = target;
        }

        /** 检查通道和箱盖，照片拍摄推迟到玩家已在附近停留数秒之后 */
        @Override
        void inspect(int time) {
            if (time == 0) {
                target.front.show(this);
            }
            if (time == 115) {
                inspectCache();
                if (target.name.equals("waystation") || target.name.equals("wind_lookout")) {
                    stairs(8, 1, 2);
                }
                if (target.name.equals("wind_lookout")) {
                    climb();
                }
                if (target.name.equals("waystation")) {
                    for (int x : new int[]{-4, 4}) {
                        visit.expect(visit.level.getBlockState(at(x, 2, 1)).getBlock() instanceof BedBlock, "驿站缺少床头");
                        visit.expect(visit.level.getBlockState(at(x, 2, 2)).getBlock() instanceof BedBlock, "驿站缺少床尾");
                    }
                }
                if (target.name.equals("bell_tower")) {
                    stairs(14, 1, 8, -4);
                }
                if (target.name.equals("loom_house")) {
                    stairs(12, 1, 5);
                    stairs(-12, -1, 5);
                }
                if (target.name.equals("tide_weir")) {
                    piers();
                }
                System.out.println("WILD OUTPOST " + target.name + " " + origin + " " + turn);
                target.detail.show(this);
            }
        }

        /** 返回旋转后的真实箱位，供跨区域抽样时去重 */
        private BlockPos inspectCache() {
            BlockPos slot = at(target.chestX, target.chestY, target.chestZ);
            CacheCheck.inspect(visit, slot, target.name, target.filling);
            return slot;
        }

        /** 顺着西侧楼梯走到转角，再沿北侧的第二段楼梯登上平台 */
        private void climb() {
            for (int step = 0; step < 4; step = step + 1) {
                checkStep(at(-3, 2 + step, 1 - step));
                checkStep(at(step - 2, 6 + step, -3));
            }
            visit.expect(visit.level.getBlockState(at(-3, 5, -3)).is(Blocks.SPRUCE_PLANKS), "折梯缺少转角");
            visit.expect(visit.level.getBlockState(at(2, 9, -3)).is(Blocks.SPRUCE_PLANKS), "折梯缺少落脚点");
            checkStep(at(2, 10, -2));
        }

        /** 台阶上方至少两格净空，楼梯前不能被山壁堵住或直落洞底 */
        private void stairs(int end, int direction, int rise) {
            stairs(end, direction, rise, 1 - rise);
        }

        /** 钟楼的台基较高，入口的最低一阶单独指定 */
        private void stairs(int end, int direction, int rise, int foot) {
            var level = visit.level;
            BlockPos path = at(0, foot, end + direction);
            visit.expect(level.getBlockState(path).isSolidRender(), "入口没有接地 " + path);
            for (int step = 0; step <= rise; step = step + 1) {
                BlockPos pos = at(0, foot + step, end - direction * step);
                checkStep(pos);
            }
        }

        /** 上半级时玩家仍占用身后的方块，所以要连第三格一起检查 */
        private void checkStep(BlockPos pos) {
            var level = visit.level;
            var tread = level.getBlockState(pos);
            visit.expect(tread.getBlock() instanceof StairBlock, "台阶缺口 " + pos);
            for (int y = 1; y <= 3; y = y + 1) {
                var above = pos.above(y);
                var block = level.getBlockState(above);
                visit.expect(block.getCollisionShape(level, above).isEmpty(), "台阶通道被堵 " + above);
            }
        }

        /** 观潮闸桥墩下需要实心湖床，桥孔之间的水面仍能通船 */
        private void piers() {
            for (int x = -12; x <= 12; x = x + 6) {
                BlockPos support = at(x, -18, 0);
                var floor = visit.level.getBlockState(support.below());
                visit.expect(!floor.isAir() && floor.getFluidState().isEmpty(), "桥墩没有接触湖底 " + support);
                if (x < 12) {
                    var channel = at(x + 3, -1, 0);
                    var water = visit.level.getFluidState(channel);
                    visit.expect(water.is(Fluids.WATER), "桥洞缺水 " + channel);
                    visit.expect(visit.level.getBlockState(channel.above()).is(Blocks.AIR), "桥孔被截断 " + channel);
                }
            }
        }
    }
}
