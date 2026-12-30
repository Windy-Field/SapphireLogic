package dev.sapphirelogic.tools.signal;

import dev.sapphirelogic.tools.wire.FeedbackPath;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** 两只互相抑制的门同时争用时，只允许本次有效的置位或复位胜出 */
final class FeedbackPairs {
    private final Set<BlockPos> justReleased = new HashSet<>();
    private final Map<BlockPos, BlockPos> waiting = new HashMap<>();

    /** 一次只检查正在争用的同类输出，不改动普通与或门、反相链和多级时钟 */
    Set<BlockPos> resolve(ServerLevel level, Map<BlockPos, SignalClock.Reading> changes) {
        Map<Block, Set<BlockPos>> candidates = new HashMap<>();
        for (Map.Entry<BlockPos, SignalClock.Reading> entry : changes.entrySet()) {
            SignalClock.Reading reading = entry.getValue();
            if (!reading.device.inhibits(reading.next)) {
                continue;
            }
            BlockPos pos = entry.getKey();
            if (!SapphireSignal.loaded(level, pos) || level.getBlockState(pos) != reading.previous) {
                continue;
            }
            Block block = reading.next.getBlock();
            if (!candidates.containsKey(block)) {
                candidates.put(block, new HashSet<>());
            }
            candidates.get(block).add(pos);
        }
        Set<BlockPos> held = new HashSet<>();
        for (Set<BlockPos> group : candidates.values()) {
            if (group.size() >= 2) {
                resolveGroup(level, group, held);
            }
        }
        justReleased.clear();
        return held;
    }

    /** 记录刚刚撤销抑制的门。下一刻另一侧已经开始置位时，这只门不能抢先反弹 */
    void remember(BlockPos pos, SignalClock.Reading change) {
        if (change.device.inhibits(change.previous)) {
            justReleased.add(pos);
        }
    }

    /** 禁态同时解除时两侧暂时保持，等到新的有效输入再让两侧一起参与采样 */
    BlockPos resume(BlockPos pos) {
        BlockPos other = waiting.remove(pos);
        if (other != null) {
            waiting.remove(other);
        }
        return other;
    }

    /** 仅处理唯一相互连接的两个节点，避免错误地仲裁更大环路 */
    private void resolveGroup(ServerLevel level, Set<BlockPos> group, Set<BlockPos> held) {
        Map<BlockPos, Set<BlockPos>> links = new HashMap<>();
        for (BlockPos pos : group) {
            links.put(pos, FeedbackPath.targets(level, pos, group));
        }
        Map<BlockPos, BlockPos> pairs = new HashMap<>();
        for (BlockPos pos : group) {
            BlockPos partner = null;
            for (BlockPos target : links.get(pos)) {
                if (links.get(target).contains(pos)) {
                    if (partner != null) {
                        partner = null;
                        break;
                    }
                    partner = target;
                }
            }
            if (partner != null) {
                pairs.put(pos, partner);
            }
        }
        for (Map.Entry<BlockPos, BlockPos> pair : pairs.entrySet()) {
            BlockPos pos = pair.getKey();
            BlockPos other = pair.getValue();
            if (!pos.equals(pairs.get(other))) {
                continue;
            }
            if (justReleased.contains(pos) == justReleased.contains(other)) {
                held.add(pos);
                waiting.put(pos, other);
            } else if (justReleased.contains(pos)) {
                held.add(pos);
            }
        }
    }
}
