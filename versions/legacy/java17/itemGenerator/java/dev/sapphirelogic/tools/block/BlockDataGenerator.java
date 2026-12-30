package dev.sapphirelogic.tools.block;

import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.ore.GemOreModule;
import dev.sapphirelogic.tools.ore.OreFeatures;
import dev.sapphirelogic.tools.ore.OreLoot;
import dev.sapphirelogic.tools.tag.TagCatalog;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.ServiceLoader;
import java.util.List;
import java.util.Map;

/** 为普通方块生成掉落表和挖掘标签 */
public final class BlockDataGenerator {
    private final String namespace;
    private final JsonFiles data;

    /** 使用模组 ID 和数据目录，保证掉落物名称与注册表一致 */
    public BlockDataGenerator(String namespace, JsonFiles data) {
        this.namespace = namespace;
        this.data = data;
    }

    /** 掉落表单独写入，挖掘标签与其他模块的标签统一合并 */
    public void generate(List<BlockDefinition> blocks, TagCatalog tags) throws IOException {
        data.clear(namespace + "/loot_tables/blocks");
        Map<String, String> gems = generateOres();
        for (BlockDefinition block : blocks) {
            tags.block("minecraft:mineable/pickaxe", block.id);
            String requiredTool = block.getPickaxe().tag;
            if (requiredTool != null) {
                tags.block(requiredTool, block.id);
            }
            if (block.dropsSelf()) {
                writeDrop(block.id, gems.get(block.id));
            }
        }
    }

    /** 生成已登记的矿脉，返回矿石与对应宝石的关系 */
    private Map<String, String> generateOres() throws IOException {
        data.clear(namespace + "/worldgen/configured_feature");
        data.clear(namespace + "/worldgen/placed_feature");
        Map<String, String> gems = new HashMap<>();
        OreFeatures features = new OreFeatures(data, namespace);
        for (GemOreModule ore : ServiceLoader.load(GemOreModule.class)) {
            features.generate(ore);
            gems.put(ore.stoneOre, ore.material);
            gems.put(ore.deepOre, ore.material);
        }
        return gems;
    }

    /** 自定义掉落仍允许数据包覆盖，未配置的方块照常掉落自身 */
    private void writeDrop(String name, String gem) throws IOException {
        String id = namespace + ":" + name;
        String path = namespace + "/loot_tables/blocks/" + name + ".json";
        if (gem != null) {
            data.writeDefault(path, OreLoot.table(id, namespace + ":" + gem));
            return;
        }
        Map<String, String> entry = Map.of("type", "minecraft:item", "name", id);
        Map<String, Object> pool = new LinkedHashMap<>();
        pool.put("rolls", 1);
        pool.put("entries", List.of(entry));
        pool.put("conditions", List.of(Map.of("condition", "minecraft:survives_explosion")));
        Map<String, Object> table = Map.of("type", "minecraft:block", "pools", List.of(pool));
        data.writeDefault(path, table);
    }
}
