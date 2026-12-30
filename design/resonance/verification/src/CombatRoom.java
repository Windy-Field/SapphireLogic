package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** 只在新建的测试世界搭建隔离房间，避免攻击试验伤及村民 */
final class CombatRoom {
    static final int FEET = 161;
    private static final Block COPPER = BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:waxed_cut_copper"));
    private final ServerLevel level;
    private final List<Mob> actors = new ArrayList<>();

    /** 保留临时生成的实体引用，不对外面的生物作清理 */
    CombatRoom(ServerLevel level) {
        this.level = level;
    }

    /** 用原版石砖、镶边与灯带提供恒定照明 */
    void build() {
        for (int x = -14; x <= 14; x = x + 1) {
            for (int z = -10; z <= 10; z = z + 1) {
                Block floor = Blocks.DEEPSLATE_TILES;
                if (Math.abs(z) == 4 || Math.abs(x) == 10) {
                    floor = COPPER;
                }
                if (x % 5 == 0 && Math.abs(z) == 4) {
                    floor = Blocks.SEA_LANTERN;
                }
                put(x, -1, z, floor);
                put(x, 8, z, Blocks.DEEPSLATE_TILES);
                if (Math.abs(z) == 10 || Math.abs(x) == 14) {
                    wall(x, z);
                }
            }
        }
        for (int x = -12; x <= 12; x = x + 6) {
            for (int z : new int[]{-7, 7}) {
                for (int y = 0; y < 8; y = y + 1) {
                    Block stone = Blocks.POLISHED_BASALT;
                    if (y == 1 || y == 6) {
                        stone = COPPER;
                    }
                    put(x, y, z, stone);
                }
                put(x, 5, z, Blocks.SEA_LANTERN);
            }
        }
    }

    /** 在原点前方生成一个目标，默认停留原地，可由试验开启 AI */
    Mob create(String id, double x, double z, float angle) {
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
        Mob mob = (Mob) type.create(level, EntitySpawnReason.COMMAND);
        if (mob == null) {
            throw new IllegalStateException(id);
        }
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.snapTo(x + 0.5, FEET, z + 0.5);
        mob.setYRot(angle);
        mob.setYHeadRot(angle);
        mob.yBodyRot = angle;
        level.addFreshEntity(mob);
        actors.add(mob);
        return mob;
    }

    /** 放置或撤下高度四格的测试墙，检查正面与跳转两种遮挡 */
    void barrier(int x, Block material) {
        for (int y = 0; y < 4; y = y + 1) {
            for (int z = -1; z <= 1; z = z + 1) {
                put(x, y, z, material);
            }
        }
    }

    /** 每轮结束后只移走测试用个体 */
    void clear() {
        for (Mob actor : actors) {
            actor.discard();
        }
        actors.clear();
    }

    /** 墙壁上的紫色条纹提供清晰的距离参照 */
    private void wall(int x, int z) {
        for (int y = 0; y < 8; y = y + 1) {
            Block block = Blocks.DEEPSLATE_BRICKS;
            if (y == 1 || y == 6) {
                block = Blocks.POLISHED_BLACKSTONE;
            }
            if (y >= 2 && y <= 5 && Math.abs(x % 6) == 3) {
                block = Blocks.AMETHYST_BLOCK;
            }
            put(x, y, z, block);
        }
    }

    /** 所有坐标相对测试地板，施工时不产生掉落物 */
    private void put(int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, FEET + y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
