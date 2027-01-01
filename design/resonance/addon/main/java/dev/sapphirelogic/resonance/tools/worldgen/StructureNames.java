package dev.sapphirelogic.resonance.tools.worldgen;

import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.event.registry.DynamicRegistryView;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.Structure;

/** 让旧区块保存的建筑起点和跨区块引用指向同一座新注册的建筑 */
public final class StructureNames implements RegistryEntryAddedCallback<Structure> {
    private static final String NAMESPACE = "sapphirelogic";
    private static final String OLD_FOLDER = "ruins/";
    private final Registry<Structure> buildings;

    /** 各存档使用自己的动态注册表，不能把第一个世界的别名沿用到另一个世界 */
    private StructureNames(Registry<Structure> buildings) {
        this.buildings = buildings;
    }

    /** 在读取世界数据包之前安装监听器 */
    public static void register() {
        DynamicRegistrySetupCallback.EVENT.register(StructureNames::listen);
    }

    /** 只监听包含建筑注册表的加载阶段 */
    private static void listen(DynamicRegistryView view) {
        var registry = view.getOptional(Registries.STRUCTURE);
        if (registry.isPresent()) {
            view.registerEntryAdded(Registries.STRUCTURE, new StructureNames(registry.get()));
        }
    }

    /** 注册旧名作为查询别名，定位补全和随机选址仍然只有一份建筑 */
    @Override
    public void onEntryAdded(int index, Identifier id, Structure structure) {
        if (id.getNamespace().equals(NAMESPACE) && structure instanceof Landmark) {
            Identifier old = Identifier.fromNamespaceAndPath(NAMESPACE, OLD_FOLDER + id.getPath());
            if (!buildings.containsKey(old)) {
                buildings.addAlias(old, id);
            }
        }
    }

    /** 早期拼图把模板路径单独写进区块，它不经过建筑注册表 */
    public static Identifier currentTemplate(Identifier saved) {
        if (!saved.getNamespace().equals(NAMESPACE)) {
            return saved;
        }
        String path = saved.getPath();
        if (path.startsWith(OLD_FOLDER)) {
            return Identifier.fromNamespaceAndPath(NAMESPACE, path.substring(OLD_FOLDER.length()));
        }
        if (path.startsWith("grove/")) {
            return Identifier.fromNamespaceAndPath(NAMESPACE, path.substring("grove/".length()));
        }
        if (path.equals("examples/waterworks") || path.equals("resonance/return_altar")) {
            return Identifier.fromNamespaceAndPath(NAMESPACE, path.substring(path.indexOf('/') + 1));
        }
        return saved;
    }
}
