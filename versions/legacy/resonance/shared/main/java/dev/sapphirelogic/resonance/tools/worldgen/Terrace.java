package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** 将原地形向下取整到指定高度，用于雪白石脊和河谷边缘的分层岩壁 */
public final class Terrace implements DensityFunction {
    public static final KeyDispatchDataCodec<Terrace> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.mapCodec(Terrace::fields));
    private final DensityFunction input;
    private final int height;

    /** 台阶高度由地形配置指定 */
    public Terrace(DensityFunction input, int height) {
        this.input = input;
        this.height = height;
    }

    /** 单个方块列的高度 */
    @Override
    public double compute(FunctionContext context) {
        return roundDown(input.compute(context));
    }

    /** 原版会按区块批量计算密度 */
    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        input.fillArray(values, provider);
        for (int index = 0; index < values.length; index = index + 1) {
            values[index] = roundDown(values[index]);
        }
    }

    /** 创建世界时让原版替换内部的种子和噪声采样器 */
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new Terrace(input.mapAll(visitor), height));
    }

    /** 取整后的下界 */
    @Override
    public double minValue() {
        return roundDown(input.minValue());
    }

    /** 取整后的上界 */
    @Override
    public double maxValue() {
        return roundDown(input.maxValue());
    }

    /** 将配置恢复成嵌套采样器和台阶高度 */
    private static com.mojang.datafixers.kinds.App<RecordCodecBuilder.Mu<Terrace>, Terrace> fields(
            RecordCodecBuilder.Instance<Terrace> fields) {
        var value = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(Terrace::source);
        var steps = Codec.intRange(1, 64).fieldOf("multiple").forGetter(Terrace::height);
        return fields.group(value, steps).apply(fields, Terrace::new);
    }

    /** 返回已登记的配置格式 */
    @Override
    public KeyDispatchDataCodec<Terrace> codec() {
        return CODEC;
    }

    /** 保存取整前的地形 */
    private DensityFunction source() {
        return input;
    }

    /** 保存台阶高差 */
    private int height() {
        return height;
    }

    /** 负数也向下取整，与原模板的谷底高度一致 */
    private double roundDown(double value) {
        return Math.floor(value / height) * height;
    }
}
