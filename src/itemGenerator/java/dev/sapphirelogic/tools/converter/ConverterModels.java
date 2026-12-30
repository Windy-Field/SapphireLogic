package dev.sapphirelogic.tools.converter;

import com.google.gson.JsonObject;
import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.block.BlockModels;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/** 共用转换器的方向和模式，具体设备只定义哪些数值可以共用外观 */
public abstract class ConverterModels implements BlockModels {
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};

    /** 为当前模式和电平选择一张模型 */
    protected abstract String modelName(boolean encoding, int value);

    /** 填写每个面的贴图，名称以模组的方块贴图目录为起点 */
    protected abstract void textures(JsonObject faces, String prefix, boolean encoding, int value);

    /** 每个状态都能找到模型，同名模型只生成一次 */
    @Override
    public final void write(JsonFiles assets, String namespace) throws IOException {
        String prefix = namespace + ":block/";
        JsonObject variants = new JsonObject();
        Set<String> written = new HashSet<>();
        for (boolean encoding : new boolean[]{false, true}) {
            for (int value = 0; value <= SignalBits.MAX; value = value + 1) {
                String name = modelName(encoding, value);
                if (written.add(name)) {
                    JsonObject faces = new JsonObject();
                    textures(faces, prefix, encoding, value);
                    JsonObject model = new JsonObject();
                    model.addProperty("parent", prefix + id() + "_base");
                    model.add("textures", faces);
                    assets.writeDefault("models/block/" + name + ".json", model);
                }
                addDirections(variants, prefix + name, encoding, value);
            }
        }
        JsonObject states = new JsonObject();
        states.add("variants", variants);
        assets.writeDefault("blockstates/" + id() + ".json", states);
    }

    /** 让侧面数字、指示灯和顶面一起转动 */
    private void addDirections(JsonObject variants, String model, boolean encoding, int value) {
        for (int turn = 0; turn < DIRECTIONS.length; turn = turn + 1) {
            String key = "facing=" + DIRECTIONS[turn] + ",encoding=" + encoding + ",power=" + value;
            JsonObject reference = new JsonObject();
            reference.addProperty("model", model);
            reference.addProperty("y", turn * 90);
            variants.add(key, reference);
        }
    }
}
