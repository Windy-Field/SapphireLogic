package dev.sapphirelogic.resonance.tools.content;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.ModBlocks;
import dev.sapphirelogic.resonance.tools.creature.SpawnEggs;
import dev.sapphirelogic.tools.item.CreativeCategory;
import dev.sapphirelogic.tools.item.CreativeTabOrder;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.item.ItemPropertyFactory;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

/** 组合版把机器、材料和植物追加到各自的模组栏 */
public final class ValleyBlocks implements ModInitializer {
    private final CreativeTabOrder tabs = new CreativeTabOrder();

    /** 先验证所有模块，再用本体的注册流程一次注册世界方块和背包物品 */
    @Override
    public void onInitialize() {
        for (ValleyMaterials materials : ValleyMaterials.modules()) {
            register(materials);
        }
        var modules = ValleyModule.load();
        BlockCatalog catalog = new BlockCatalog();
        for (ValleyModule module : modules) {
            module.define(catalog);
        }
        for (BlockDefinition block : catalog.getAll()) {
            Item item = ModBlocks.register(id(block.id), block);
            tabs.add(block.item, item);
        }
        for (ValleyModule module : modules) {
            module.bind();
        }
        for (CreativeCategory category : CreativeCategory.values()) {
            Identifier tabId = Identifier.fromNamespaceAndPath("sapphirelogic", category.path);
            ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, tabId);
            TabSection section = new TabSection(category);
            CreativeModeTabEvents.modifyOutputEvent(key).register(section::append);
        }
    }

    /** 每组材料各自提供物品行为，通用的属性、注册和排序只处理一次 */
    private void register(ValleyMaterials module) {
        var materials = new ItemCatalog();
        module.define(materials);
        for (var definition : materials.getAll()) {
            var key = ResourceKey.create(Registries.ITEM, id(definition.id));
            var properties = ItemPropertyFactory.create(definition);
            properties.setId(key);
            var item = Registry.register(BuiltInRegistries.ITEM, key, module.create(properties));
            tabs.add(definition, item);
        }
    }

    /** 与本体中同名的素材使用独立命名空间 */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ValleyModule.NAMESPACE, path);
    }

    /** 每个回调只接收一个模组栏，原版栏目不会运行这段逻辑 */
    private final class TabSection {
        private final CreativeCategory category;

        /** 保存此次注册的目标栏 */
        private TabSection(CreativeCategory category) {
            this.category = category;
        }

        /** 先列出方块和材料，最后集中展示刷怪蛋 */
        private void append(FabricCreativeModeTabOutput output) {
            for (Item item : tabs.ordered(category)) {
                output.accept(item);
            }
            if (category == CreativeCategory.NATURE) {
                SpawnEggs.append(output);
            }
        }
    }
}
