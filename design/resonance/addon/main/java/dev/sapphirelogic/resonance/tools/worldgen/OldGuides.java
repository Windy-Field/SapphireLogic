package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;
import java.util.Set;

/** 旧谐振界只清理模组原装的教学牌，玩家改写过的牌和计算机的控制标签都保留 */
public final class OldGuides {
    private static final String PREFIX = "sign.sapphirelogic.";
    private static final Set<String> GROUPS = Set.of(
            "court.wake", "court.lamp", "foundry.switch", "foundry.control",
            "gate", "mill", "resonator", "dynamo", "motor", "lift",
            "listener.entry", "listener.defend", "listener.lift", "listener.manifest", "listener.letter",
            "listener.station_a", "listener.station_n", "listener.stop",
            "listener.station_d", "listener.station_r", "listener.station_u");

    /** 旧区块读入时检查一次，不定时扫描地图，不加载相邻区块 */
    public static void register() {
        ServerChunkEvents.CHUNK_LOAD.register(OldGuides::loaded);
    }

    /** 直接在尚未发给客户端的区块里取下原牌，不掉物品也不更新周围线路 */
    private static void loaded(ServerLevel level, LevelChunk chunk, boolean generated) {
        if (generated || level.dimension() != Passage.VALLEY) {
            return;
        }
        for (BlockPos pos : chunk.getBlockEntitiesPos()) {
            if (!chunk.getBlockState(pos).is(Blocks.DARK_OAK_SIGN)) {
                continue;
            }
            if (chunk.getBlockEntity(pos) instanceof SignBlockEntity sign && original(sign)) {
                chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            }
        }
    }

    /** 只认上蜡的发光牌，背面有字、附加了样式或改过任何一行都跳过 */
    private static boolean original(SignBlockEntity sign) {
        var front = sign.getText(SignTextSlot.FRONT);
        var back = sign.getText(SignTextSlot.BACK);
        if (!sign.isWaxed() || !front.hasGlowingText() || back.hasMessage(false) || back.hasMessage(true)) {
            return false;
        }
        List<Component> messages = front.getMessages(false);
        if (!messages.equals(front.getMessages(true)) || messages.size() != 4) {
            return false;
        }
        if (!(messages.getFirst().getContents() instanceof TranslatableContents first)) {
            return false;
        }
        String key = first.getKey();
        if (!key.startsWith(PREFIX) || !key.endsWith(".1")) {
            return false;
        }
        String group = key.substring(PREFIX.length(), key.length() - 2);
        if (!GROUPS.contains(group)) {
            return false;
        }
        for (int index = 0; index < messages.size(); index = index + 1) {
            Component line = messages.get(index);
            if (!line.getStyle().isEmpty() || !line.getSiblings().isEmpty()) {
                return false;
            }
            if (group.equals("lift") && index == 3 && line.getString().isEmpty()) {
                continue;
            }
            if (!(line.getContents() instanceof TranslatableContents text)) {
                return false;
            }
            if (!text.getKey().equals(PREFIX + group + "." + (index + 1)) || text.getArgs().length != 0) {
                return false;
            }
        }
        return true;
    }
}
