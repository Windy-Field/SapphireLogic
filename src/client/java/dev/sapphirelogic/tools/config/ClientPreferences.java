package dev.sapphirelogic.tools.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;

/** 读取客户端偏好，配置页只编辑副本，保存成功后才更新游戏中的提示 */
public final class ClientPreferences {
    private static final Logger LOGGER = LoggerFactory.getLogger("sapphirelogic");
    private final Path file;
    private final List<TooltipFeature> features;
    private JsonObject saved = new JsonObject();
    private boolean unreadable;

    /** 从指定文件读取设置，未安装过模组时使用各个选项的默认值 */
    public ClientPreferences(Path file) {
        this.file = file;
        this.features = discover();
        if (Files.exists(file)) {
            try {
                String text = Files.readString(file);
                saved = JsonParser.parseString(text).getAsJsonObject();
            } catch (IOException | RuntimeException error) {
                unreadable = true;
                LOGGER.warn("无法读取客户端配置，暂用默认值，保存时将备份原文件", error);
            }
        }
    }

    /** 返回配置页和游戏提示共用的功能列表 */
    public List<TooltipFeature> features() {
        return features;
    }

    /** 根据已保存的设置决定游戏中是否显示该提示 */
    public boolean enabled(TooltipFeature feature) {
        JsonElement value = saved.get(feature.key());
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
            return value.getAsBoolean();
        }
        return feature.defaultEnabled();
    }

    /** 返回独立草稿，保留暂时未安装的扩展选项 */
    public JsonObject draft() {
        JsonObject copy = saved.deepCopy();
        for (TooltipFeature feature : features) {
            copy.addProperty(feature.key(), enabled(feature));
        }
        return copy;
    }

    /** 将草稿写入临时文件再替换旧文件，写入失败时保留原来的设置 */
    public void save(JsonObject draft) throws IOException {
        Files.createDirectories(file.getParent());
        if (unreadable && Files.exists(file)) {
            Path backup = Files.createTempFile(file.getParent(), "sapphirelogic-unreadable-", ".bak");
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        }
        GsonBuilder builder = new GsonBuilder();
        builder.setPrettyPrinting();
        Gson json = builder.create();
        Path temporary = Files.createTempFile(file.getParent(), "sapphirelogic-", ".tmp");
        try {
            Files.writeString(temporary, json.toJson(draft) + "\n");
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        saved = draft.deepCopy();
        unreadable = false;
    }

    /** 通过构建索引发现新功能，防止不同开关写入同一个键 */
    private static List<TooltipFeature> discover() {
        List<TooltipFeature> options = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        ClassLoader loader = TooltipFeature.class.getClassLoader();
        for (TooltipFeature feature : ServiceLoader.load(TooltipFeature.class, loader)) {
            if (!keys.add(feature.key())) {
                throw new IllegalArgumentException("重复的客户端选项 " + feature.key());
            }
            options.add(feature);
        }
        return List.copyOf(options);
    }
}
