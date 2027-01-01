package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.worldgen.ChallengeSite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** 用站台边缘两盏海晶灯检查完整的建筑跨度，避免客户端分批渲染掩盖实际缺块 */
final class StationWalls {
    private static final int WIDTH = 63;
    private static final int LAMP_HEIGHT = 5;
    private static final int LAMP_ROW = 2;

    /** 按原生模板转向换算坐标，东西两侧都必须有正确材质和场地保护 */
    static void check(ServerLevel level, ArenaSite site) {
        if (site == null || site.kind != ArenaKind.STATION) {
            throw new IllegalStateException("报务员没有关联末班站");
        }
        for (int column : new int[]{0, WIDTH - 1}) {
            BlockPos lamp = new BlockPos(column, LAMP_HEIGHT, LAMP_ROW);
            BlockPos point = site.piece.getPosition().offset(lamp.rotate(site.piece.getRotation()));
            if (!level.getBlockState(point).is(Blocks.SEA_LANTERN) || !ChallengeSite.protectedAt(level, point)) {
                throw new IllegalStateException("末班站缺失边灯或保护范围 " + point);
            }
        }
        System.out.println("PORT WALLS ready");
    }
}
