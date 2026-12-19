package dev.sapphirelogic.tools.block;

import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.tag.TagCatalog;

import java.io.IOException;
import java.util.LinkedHashMap;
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
        data.clear(namespace + "/loot_table/blocks");
        for (BlockDefinition block : blocks) {
            tags.block("minecraft:mineable/pickaxe", block.id);
            String requiredTool = block.getPickaxe().tag;
            if (requiredTool != null) {
                tags.block(requiredTool, block.id);
            }
            if (block.dropsSelf()) {
                writeDrop(block.id, namespace + ":" + block.id);
            }
        }
    }

    /** 正常采集掉落方块自身，爆炸时沿用原版的掉落判定 */
    private void writeDrop(String name, String id) throws IOException {
        Map<String, String> entry = Map.of("type", "minecraft:item", "name", id);
        Map<String, Object> pool = new LinkedHashMap<>();
        pool.put("rolls", 1);
        pool.put("entries", List.of(entry));
        pool.put("condition", Map.of("type", "minecraft:survives_explosion"));
        Map<String, Object> table = Map.of("type", "minecraft:block", "pools", List.of(pool));
        data.writeDefault(namespace + "/loot_table/blocks/" + name + ".json", table);
    }
}
