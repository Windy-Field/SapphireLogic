package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.Codec;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 已生成的村庄不会重建，只在旧磨坊原有的两列木梯上方补开一排楼板 */
public final class MillLoftUpgrade implements ServerChunkEvents.FullChunkStatusChange,
        ServerTickEvents.EndTick, ServerLifecycleEvents.ServerStopped {
    private static final Identifier VILLAGE = Identifier.parse("sapphirelogic:ruins/echo_village");
    private static final Identifier ENTRY = Identifier.parse("sapphirelogic:echo_vale");
    private static final BlockPos FIXED = new BlockPos(9, 68, -23);
    private static final int STEPS = 5;
    private final AttachmentType<Boolean> checked;
    private final Set<ChunkPos> waiting = new HashSet<>();

    /** 记录检查过的磨坊区块，玩家后续自行铺设的楼板不会被反复移除 */
    private MillLoftUpgrade() {
        Identifier id = Identifier.parse("sapphirelogic_resonance:mill_loft_checked");
        checked = AttachmentRegistry.create(id, MillLoftUpgrade::persist);
    }

    /** 区块状态回调只收集位置。等服务器完成这一刻的加载后才能改动世界 */
    public static void register() {
        MillLoftUpgrade listener = new MillLoftUpgrade();
        ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register(listener);
        ServerTickEvents.END_SERVER_TICK.register(listener);
        ServerLifecycleEvents.SERVER_STOPPED.register(listener);
    }

    /** 随区块存档，不需要每个玩家分别保存 */
    private static void persist(AttachmentRegistry.Builder<Boolean> builder) {
        builder.persistent(Codec.BOOL);
    }

    /** 只处理开始运行的谐振界区块，直接读取该区块已有的结构引用 */
    @Override
    public void onFullChunkStatusChange(ServerLevel level, LevelChunk chunk,
                                         FullChunkStatus previous, FullChunkStatus current) {
        if (level.dimension() != Passage.VALLEY || previous.isOrAfter(FullChunkStatus.BLOCK_TICKING)
                || !current.isOrAfter(FullChunkStatus.BLOCK_TICKING) || chunk.getAttached(checked) != null) {
            return;
        }
        if (chunk.getPos().contains(FIXED) || !chunk.getAllReferences().isEmpty()) {
            waiting.add(chunk.getPos());
        }
    }

    /** 用不请求加载的查询取回完整区块。中途卸载的区块留待下次进入时再检查 */
    @Override
    public void onEndTick(MinecraftServer server) {
        if (waiting.isEmpty()) {
            return;
        }
        ServerLevel level = server.getLevel(Passage.VALLEY);
        List<ChunkPos> positions = List.copyOf(waiting);
        waiting.clear();
        if (level == null) {
            return;
        }
        for (ChunkPos position : positions) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(position.x(), position.z());
            if (chunk != null && chunk.getAttached(checked) == null) {
                inspect(level, chunk);
            }
        }
    }

    /** 单人游戏退出后不能把旧世界的待查位置带到下一个存档 */
    @Override
    public void onServerStopped(MinecraftServer server) {
        waiting.clear();
    }

    /** 固定入口由存档中的建村记录确认，远方村落由结构引用确认 */
    private void inspect(ServerLevel level, LevelChunk chunk) {
        if (chunk.getPos().contains(FIXED)) {
            chunk.setAttached(checked, true);
            if (level.getServer().getCommandStorage().get(ENTRY).getBooleanOr("ready", false)) {
                repair(level, chunk, FIXED, Direction.EAST);
            }
            return;
        }
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Structure village = registry.getValue(VILLAGE);
        if (village == null) {
            return;
        }
        for (long reference : chunk.getReferencesForStructure(village)) {
            ChunkPos start = ChunkPos.unpack(reference);
            checkVillage(level, chunk, start);
        }
    }

    /** 根据村庄原点和旋转推导楼梯所在列，不加载周围的其他区块 */
    private void checkVillage(ServerLevel level, LevelChunk chunk, ChunkPos start) {
        BlockPos origin = new BlockPos(start.getMinBlockX(), 0, start.getMinBlockZ());
        for (Rotation turn : Rotation.values()) {
            BlockPos column = origin.offset(FIXED.atY(0).rotate(turn));
            if (!chunk.getPos().contains(column)) {
                continue;
            }
            chunk.setAttached(checked, true);
            Direction uphill = turn.rotate(Direction.EAST);
            for (int height = level.getMinY() + 1; height < level.getMaxY() - STEPS; height = height + 1) {
                BlockPos first = column.atY(height);
                if (chunk.getBlockState(first).is(Blocks.SPRUCE_STAIRS) && repair(level, chunk, first, uphill)) {
                    return;
                }
            }
        }
    }

    /** 两列都必须完全匹配旧模板。只要有一处改建，整段保持原状 */
    private boolean repair(ServerLevel level, LevelChunk chunk, BlockPos first, Direction uphill) {
        BlockPos second = first.relative(uphill.getClockWise());
        if (!original(chunk, first, uphill) || !original(chunk, second, uphill)) {
            return false;
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(first.relative(uphill).above(STEPS - 1), Blocks.AIR.defaultBlockState(), flags);
        level.setBlock(second.relative(uphill).above(STEPS - 1), Blocks.AIR.defaultBlockState(), flags);
        return true;
    }

    /** 逐格确认踏步、上下层木地板、原楼梯口和目标楼板上下的空间 */
    private boolean original(LevelChunk chunk, BlockPos first, Direction uphill) {
        for (int step = 0; step < STEPS; step = step + 1) {
            BlockPos column = first.relative(uphill, step);
            BlockState stair = chunk.getBlockState(column.above(step));
            if (!stair.is(Blocks.SPRUCE_STAIRS) || stair.getValue(StairBlock.HALF) != Half.BOTTOM
                    || stair.getValue(StairBlock.FACING) != uphill) {
                return false;
            }
            if (!chunk.getBlockState(column.below()).is(Blocks.SPRUCE_PLANKS)) {
                return false;
            }
            BlockPos floor = column.above(STEPS - 1);
            if (step < 2 && !chunk.getBlockState(floor).is(Blocks.SPRUCE_PLANKS)) {
                return false;
            }
            if (step >= 2 && step < STEPS - 1 && !chunk.getBlockState(floor).isAir()) {
                return false;
            }
            if (!chunk.getBlockState(floor.above()).isAir() || !chunk.getBlockState(floor.above(2)).isAir()) {
                return false;
            }
        }
        BlockPos opening = first.relative(uphill).above(STEPS - 1);
        return chunk.getBlockState(opening.below()).isAir() && chunk.getBlockState(opening.below(2)).isAir();
    }
}
