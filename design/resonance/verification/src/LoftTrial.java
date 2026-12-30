package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

/** 重开修复前的独立测试世界，确认已生成的楼梯也能上下通行 */
final class LoftTrial implements TrialPlan {
    private final FieldVisit visit;
    private final boolean wild;
    private final boolean edited;
    private SiteFrame site;

    /** 禁止在新世界自建楼梯代替旧存档的真实样本 */
    LoftTrial(MinecraftServer server, String label, boolean reviewing) {
        if (!reviewing) {
            throw new IllegalArgumentException("旧磨坊检查需要测试存档副本");
        }
        visit = new FieldVisit(server, false);
        wild = label.startsWith("LoftWild");
        edited = label.startsWith("LoftEdited");
    }

    /** 先拍摄上下两个出口，再用玩家本人走过完整木梯 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("gamemode spectator");
            visit.command("time set 1800");
            site = locate();
            view(8, 1, -20, 12, 3, -23);
        }
        if (tick == 72) {
            verifyFloor();
        }
        if (tick == 102) {
            view(15, 7, -21, 11, 4, -23);
        }
        if (tick == 163) {
            if (edited) {
                return visit.report();
            }
            visit.command("gamemode survival");
            visit.command("tp @s " + site.pose(8, 1, -22, 12, 3, -22));
        }
        if (tick == 184) {
            walk();
            // 在这份副本中模拟玩家重新铺板，下一次启动不应重复修补
            if (!wild) {
                for (int z = -23; z <= -22; z = z + 1) {
                    visit.level.setBlockAndUpdate(site.at(10, 5, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
            return visit.report();
        }
        return false;
    }

    /** 用原版保存的拼图旋转和地基位置找到野外磨坊 */
    private SiteFrame locate() {
        if (!wild) {
            return new SiteFrame(new BlockPos(0, 67, 0), Rotation.NONE);
        }
        SiteSearch search = new SiteSearch(visit.level, "echo_village");
        ChunkPos chunk = search.find(0, 0);
        var piece = search.open(chunk).getPieces().getLast();
        int floor = piece.getBoundingBox().minY() + 9;
        BlockPos origin = new BlockPos(chunk.getMinBlockX(), floor, chunk.getMinBlockZ());
        return new SiteFrame(origin, piece.getRotation());
    }

    /** 对比要修补的两格以及相邻完好的楼板 */
    private void verifyFloor() {
        for (int z = -23; z <= -22; z = z + 1) {
            var floor = visit.level.getBlockState(site.at(10, 5, z));
            if (edited) {
                visit.expect(floor.is(Blocks.SPRUCE_PLANKS), "重复修补破坏玩家新铺的木板");
            } else {
                visit.expect(floor.isAir(), "旧楼板仍然挡路 " + floor);
            }
            visit.expect(visit.level.getBlockState(site.at(9, 5, z)).is(Blocks.SPRUCE_PLANKS), "相邻楼板被改动");
        }
        System.out.println("LOFT FLOOR origin=" + site.origin + " rotation=" + site.turn + " edited=" + edited);
    }

    /** 在真实磨坊里验证连续上楼、下楼，无须跳跃或低头潜行 */
    private void walk() {
        StairWalker walker = new StairWalker(visit.player);
        Direction up = site.turn.rotate(Direction.EAST);
        for (int z = -23; z <= -22; z = z + 1) {
            BlockPos start = site.at(8, 1, z);
            BlockPos end = site.at(14, 6, z);
            visit.expect(walker.cross(start, end, up), "旧磨坊上楼受阻");
            visit.expect(walker.cross(end, start, up.getOpposite()), "旧磨坊下楼受阻");
        }
        System.out.println("LOFT WALK lanes=2 directions=2");
    }

    /** 使用模板相对位置构图，旋转后的村庄能拍到相同位置 */
    private void view(int x, int y, int z, int east, int height, int south) {
        String pose = site.pose(x, y, z, east, height, south);
        visit.command("execute in sapphirelogic:resonance run tp @s " + pose);
    }

    /** 等客户端完整显示楼板和楼梯再截图 */
    @Override
    public int photo(int tick, int previous) {
        if (tick >= 85 && tick < 99 && previous < 85) {
            return 85;
        }
        if (tick >= 143 && tick < 159 && previous < 143) {
            return 143;
        }
        return 0;
    }
}
