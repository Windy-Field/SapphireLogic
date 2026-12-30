package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/** 守卫、玩家和间接破坏共用同一座自然建筑的边界，不包含地基外侧的修坡 */
public final class ChallengeSite {
    /** 机械指针和钟庭保护只查钟庭的实际拼图片段 */
    public static PoolElementStructurePiece clock(ServerLevel level, BlockPos pos) {
        return find(level, pos, ArenaKind.CLOCK);
    }

    /** 两种锻场共用结构注册名，具体走线按拼图引用的模板区分 */
    static PoolElementStructurePiece forge(ServerLevel level, BlockPos pos) {
        return find(level, pos, ArenaKind.FORGE);
    }

    /** 活塞、爆炸和流体不能代替玩家拆掉受保护的线或下方承托的地砖 */
    public static boolean protectedAt(ServerLevel level, BlockPos pos) {
        return ArenaSite.at(level, pos) != null;
    }

    /** 相邻场地之间不能互用机关 */
    private static PoolElementStructurePiece find(ServerLevel level, BlockPos pos, ArenaKind kind) {
        ArenaSite site = ArenaSite.at(level, pos);
        if (site == null || site.kind != kind) {
            return null;
        }
        return site.piece;
    }
}
