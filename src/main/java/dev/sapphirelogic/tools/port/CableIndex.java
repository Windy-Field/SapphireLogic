package dev.sapphirelogic.tools.port;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** 端点用于查找相连的设备，经过的区块用于查找附近的线和地形变化 */
final class CableIndex {
    private final Map<BlockPos, Set<Cable>> endpoints = new HashMap<>();
    private final Map<ChunkPos, Set<Cable>> chunks = new HashMap<>();

    /** 新建和读档时都要登记两端以及中途经过的区块 */
    void add(Cable cable) {
        add(endpoints, cable.source.pos, cable);
        add(endpoints, cable.target.pos, cable);
        for (ChunkPos chunk : cable.coveredChunks()) {
            add(chunks, chunk, cable);
        }
    }

    /** 剪线后同时清除两种索引，避免已移除的线路继续响应更新 */
    void remove(Cable cable) {
        remove(endpoints, cable.source.pos, cable);
        remove(endpoints, cable.target.pos, cable);
        for (ChunkPos chunk : cable.coveredChunks()) {
            remove(chunks, chunk, cable);
        }
    }

    /** 查找直接接在指定方块上的线，路过该方块的线不算 */
    Set<Cable> at(BlockPos pos) {
        return endpoints.getOrDefault(pos, Set.of());
    }

    /** 查找可能经过指定区块的线 */
    Set<Cable> inChunk(ChunkPos chunk) {
        return chunks.getOrDefault(chunk, Set.of());
    }

    /** 收集玩家附近的线，经过多个区块的同一根线只返回一次 */
    Set<Cable> nearby(ChunkPos center, int radius) {
        Set<Cable> visible = new LinkedHashSet<>();
        for (int x = center.x() - radius; x <= center.x() + radius; x = x + 1) {
            for (int z = center.z() - radius; z <= center.z() + radius; z = z + 1) {
                visible.addAll(inChunk(new ChunkPos(x, z)));
            }
        }
        return visible;
    }

    /** 位置和区块共用分组规则，有第一根线时才创建分组 */
    private <K> void add(Map<K, Set<Cable>> groups, K key, Cable cable) {
        Set<Cable> group = groups.get(key);
        if (group == null) {
            group = new LinkedHashSet<>();
            groups.put(key, group);
        }
        group.add(cable);
    }

    /** 移除最后一根线时也释放空分组 */
    private <K> void remove(Map<K, Set<Cable>> groups, K key, Cable cable) {
        Set<Cable> group = groups.get(key);
        if (group == null) {
            return;
        }
        group.remove(cable);
        if (group.isEmpty()) {
            groups.remove(key);
        }
    }
}
