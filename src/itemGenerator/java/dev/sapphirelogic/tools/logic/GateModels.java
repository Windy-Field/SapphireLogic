package dev.sapphirelogic.tools.logic;

import com.google.gson.JsonObject;
import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** 根据输入数量选底板，生成每种门的四个朝向和两种通电状态 */
public final class GateModels {
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};
    private final Map<String, GatePlan> gates = new HashMap<>();
    private final JsonFiles assets;
    private final String prefix;

    /** 使用与装配台相同的索引，不需要为每个门维护八条模型引用 */
    public GateModels(JsonFiles assets, String namespace) {
        this.assets = assets;
        prefix = namespace + ":block/";
        for (GatePlan gate : GateModule.plans()) {
            gates.put(gate.result, gate);
        }
    }

    /** 帮助生成器识别需要电路符号和方向模型的方块 */
    public boolean contains(String id) {
        return gates.containsKey(id);
    }

    /** 为已登记的门写入模型和状态文件 */
    public void write(String id) throws IOException {
        GatePlan gate = gates.get(id);
        String base = "gate_double";
        if (gate.logic.inputCount() == 1) {
            base = "gate_single";
        }
        writeModel(id, base, "surface", id);
        writeModel(id + "_on", id, "output", "contact_on");
        JsonObject variants = new JsonObject();
        addDirections(variants, id, false);
        addDirections(variants, id + "_on", true);
        JsonObject state = new JsonObject();
        state.add("variants", variants);
        assets.writeDefault("blockstates/" + id + ".json", state);
    }

    /** 熄灭模型替换底板顶面，亮起模型只替换输出触点 */
    private void writeModel(String id, String parent, String layer, String texture) throws IOException {
        JsonObject textures = new JsonObject();
        textures.addProperty(layer, prefix + texture);
        JsonObject model = new JsonObject();
        model.addProperty("parent", prefix + parent);
        model.add("textures", textures);
        assets.writeDefault("models/block/" + id + ".json", model);
    }

    /** 原始贴图朝北，每转九十度换一个方向 */
    private void addDirections(JsonObject variants, String id, boolean powered) {
        for (int index = 0; index < DIRECTIONS.length; index = index + 1) {
            JsonObject model = new JsonObject();
            model.addProperty("model", prefix + id);
            model.addProperty("y", index * 90);
            String state = "facing=" + DIRECTIONS[index] + ",powered=" + powered;
            variants.add(state, model);
        }
    }
}
