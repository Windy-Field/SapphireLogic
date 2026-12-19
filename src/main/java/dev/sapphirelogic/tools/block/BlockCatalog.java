package dev.sapphirelogic.tools.block;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/** 【可复用】汇总方块模块，同时检查背包里的方块物品 */
public final class BlockCatalog {
    private final Map<String, BlockDefinition> blocks = new LinkedHashMap<>();

    /** 每个模块都向同一份清单添加方块，游戏和资源生成器使用相同顺序 */
    public static BlockCatalog load() {
        BlockCatalog catalog = new BlockCatalog();
        ClassLoader loader = BlockModule.class.getClassLoader();
        for (BlockModule module : ServiceLoader.load(BlockModule.class, loader)) {
            module.define(catalog);
        }
        return catalog;
    }

    /** 根据贴图和两种语言的名称创建方块，返回可以继续修改的方块设置 */
    public BlockDefinition add(String path, String chinese, String english) {
        BlockDefinition block = new BlockDefinition(path, chinese, english);
        if (blocks.containsKey(block.id)) {
            throw new IllegalArgumentException("方块 ID 重复，请检查 content/block 中的模块：" + block.id);
        }
        blocks.put(block.id, block);
        return block;
    }

    /** 检查方块物品的属性组合，返回按登记顺序排列的方块 */
    public List<BlockDefinition> getAll() {
        for (BlockDefinition block : blocks.values()) {
            block.item.validate();
        }
        return List.copyOf(blocks.values());
    }
}
