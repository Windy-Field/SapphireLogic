package dev.sapphirelogic.content.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.block.BlockModels;
import dev.sapphirelogic.tools.signal.DelayLine;

import java.io.IOException;
import java.util.List;

/** 铜底板和数字窗各画一次，档位与亮灭互不影响 */
public final class DelayModels implements BlockModels {
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};
    // 图集为 64 像素见方，模型使用 0 到 16 的贴图坐标
    private static final int COLUMNS = 4;
    private static final int WIDTH = 4;
    private static final int HEIGHT = 3;

    /** 生成器和实际方块使用同一注册名 */
    @Override
    public String id() {
        return SapphireDelayBlocks.ID;
    }

    /** 亮灭只换前端触点，二十个档位从同一张图集取数 */
    @Override
    public void write(JsonFiles assets, String namespace) throws IOException {
        String prefix = namespace + ":block/" + id();
        JsonArray parts = new JsonArray();
        addTurns(parts, "powered", "false", prefix);
        addTurns(parts, "powered", "true", prefix + "_on");
        for (int delay = DelayLine.MIN; delay <= DelayLine.MAX; delay = delay + 1) {
            String name = id() + "/mark_" + delay;
            JsonObject mark = window(prefix, delay - DelayLine.MIN);
            assets.writeDefault("models/block/" + name + ".json", mark);
            addTurns(parts, "delay", Integer.toString(delay), namespace + ":block/" + name);
        }
        JsonObject states = new JsonObject();
        states.add("multipart", parts);
        assets.writeDefault("blockstates/" + id() + ".json", states);
    }

    /** 转动器件时，蓝色输出端和数字的上边始终朝向同一侧 */
    private void addTurns(JsonArray parts, String property, String value, String model) {
        for (int turn = 0; turn < DIRECTIONS.length; turn = turn + 1) {
            JsonObject when = new JsonObject();
            when.addProperty("facing", DIRECTIONS[turn]);
            when.addProperty(property, value);
            JsonObject apply = new JsonObject();
            apply.addProperty("model", model);
            apply.addProperty("y", turn * 90);
            JsonObject part = new JsonObject();
            part.add("when", when);
            part.add("apply", apply);
            parts.add(part);
        }
    }

    /** 数字窗略高于凹槽，避免与底板重叠闪烁 */
    private JsonObject window(String prefix, int index) {
        int left = index % COLUMNS * WIDTH;
        int top = index / COLUMNS * HEIGHT;
        JsonObject up = new JsonObject();
        up.add("uv", numbers(List.of(left, top, left + WIDTH, top + HEIGHT)));
        up.addProperty("texture", "#marks");
        JsonObject faces = new JsonObject();
        faces.add("up", up);
        JsonObject pane = new JsonObject();
        pane.add("from", numbers(List.of(4, 2, 5)));
        pane.add("to", numbers(List.of(12, 2.0625, 11)));
        pane.add("faces", faces);
        JsonArray elements = new JsonArray();
        elements.add(pane);
        JsonObject textures = new JsonObject();
        textures.addProperty("marks", prefix + "_marks");
        textures.addProperty("particle", prefix);
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    /** 保留坐标中的小数，避免换算时把数字窗压回底板 */
    private JsonArray numbers(List<Number> values) {
        JsonArray result = new JsonArray();
        for (Number value : values) {
            result.add(value);
        }
        return result;
    }
}
