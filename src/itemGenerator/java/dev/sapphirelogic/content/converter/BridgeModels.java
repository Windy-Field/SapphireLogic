package dev.sapphirelogic.content.converter;

import com.google.gson.JsonObject;
import dev.sapphirelogic.content.block.SignalBridgeBlocks;
import dev.sapphirelogic.tools.converter.ConverterModels;

/** 只区分方向和开关状态，所有非零强度使用相同的亮起外观 */
public final class BridgeModels extends ConverterModels {
    /** 对应单比特薄板 */
    @Override
    public String id() {
        return SignalBridgeBlocks.ID;
    }

    /** 换向翻转箭头，通电点亮两端 */
    @Override
    protected String modelName(boolean encoding, int value) {
        String name = id();
        if (encoding) {
            name = name + "_encode";
        }
        if (value > 0) {
            name = name + "_on";
        }
        return name;
    }

    /** 两个端口都按同一个实际电平显示 */
    @Override
    protected void textures(JsonObject faces, String prefix, boolean encoding, int value) {
        String suffix = "_off";
        if (value > 0) {
            suffix = "_on";
        }
        faces.addProperty("surface", prefix + modelName(encoding, value));
        faces.addProperty("input", prefix + "bridge_red" + suffix);
        faces.addProperty("output", prefix + "contact" + suffix);
    }
}
