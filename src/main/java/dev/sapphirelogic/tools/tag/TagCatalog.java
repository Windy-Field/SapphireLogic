package dev.sapphirelogic.tools.tag;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;

/** 将多个模块的标签成员合并去重，分别核对物品和方块的注册名 */
public final class TagCatalog {
    private final String namespace;
    private final Set<String> items;
    private final Set<String> blocks;
    private final Map<String, String> translations = new LinkedHashMap<>();
    private final Map<String, Set<String>> members = new LinkedHashMap<>();

    /** 物品名单包含方块物品，方块名单只包含可以放置的方块 */
    public TagCatalog(String namespace, Set<String> items, Set<String> blocks) {
        this.namespace = namespace;
        this.items = Set.copyOf(items);
        this.blocks = Set.copyOf(blocks);
    }

    /** 为背包里的物品添加标签，配方可以通过它查找材料 */
    public void item(String tag, String name) {
        add("item", tag, name, items);
    }

    /** 为放置后的方块添加标签，挖掘和世界检测会用到它 */
    public void block(String tag, String name) {
        add("block", tag, name, blocks);
    }

    /** 已独立注册的方块保留完整注册名，本命名空间仍需通过本地清单的检查 */
    public void registeredBlock(String tag, String id) {
        validate(id);
        String prefix = namespace + ":";
        if (id.startsWith(prefix)) {
            block(tag, id.substring(prefix.length()));
            return;
        }
        store("block", tag, id);
    }

    /** 细分类沿用宝石的中英文名称，总分类交给 Fabric 提供翻译 */
    public void gem(String material, String name) {
        String specific = "c:gems/" + material;
        item("c:gems", name);
        item(specific, name);
        useName("item", specific, "item." + namespace + "." + name);
    }

    /** 将某种材料的储存块加入通用分类和对应材料的细分类 */
    public void storageBlock(String material, String name) {
        String group = "c:storage_blocks";
        String specific = group + "/" + material;
        addBlockAndItem(group, name);
        addBlockAndItem(specific, name);
        String blockName = "block." + namespace + "." + name;
        useName("item", specific, blockName);
        useName("block", specific, blockName);
    }

    /** 两种石质共用通用矿石分类，专属标签供本模组的烧炼配方使用 */
    public void orePair(String material, String stoneOre, String deepOre) {
        String common = "c:ores/" + material;
        String local = namespace + ":" + material + "_ores";
        for (String name : List.of(stoneOre, deepOre)) {
            addBlockAndItem("c:ores", name);
            addBlockAndItem(common, name);
            addBlockAndItem(local, name);
        }
        addBlockAndItem("c:ores_in_ground/stone", stoneOre);
        addBlockAndItem("c:ores_in_ground/deepslate", deepOre);

        // 配方查看器展示一组矿石时，沿用普通矿石的本地化名称
        String title = "block." + namespace + "." + stoneOre;
        for (String tag : List.of(common, local)) {
            useName("item", tag, title);
            useName("block", tag, title);
        }
    }

    /** 同一个分类同时用于世界里的方块和背包里的方块物品 */
    public void addBlockAndItem(String tag, String name) {
        block(tag, name);
        item(tag, name);
    }

    /** 返回标签翻译键与原物品或方块翻译键的对应关系 */
    public Map<String, String> translations() {
        return new LinkedHashMap<>(translations);
    }

    /** 构建时让每个内容模块补充同一份名单 */
    public void loadModules() {
        ClassLoader loader = TagModule.class.getClassLoader();
        for (TagModule module : ServiceLoader.load(TagModule.class, loader)) {
            module.define(this);
        }
    }

    /** 返回按数据包文件路径分组的成员副本，写出文件时不会修改原名单 */
    public Map<String, Set<String>> entries() {
        Map<String, Set<String>> result = new LinkedHashMap<>();
        for (String path : members.keySet()) {
            result.put(path, new LinkedHashSet<>(members.get(path)));
        }
        return result;
    }

    /** 标签必须写完整命名空间，禁止空目录和跳到上层目录的路径 */
    public static void validate(String tag) {
        if (!tag.matches("[a-z0-9_-][a-z0-9_.-]*:[a-z0-9_-][a-z0-9_.-]*(/[a-z0-9_-][a-z0-9_.-]*)*")) {
            throw new IllegalArgumentException("标签格式错误，示例 c:gems/sapphire，实际收到 " + tag);
        }
    }

    /** 标签名中的冒号和路径分隔符在语言文件里都要写成点 */
    private void useName(String type, String tag, String translationKey) {
        String path = tag.replace(':', '.').replace('/', '.');
        String key = "tag." + type + "." + path;
        translations.putIfAbsent(key, translationKey);
    }

    /** 将本模组的注册名补全成完整 ID，只允许登记清单中已有的内容 */
    private void add(String type, String tag, String name, Set<String> known) {
        if (!known.contains(name)) {
            throw new IllegalArgumentException(tag + " 引用了未登记的 " + type + " 名称 " + name);
        }
        store(type, tag, namespace + ":" + name);
    }

    /** 同一个标签的成员只写入一次，构建时再决定版本对应的目录 */
    private void store(String type, String tag, String id) {
        validate(tag);
        String[] parts = tag.split(":");
        String path = parts[0] + "/tags/" + type + "/" + parts[1] + ".json";
        if (!members.containsKey(path)) {
            members.put(path, new LinkedHashSet<>());
        }
        members.get(path).add(id);
    }
}
