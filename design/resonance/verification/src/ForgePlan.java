package dev.sapphirelogic.resonance.check;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 在独立客户端拍摄锻场的线路俯视图，服务器和保存的建筑都保留完整屋架 */
final class ForgePlan implements TrialPlan {
    private static final int[] SHOTS = {220, 275, 322, 357, 392};
    private static final int[] SWITCHES = {0, 14, -14, 14, 0, -14};
    private final FieldVisit visit;
    private final boolean kiln;
    private volatile Floor floor;
    private boolean open;

    /** 只对本次测试定位到的厂房取景 */
    ForgePlan(MinecraftServer server, boolean kiln) {
        visit = new FieldVisit(server, false);
        this.kiln = kiln;
    }

    /** 在服务端检查实际线路，结束前再核对一次，确认客户端取景没有改动建筑 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty peaceful");
            visit.command("time of sapphirelogic:resonance set 2200");
            var search = new SiteSearch(visit.level, "induction_forge");
            floor = new Floor(visit, search, search.forge(kiln));
        }
        if (floor != null) {
            floor.inspect(tick);
        }
        if (tick == 1230) {
            return visit.report();
        }
        return false;
    }

    /** 客户端收到建筑后再隐藏头顶的遮挡物，等待区块完成重绘后截图 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 120 && floor != null && !open) {
            floor.showFloor();
            open = true;
        }
        for (int shot : SHOTS) {
            if (tick >= shot && previous < shot && tick < shot + 7) {
                return shot;
            }
        }
        return 0;
    }

    /** 让机柜始终位于画面上方，便于对照两个变体 */
    private static final class Floor extends ForgeFloor {
        private int initialRoof;
        private ForgeMeter meter;
        private ForgeRepairs repairs;

        /** 相机朝向跟随自然生成的结构旋转 */
        Floor(FieldVisit visit, SiteSearch search, ChunkPos chunk) {
            super(visit, search, chunk);
            overview();
        }

        /** 所有画面从同一高度俯看，避免不同选区看起来大小不一 */
        private void overview() {
            BlockPos eye = at(0, 37, -1);
            float yaw = turn.rotate(Direction.NORTH).toYRot();
            String place = (eye.getX() + 0.5) + " " + eye.getY() + " " + (eye.getZ() + 0.5);
            visit.command("execute in sapphirelogic:resonance run tp @s " + place + " " + yaw + " 90");
        }

        /** 按顺序接好线路，先验证只修一路也能工作，再测试全部六种有向切换 */
        @Override
        void inspect(int tick) {
            if (tick == 860) {
                repairs = new ForgeRepairs(this);
            }
            if (repairs != null) {
                repairs.inspect(tick);
                return;
            }
            if (tick == 107) {
                inspectFloor();
                initialRoof = roofBlocks();
            }
            if (tick == 235) {
                visit.command("gamemode creative");
                place(gap(-14), "sapphire_dust");
                meter = new ForgeMeter(this, 1);
                panel(-14, true);
                backToSky();
            }
            if (tick == 250) {
                meter.verify(-14);
                // 误按未补好的右柜，左柜仍需保持原有输出
                visit.command("gamemode creative");
                panel(14, true);
                backToSky();
            }
            if (tick == 267) {
                meter.verify(-14);
            }
            if (tick == 286) {
                visit.command("gamemode creative");
                place(gap(0), "sapphire_dust");
                place(gap(14), "sapphire_dust");
                meter = new ForgeMeter(this, LINES.length);
                backToSky();
            }
            if (tick >= 295 && tick < 505) {
                int index = (tick - 295) / 35;
                int stage = (tick - 295) % 35;
                int target = SWITCHES[index];
                if (stage == 0) {
                    visit.command("gamemode creative");
                    panel(target, true);
                    backToSky();
                }
                if (stage == 18) {
                    meter.verify(target);
                }
            }
            if (tick == 508) {
                visit.command("gamemode creative");
                panel(14, false);
                backToSky();
            }
            if (tick == 525 || tick == 588) {
                meter.verify(ForgeMeter.OFF);
            }
            if (tick == 540) {
                // 同刻的请求只接受第一个，第二个不能偷走另一个玩家的机会
                visit.command("gamemode creative");
                panel(14, true);
                panel(0, true);
                backToSky();
            }
            if (tick == 556) {
                meter.verify(14);
            }
            if (tick == 575) {
                visit.command("gamemode creative");
                panel(0, false);
                panel(14, true);
                backToSky();
            }
            if (tick == 610 || tick == 680 || tick == 835) {
                visit.command("gamemode creative");
                panel(0, true);
                backToSky();
            }
            if (tick == 630 || tick == 805) {
                meter.verify(0);
                meter.ready(true, false, true);
            }
            if (tick == 825 || tick == 850) {
                meter.verify(ForgeMeter.OFF);
                meter.ready(true, false, true);
            }
            if (meter != null) {
                meter.sample();
            }
            if (tick == 600) {
                visit.expect(initialRoof > 0 && roofBlocks() == initialRoof, "取景改变了服务端的屋架");
            }
        }

        /** 按键和补线走正式玩家交互，再回旁观位置拍摄信号 */
        private void backToSky() {
            visit.command("gamemode spectator");
            overview();
        }

        /** 相机只需要看见场地内侧，不清除周围的景观 */
        private Iterable<BlockPos> roof() {
            return BlockPos.betweenClosed(at(-20, 7, -24), at(20, 26, 23));
        }

        /** 读取真实世界中吊具和屋架的方块数 */
        private int roofBlocks() {
            int count = 0;
            for (BlockPos point : roof()) {
                if (!visit.level.isEmptyBlock(point)) {
                    count = count + 1;
                }
            }
            return count;
        }

        /** 只在客户端视图内剖开屋顶，实际电路、按钮、灯和生物原样显示 */
        private void showFloor() {
            var world = Minecraft.getInstance().level;
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            for (BlockPos point : roof()) {
                if (!world.isEmptyBlock(point)) {
                    world.setBlock(point, Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }
    }
}
