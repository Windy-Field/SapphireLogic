package dev.sapphirelogic.tools.compat;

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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** 配方和接线共用模组自带的中英文名称，服务器不依赖玩家选择的语言 */
public final class ProtectedNames {
    private static final List<String> LANGUAGES = List.of("en_us", "zh_cn", "zh_tw");
    private static final List<String> REDSTONE = List.of("redstone", "红石", "紅石");
    private static final List<String> SAPPHIRE = List.of("sapphire", "bluecrystal", "蓝晶", "藍晶", "蓝宝石", "藍寶石");
    // 这两种器械的中文名带有红石，但注册名中没有 redstone
    private static final Set<String> REDSTONE_IDS = Set.of("minecraft:repeater", "minecraft:comparator");
    private static final Pattern SEPARATORS = Pattern.compile("[ _./-]");
    private static final Map<String, ProtectedNames> NAMES = new ConcurrentHashMap<>();
    private final Set<String> redstoneKeys = new HashSet<>();
    private final Set<String> sapphireKeys = new HashSet<>();

    /** 构建原版配方时也能使用这条规则，只检查冒号后面的名字 */
    public static boolean redstoneId(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        return REDSTONE_IDS.contains(id) || mentions(path, REDSTONE);
    }

    /** 接线只隔离红石专用器械，蓝晶设备仍然使用自己的端口 */
    public static boolean redstone(String id, String translationKey) {
        if (redstoneId(id)) {
            return true;
        }
        return translations(id).redstoneKeys.contains(translationKey);
    }

    /** 自动替换配方还要保护蓝晶专用物品和装配台 */
    public static boolean contains(String id, String translationKey) {
        String path = id.substring(id.indexOf(':') + 1);
        if (id.equals("sapphirelogic:assembly_bench") || mentions(path, SAPPHIRE)) {
            return true;
        }
        return redstone(id, translationKey) || translations(id).sapphireKeys.contains(translationKey);
    }

    /** 检查配方实际产物的名称，包括作者另行指定的显示名 */
    public static boolean mentionsMaterial(String text) {
        return mentions(text, REDSTONE) || mentions(text, SAPPHIRE);
    }

    /** 每个命名空间只读一次，客户端和本地服务器共用读完后的索引 */
    private static ProtectedNames translations(String id) {
        String namespace = id.substring(0, id.indexOf(':'));
        return NAMES.computeIfAbsent(namespace, ProtectedNames::new);
    }

    /** 查找模组自己提供的译名，保留不同语言对同一个器械的判断 */
    private ProtectedNames(String namespace) {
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
                JsonElement value = translations.get(key);
                if (!value.isJsonPrimitive()) {
                    continue;
                }
                String name = value.getAsString();
                if (mentions(name, REDSTONE)) {
                    redstoneKeys.add(key);
                }
                if (mentions(name, SAPPHIRE)) {
                    sapphireKeys.add(key);
                }
            }
        } catch (IOException | RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger("sapphirelogic").warn("无法检查物品名称 {}", file, error);
        }
    }

    /** 忽略大小写、空格及常用分隔符，例如 Red Stone 和 blue_crystal */
    private static boolean mentions(String text, List<String> keywords) {
        String name = SEPARATORS.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
        for (String keyword : keywords) {
            if (name.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
