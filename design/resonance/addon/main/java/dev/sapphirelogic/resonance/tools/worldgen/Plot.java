package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Locale;
import java.util.OptionalInt;

/** 建筑的选址条件。采样只读取生成器的原始高度，不会提前加载周围区块 */
public final class Plot {
    public static final Codec<Plot> CODEC = RecordCodecBuilder.create(Plot::definition);
    private static final int LARGE_STEP = 12;
    private static final int SMALL_STEP = 5;
    private static final int LARGE_SIZE = 48;
    private final Layer layer;
    private final int minimum;
    private final int maximum;
    private final int relief;
    private final int margin;

    /** 按地标配置设置高度范围、地形起伏上限和边缘留空 */
    public Plot(Layer layer, int minimum, int maximum, int relief, int margin) {
        this.layer = layer;
        this.minimum = minimum;
        this.maximum = maximum;
        this.relief = relief;
        this.margin = margin;
    }

    /** 告诉存档编码器本地标位于水面、陆地还是天空 */
    public Layer layer() {
        return layer;
    }

    /** 返回允许放置地标的最低高度 */
    public int minimum() {
        return minimum;
    }

    /** 返回允许放置地标的最高高度 */
    public int maximum() {
        return maximum;
    }

    /** 返回地面采样点之间允许的最大高差 */
    public int relief() {
        return relief;
    }

    /** 返回建筑边缘需要留出的范围 */
    public int margin() {
        return margin;
    }

    /** 只允许三种已知环境。数据包拼写错误时在加载阶段报告 */
    public enum Layer implements StringRepresentable {
        LAND, WATER, SKY;

        /** 原版配置中的类型名称使用英文小写 */
        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** 返回能够安放建筑的地坪高度，不适合的地点交回原版继续选址 */
    OptionalInt height(Structure.GenerationContext context, BoundingBox bounds) {
        if (layer == Layer.SKY) {
            return OptionalInt.of(context.random().nextIntBetweenInclusive(minimum, maximum));
        }
        var sample = new Elevations();
        if (!survey(context, bounds, sample)) {
            return OptionalInt.empty();
        }
        int seaLevel = context.chunkGenerator().getSeaLevel();
        if (layer == Layer.WATER) {
            // 桥墩必须够到湖底，闸门下方还要留出行船的水面
            if (sample.low < seaLevel + bounds.minY() || sample.high >= seaLevel - 1) {
                return OptionalInt.empty();
            }
            return OptionalInt.of(seaLevel);
        }
        int floor = Math.round((float) sample.sum / sample.count);
        if (floor <= seaLevel) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(floor);
    }

    /** 村庄和陆地遗迹铺坡，水闸由自身的桥墩承重 */
    boolean needsGround() {
        return layer == Layer.LAND;
    }

    /** 高空遗迹不影响其下方的树林 */
    boolean protectsGround() {
        return layer != Layer.SKY;
    }

    /** 采样包含四角、沿边和内部，各处都要满足海拔和落差要求 */
    private boolean survey(Structure.GenerationContext context, BoundingBox area, Elevations sample) {
        int step = SMALL_STEP;
        if (area.getXSpan() > LARGE_SIZE || area.getZSpan() > LARGE_SIZE) {
            step = LARGE_STEP;
        }
        for (int east = area.minX(); east < area.maxX() + step; east = east + step) {
            int x = Math.min(east, area.maxX());
            for (int south = area.minZ(); south < area.maxZ() + step; south = south + step) {
                int z = Math.min(south, area.maxZ());
                // 取湖底而非水面，防止把整片湖当成平原
                int bed = context.chunkGenerator().getFirstOccupiedHeight(x, z,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                if (bed < minimum || bed > maximum) {
                    return false;
                }
                sample.include(bed);
                if (sample.high - sample.low > relief) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 所有允许的高度、落差、缓坡宽度都从单座建筑的配置读取 */
    private static App<RecordCodecBuilder.Mu<Plot>, Plot> definition(RecordCodecBuilder.Instance<Plot> fields) {
        var layer = StringRepresentable.fromEnum(Layer::values).fieldOf("layer").forGetter(Plot::layer);
        var lowest = Codec.INT.fieldOf("minimum").forGetter(Plot::minimum);
        var highest = Codec.INT.fieldOf("maximum").forGetter(Plot::maximum);
        var relief = Codec.intRange(0, 48).fieldOf("relief").forGetter(Plot::relief);
        var margin = Codec.intRange(0, 24).fieldOf("margin").forGetter(Plot::margin);
        return fields.group(layer, lowest, highest, relief, margin).apply(fields, Plot::new);
    }

    /** 只统计当前候选点的数据，多个区块同时生成时互不影响 */
    private static final class Elevations {
        private int low = Integer.MAX_VALUE;
        private int high = Integer.MIN_VALUE;
        private int sum;
        private int count;

        /** 每个位置只查一次高度，后面用总高度和点数求平均地坪 */
        private void include(int bed) {
            low = Math.min(low, bed);
            high = Math.max(high, bed);
            sum = sum + bed;
            count = count + 1;
        }
    }
}
