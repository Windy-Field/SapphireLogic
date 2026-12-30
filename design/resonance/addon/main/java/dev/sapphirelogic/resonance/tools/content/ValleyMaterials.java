package dev.sapphirelogic.resonance.tools.content;

import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemModule;
import net.minecraft.world.item.Item;

import java.util.ServiceLoader;

/** 加工产物使用独立索引和本体的物品校验，不会混入未安装谐振界的实例 */
public interface ValleyMaterials extends ItemModule {
    /** 默认为原版普通物品，需要电量条等自定义行为的模块可以覆盖工厂方法 */
    default Item create(Item.Properties properties) {
        return new Item(properties);
    }

    /** 构建工具和游戏加载同一份模块清单，保持配方与物品注册一致 */
    static ServiceLoader<ValleyMaterials> modules() {
        var loader = ValleyMaterials.class.getClassLoader();
        return ServiceLoader.load(ValleyMaterials.class, loader);
    }

    /** 汇总所有只有物品形态的材料 */
    static ItemCatalog collect() {
        var catalog = new ItemCatalog();
        for (ValleyMaterials module : modules()) {
            module.define(catalog);
        }
        return catalog;
    }
}
