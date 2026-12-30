package dev.sapphirelogic.resonance.tools;

import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.resonance.tools.content.ValleyModule;
import dev.sapphirelogic.resonance.tools.content.ValleyMaterials;
import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.tools.JsonFiles;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeItems;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.recipe.RecipeGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** 构建时读取各模块声明，让物品名称、产物和解锁条件不必在资源脚本里重写 */
public final class ValleyGenerator {
    /** 第一参数为手写内容目录，第二参数为本次构建输出目录 */
    public static void main(String[] args) throws IOException {
        Path source = Path.of(args[0]);
        Path output = Path.of(args[1]);
        var modules = ValleyModule.load();
        BlockCatalog catalog = new BlockCatalog();
        for (ValleyModule module : modules) {
            module.define(catalog);
        }

        Map<String, Map<String, String>> names = new LinkedHashMap<>();
        Map<String, Map<String, String>> descriptions = new LinkedHashMap<>();
        for (BlockDefinition definition : catalog.getAll()) {
            var item = definition.item;
            addDescriptions(item, descriptions);
            names.put(item.id, Map.of("zh_cn", item.chinese, "en_us", item.english));
        }
        JsonFiles files = new JsonFiles(source, output);
        files.write("blocks.json", names);
        Map<String, Map<String, String>> categories = new LinkedHashMap<>();
        for (ValleyModule module : modules) {
            if (module instanceof ProcessingModule machine) {
                categories.put(machine.id, names.get(machine.id));
            }
        }
        files.write("processors.json", categories);

        Map<String, Map<String, String>> materials = new LinkedHashMap<>();
        var items = new LinkedHashSet<>(names.keySet());
        var products = ValleyMaterials.collect();
        for (var item : products.getAll()) {
            if (!items.add(item.id)) {
                throw new IllegalArgumentException("材料与方块重名 " + item.id);
            }
            addDescriptions(item, descriptions);
            materials.put(item.id, Map.of("zh_cn", item.chinese, "en_us", item.english));
        }
        files.write("items.json", materials);
        files.write("lore.json", descriptions);
        RecipeItems ingredients = new RecipeItems(ValleyModule.NAMESPACE, items, names.keySet());
        RecipeBook recipes = new RecipeBook(ingredients);
        for (ValleyModule module : modules) {
            module.define(recipes);
        }
        for (ValleyMaterials module : ValleyMaterials.modules()) {
            if (module instanceof RecipeModule provider) {
                provider.define(recipes);
            }
        }
        JsonFiles data = new JsonFiles(source, output.resolve("data"));
        RecipeGenerator generator = new RecipeGenerator(ValleyModule.NAMESPACE, data);
        generator.generate(recipes.getAll());
    }

    /** 与本体物品工厂使用同一翻译键，方块和普通材料共用说明生成规则 */
    private static void addDescriptions(ItemDefinition item, Map<String, Map<String, String>> descriptions) {
        for (ItemDefinition.LoreLine line : item.getLore()) {
            String key = line.translationKey(SapphireLogic.MOD_ID);
            descriptions.put(key, Map.of("zh_cn", line.chinese, "en_us", line.english));
        }
    }
}
