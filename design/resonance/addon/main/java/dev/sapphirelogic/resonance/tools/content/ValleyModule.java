package dev.sapphirelogic.resonance.tools.content;

import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.recipe.RecipeModule;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** 一个附加内容模块同时声明方块和配方，单独的服务索引让本体仍能独立运行 */
public interface ValleyModule extends BlockModule, RecipeModule {
    String NAMESPACE = "sapphirelogic_resonance";

    /** 机器可以在所有方块就绪后登记方块实体，普通植物无需额外注册 */
    default void bind() {
    }

    /** 构建和游戏都读取同一份清单，新增模块只需要放在附加模组的 content 包下 */
    static List<ValleyModule> load() {
        List<ValleyModule> modules = new ArrayList<>();
        var loader = ValleyModule.class.getClassLoader();
        for (ValleyModule module : ServiceLoader.load(ValleyModule.class, loader)) {
            modules.add(module);
        }
        return List.copyOf(modules);
    }
}
