package dev.sapphirelogic.resonance.tools.travel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 演算庭最远两列相隔十个区块。让两层电路和它们的邻块都就绪后再安放模板 */
public final class CourtLoading {
    private static final ResourceLocation RECORD = ResourceLocation.tryParse("sapphirelogic:tide_computer");
    private static final int WEST = 176;
    private static final int EAST = 336;
    private static final int NORTH = -64;
    private static final int SOUTH = 64;
    private static final int BOTTOM = 233;
    private static final int TOP = 296;

    /** 访客在教学区内操作时延长已有的短期区块票，最后一人离开后仍由原版自动释放 */
    public static boolean operating(ServerLevel level, ServerPlayer player) {
        if (level.dimension() != Passage.VALLEY || !inside(player.blockPosition())) {
            return false;
        }
        return level.getServer().getCommandStorage().get(RECORD).getBoolean("ready");
    }

    /** 最外围额外检查一格。读取内部方块的相邻状态时就不会同步等待区块的光照计算 */
    public static boolean ready(ServerLevel level, ResourceLocation id, BlockPos start) {
        if (level.dimension() != Passage.VALLEY || !inside(start)) {
            return true;
        }
        if (!id.getNamespace().equals("sapphirelogic") || !id.getPath().startsWith("computer/part_")) {
            return true;
        }
        int left = SectionPos.blockToSectionCoord(WEST - 1);
        int right = SectionPos.blockToSectionCoord(EAST + 1);
        int first = SectionPos.blockToSectionCoord(NORTH - 1);
        int last = SectionPos.blockToSectionCoord(SOUTH + 1);
        var chunks = level.getChunkSource();
        for (int x = left; x <= right; x = x + 1) {
            for (int z = first; z <= last; z = z + 1) {
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null) {
                    return false;
                }
                // 旧版刚生成的区块能读到方块，但还不能接收逻辑门的预约刻
                if (coversPanel(x, z) && !level.isPositionEntityTicking(chunk.getPos().getWorldPosition())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 外沿多读的一格只参与邻居判断，不要求整圈都处在实体运算范围 */
    private static boolean coversPanel(int x, int z) {
        return x >= SectionPos.blockToSectionCoord(WEST) && x <= SectionPos.blockToSectionCoord(EAST)
                && z >= SectionPos.blockToSectionCoord(NORTH) && z <= SectionPos.blockToSectionCoord(SOUTH);
    }

    /** 只覆盖固定的空中教学区，不给正下方的野外地形常驻加载 */
    private static boolean inside(BlockPos point) {
        return point.getX() >= WEST && point.getX() <= EAST
                && point.getZ() >= NORTH && point.getZ() <= SOUTH
                && point.getY() >= BOTTOM && point.getY() <= TOP;
    }
}
