package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.resonance.tools.creature.ValeMerchant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.Set;

/** 走访野外河谷，核实农田、河床、村民和回程台都随建筑落地 */
final class VillageVisit extends Expedition {
    private final boolean returning;

    /** 按回声谷模板最深九格的河床确定村里街面的高度 */
    VillageVisit(FieldVisit visit, SiteSearch search, ChunkPos position, boolean returning) {
        super(visit, search, position, 9);
        this.returning = returning;
    }

    /** 先观察整座山谷，再进入磨坊和田庄 */
    @Override
    void inspect(int time) {
        if (time == 0) {
            view(4, 42, 10, 6, 5, 4);
        }
        if (time == 140) {
            view(-16, 17, 39, 4, 6, -8);
        }
        if (time == 210) {
            settlement();
            MillVisit.verifyPower(visit, this);
            enclosure();
            fields();
            river();
            view(4, 24, 62, 30, 1, 31);
        }
        if (time == 280) {
            view(4, 43, -67, 4, 3, 5);
        }
        if (time == 355) {
            view(-38, 46, 56, 6, 5, 4);
        }
    }

    /** 农田边和磨坊中的职业方块不能被地形、树冠或水流冲掉 */
    private void settlement() {
        Set<String> roles = new HashSet<>();
        var residents = visit.level.getEntitiesOfClass(ValeMerchant.class, room());
        for (var person : residents) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(person.getType());
            roles.add(key.getPath());
            visit.expect(!person.isInWall(), "居民卡墙 " + person.blockPosition());
        }
        System.out.println("WILD RESIDENTS " + roles + " count=" + residents.size() + " revisit=" + returning);
        visit.expect(residents.size() == 5 && roles.size() == 5, "职业或住户数量异常");
        visit.expect(visit.level.getBlockState(at(22, 1, -11)).is(Blocks.COMPOSTER), "磨坊工作站缺失");
        visit.expect(visit.level.getBlockState(at(-18, 1, -18)).is(Blocks.SMITHING_TABLE), "校钟师工作站缺失");
        visit.expect(visit.level.getBlockState(at(29, 1, 37)).is(Blocks.COMPOSTER), "田边工作站缺失");
        visit.expect(visit.level.getBlockState(at(29, 3, 37)).is(Blocks.SPRUCE_SLAB), "堆肥棚缺失");
        visit.expect(visit.level.getBlockState(at(12, 1, 35)).is(Blocks.BARREL), "渔夫工作站缺失");
        visit.expect(visit.level.getBlockState(at(46, 1, 35)).is(Blocks.LOOM), "织工工作站缺失");
        String issue = AltarPattern.problem(visit.level, at(-20, -1, 11));
        visit.expect(issue.isEmpty(), "野外回程祭坛缺少部件 " + issue);
        var clock = visit.level.getBlockState(at(-21, 0, 11)).getBlock();
        visit.expect(BuiltInRegistries.BLOCK.getKey(clock).getPath().equals("amethyst_oscillator"), "回程台缺少振荡器");
        for (int z = -20; z <= -12; z = z + 1) {
            visit.expect(visit.level.getBlockState(at(18, 5, z)).is(Blocks.SPRUCE_PLANKS), "副屋屋顶侵入主楼 " + z);
        }
        CacheCheck.village(visit, this);
    }

    /** 拼图不会自动重算栅栏连接，四种朝向下都要检查相邻格之间的横杆 */
    private void enclosure() {
        for (int x = -22; x <= -11; x = x + 1) {
            for (int z : new int[]{-10, 0}) {
                var state = visit.level.getBlockState(at(x, 1, z));
                if (state.is(Blocks.SPRUCE_FENCE_GATE)) {
                    continue;
                }
                boolean across = state.getValue(BlockStateProperties.EAST) && state.getValue(BlockStateProperties.WEST);
                boolean along = state.getValue(BlockStateProperties.NORTH) && state.getValue(BlockStateProperties.SOUTH);
                visit.expect(across || along, "鹿舍缺少横杆 " + at(x, 1, z));
            }
        }
    }

    /** 村民可能正在收割，所以单独核对每一格耕地，并允许少数作物已采收 */
    private void fields() {
        int crops = 0;
        int farmland = 0;
        for (int center : new int[]{25, 35}) {
            for (int x = center - 3; x <= center + 3; x = x + 1) {
                for (int z = 35; z <= 43; z = z + 1) {
                    var ground = visit.level.getBlockState(at(x, 0, z));
                    if (x == center && z == 39) {
                        visit.expect(ground.is(Blocks.WATER), "田心缺水");
                        visit.expect(visit.level.canSeeSky(at(x, 2, z)), "浮岛遮挡农田日照");
                        continue;
                    }
                    if (ground.is(Blocks.FARMLAND)) {
                        farmland = farmland + 1;
                    } else {
                        System.out.println("WILD SOIL " + at(x, 0, z) + " " + ground);
                    }
                    if (visit.level.getBlockState(at(x, 1, z)).getBlock() instanceof CropBlock) {
                        crops = crops + 1;
                    }
                }
            }
        }
        System.out.println("WILD FARM crops=" + crops + " soil=" + farmland);
        visit.expect(farmland == 124 && crops >= 114, "耕地或作物缺失");
    }

    /** 桥下应该有水，桥面和岸上的路各留出两格行走空间 */
    private void river() {
        visit.expect(visit.level.getBlockState(at(0, -4, 10)).is(Blocks.WATER), "桥下河道断开");
        visit.expect(visit.level.getBlockState(at(1, -4, 35)).is(Blocks.WATER), "渔船码头没有水");
        visit.expect(!visit.level.isEmptyBlock(at(0, 3, 10)), "拱桥没有连接两岸");
        for (int x = -12; x <= 12; x = x + 1) {
            int top = 3;
            if (Math.abs(x) >= 6) {
                top = Math.max(0, 3 - (Math.abs(x) - 4) / 2);
            }
            visit.expect(!visit.level.isEmptyBlock(at(x, top, 10)), "桥面有断口 " + x);
            for (int y = top + 1; y <= top + 2; y = y + 1) {
                var pos = at(x, y, 10);
                var state = visit.level.getBlockState(pos);
                visit.expect(state.getCollisionShape(visit.level, pos).isEmpty(), "桥面被挡 " + pos);
            }
        }
    }
}
