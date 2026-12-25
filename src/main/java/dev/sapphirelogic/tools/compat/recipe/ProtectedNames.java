package dev.sapphirelogic.tools.compat.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** 使用产物注册名和模组自带的中英文翻译判断用途，不依赖玩家选择的语言 */
final class ProtectedNames {
    private static final List<String> LANGUAGES = List.of("en_us", "zh_cn", "zh_tw");
    private static final List<String> KEYWORDS = List.of(
            "redstone", "sapphire", "bluecrystal", "蓝晶", "藍晶", "蓝宝石", "藍寶石", "红石", "紅石"
    );
    private static final Set<String> SPECIAL = Set.of(
            "minecraft:repeater", "minecraft:comparator", "sapphirelogic:assembly_bench"
    );
    private final Set<String> scanned = new HashSet<>();
    private final Set<String> protectedKeys = new HashSet<>();

    /** 只看冒号后的物品名，避免把名字含 redstone 的整个模组误判为专属元件 */
    boolean contains(String id, String translationKey) {
        int split = id.indexOf(':');
        if (SPECIAL.contains(id) || mentionsMaterial(id.substring(split + 1))) {
            return true;
        }
        String namespace = id.substring(0, split);
        if (scanned.add(namespace)) {
            readNames(namespace);
        }
        return protectedKeys.contains(translationKey);
    }

    /** 忽略大小写、空格及常用分隔符，例如 Red Stone 和 blue_crystal */
    static boolean mentionsMaterial(String text) {
        String name = text.toLowerCase(Locale.ROOT).replaceAll("[ _./-]", "");
        for (String keyword : KEYWORDS) {
            if (name.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /** 只在第一次遇到某个命名空间的相关配方时扫描语言文件 */
    private void readNames(String namespace) {
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            for (String language : LANGUAGES) {
                Optional<Path> file = mod.findPath("assets/" + namespace + "/lang/" + language + ".json");
                if (file.isPresent()) {
                    readLanguage(file.get());
                }
            }
        }
    }

    /** 某个模组的翻译文件损坏时，其余模组仍能正常工作 */
    private void readLanguage(Path file) {
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject translations = JsonParser.parseReader(reader).getAsJsonObject();
            for (String key : translations.keySet()) {
                JsonElement name = translations.get(key);
                if (name.isJsonPrimitive() && mentionsMaterial(name.getAsString())) {
                    protectedKeys.add(key);
                }
            }
        } catch (IOException | RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger("sapphirelogic").warn("无法检查物品名称 {}", file, error);
        }
    }
}
