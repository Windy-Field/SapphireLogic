package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 每种锻场从自己的结构模板读取一次原装粉线和断点，盖板拆除和通断电不会改变这份图纸 */
final class ForgeDrawing {
    private static final int MIDDLE = 27;
    private static final Identifier WIRE = Identifier.parse("sapphirelogic:sapphire_dust");
    private static final Identifier GAP_TILE = Identifier.parse("minecraft:waxed_chiseled_copper");
    private static final Map<StructureTemplate, ForgeDrawing> DRAWINGS = new WeakHashMap<>();
    private final Set<BlockPos> wires = new HashSet<>();
    private int gaps;

    /** 模板以西北角为零点，换到以骑士出生点为零点的坐标后就能用于四种朝向 */
    private ForgeDrawing(StructureTemplate template) {
        BlockPos origin = origin(template.getSize().getY());
        var settings = new StructurePlaceSettings();
        var wire = BuiltInRegistries.BLOCK.getValue(WIRE);
        for (var cell : template.filterBlocks(BlockPos.ZERO, settings, wire)) {
            // 地下计时板有独立的粉线，不能占用玩家在战斗地面上的补线额度
            if (cell.pos().getY() == origin.getY() && cell.state().getBlock() instanceof SapphireWireBlock) {
                wires.add(cell.pos().subtract(origin));
            }
        }
        // 屋檐也有同款铜块，只统计铺在地坪上的维修标记
        var tile = BuiltInRegistries.BLOCK.getValue(GAP_TILE);
        for (var marker : template.filterBlocks(BlockPos.ZERO, settings, tile)) {
            if (marker.pos().getY() == origin.getY() - 1) {
                gaps = gaps + 1;
            }
        }
    }

    /** 结构模板与场内保护使用相同的高度基准 */
    static BlockPos origin(int height) {
        return new BlockPos(MIDDLE, ArenaKind.FORGE.floorIndex(height), MIDDLE);
    }

    /** 图纸随模板缓存，数据包重载后新模板会重新建立索引 */
    static ForgeDrawing find(ServerLevel level, PoolElementStructurePiece piece) {
        if (!(piece.getElement() instanceof SinglePoolElement element)) {
            return null;
        }
        Identifier name = element.getTemplateLocation();
        if (name == null) {
            return null;
        }
        var template = level.getStructureTemplateManager().get(name).orElse(null);
        if (template == null) {
            return null;
        }
        ForgeDrawing drawing = DRAWINGS.get(template);
        if (drawing == null) {
            drawing = new ForgeDrawing(template);
            DRAWINGS.put(template, drawing);
        }
        if (drawing.wires.isEmpty()) {
            return null;
        }
        return drawing;
    }

    /** 只有图纸生成时就有粉线的位置受保护，玩家补上的断点不在集合中 */
    boolean original(BlockPos local) {
        return wires.contains(local);
    }

    /** 补齐所有原始断点需要的粉线总数 */
    int repairedSize() {
        return wires.size() + gaps;
    }
}
