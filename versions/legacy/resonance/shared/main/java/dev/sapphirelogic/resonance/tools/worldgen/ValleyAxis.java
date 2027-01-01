package dev.sapphirelogic.resonance.tools.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** 在旧版噪声路由中补齐水平坐标和到回声谷中心的距离，农田与河道能按原位置衔接 */
public enum ValleyAxis implements DensityFunction.SimpleFunction {
    EAST("east"), SOUTH("south"), RADIUS("radius");

    private static final int LIMIT = 128;
    private final String name;
    private final KeyDispatchDataCodec<ValleyAxis> codec;

    /** 三种采样都只用坐标，世界种子仍由原版的噪声函数处理 */
    ValleyAxis(String name) {
        this.name = name;
        codec = KeyDispatchDataCodec.of(MapCodec.unit(this));
    }

    /** 数据包解析前登记三个采样名称 */
    public static void register() {
        for (ValleyAxis axis : values()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sapphirelogic_resonance", axis.name);
            Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, id, axis.codec.codec());
        }
    }

    /** 河道和农田使用受限坐标，山脊过渡需要到中心的真实距离 */
    @Override
    public double compute(FunctionContext context) {
        if (this == EAST) {
            return Math.max(-LIMIT, Math.min(LIMIT, context.blockX()));
        }
        if (this == SOUTH) {
            return Math.max(-LIMIT, Math.min(LIMIT, context.blockZ()));
        }
        return Math.hypot(context.blockX(), context.blockZ());
    }

    /** 距离不会为负，两个水平坐标则以原点为中心 */
    @Override
    public double minValue() {
        if (this == RADIUS) {
            return 0;
        }
        return -LIMIT;
    }

    /** 最远角落也不超过原版世界边长 */
    @Override
    public double maxValue() {
        if (this == RADIUS) {
            return 60000000;
        }
        return LIMIT;
    }

    /** 读写时复用对应采样的注册项 */
    @Override
    public KeyDispatchDataCodec<ValleyAxis> codec() {
        return codec;
    }
}
