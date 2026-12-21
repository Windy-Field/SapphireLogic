package dev.sapphirelogic.content.converter;

import com.google.gson.JsonObject;
import dev.sapphirelogic.content.block.SapphireCodecBlocks;
import dev.sapphirelogic.tools.converter.ConverterModels;
import dev.sapphirelogic.tools.converter.SignalBits;

/** 顶部显示十六进制数，四侧指示灯与真实位权共用计算方法 */
public final class CodecModels extends ConverterModels {
    private static final String[] FACES = {"north", "east", "south", "west"};

    /** 与编译码器的登记处共用 ID */
    @Override
    public String id() {
        return SapphireCodecBlocks.ID;
    }

    /** 背包使用默认的零值译码外观 */
    @Override
    protected String modelName(boolean encoding, int value) {
        if (encoding) {
            return id() + "_encode_" + value;
        }
        if (value == 0) {
            return id();
        }
        return id() + "_decode_" + value;
    }

    /** 只替换变化的面，底部始终是红石触点 */
    @Override
    protected void textures(JsonObject faces, String prefix, boolean encoding, int value) {
        faces.addProperty("up", prefix + modelName(encoding, value));
        for (int turn = 0; turn < FACES.length; turn = turn + 1) {
            int weight = SignalBits.weight(turn);
            String side = prefix + "codec_port_" + weight;
            if (SignalBits.active(value, weight)) {
                side = side + "_on";
            }
            faces.addProperty(FACES[turn], side);
        }
    }
}
