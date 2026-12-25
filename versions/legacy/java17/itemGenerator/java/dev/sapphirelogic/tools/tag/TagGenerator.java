package dev.sapphirelogic.tools.tag;

import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/** 把物品和方块标签写成原版可以读取的数据包文件 */
public final class TagGenerator {
    private final JsonFiles data;

    /** 复用掉落表和配方的数据目录 */
    public TagGenerator(JsonFiles data) {
        this.data = data;
    }

    /** 每个标签只写一次，保留其他模组和原版已有的成员 */
    public void generate(TagCatalog tags) throws IOException {
        Map<String, Set<String>> entries = tags.entries();
        data.clearTags();
        for (String path : entries.keySet()) {
            Map<String, Object> tag = Map.of("replace", false, "values", entries.get(path));
            String oldPath = path.replace("/tags/item/", "/tags/items/");
            oldPath = oldPath.replace("/tags/block/", "/tags/blocks/");
            data.writeDefault(oldPath, tag);
        }
    }
}
