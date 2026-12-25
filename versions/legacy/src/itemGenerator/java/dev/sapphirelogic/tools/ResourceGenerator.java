package dev.sapphirelogic.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.logic.GateModels;
import dev.sapphirelogic.tools.item.ItemCatalog;
import dev.sapphirelogic.tools.recipe.RecipeCatalog;
import dev.sapphirelogic.tools.block.BlockDataGenerator;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.recipe.CircuitRecipes;
import dev.sapphirelogic.tools.recipe.RecipeGenerator;
import dev.sapphirelogic.tools.recipe.RecipeBook;
import dev.sapphirelogic.tools.recipe.RecipeItems;
import dev.sapphirelogic.tools.recipe.StorageRecipes;
import dev.sapphirelogic.tools.tag.TagCatalog;
import dev.sapphirelogic.tools.tag.TagGenerator;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import dev.sapphirelogic.tools.converter.ConverterModels;
import java.util.HashMap;
import java.util.ServiceLoader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 构建时同时读取物品和方块清单，将它们合并到同一对语言文件中 */
public final class ResourceGenerator {
    private final Path source;
    private final String namespace;
    private final JsonFiles assets;
    private final GateModels gateModels;
    private final Map<String, ConverterModels> converters = new HashMap<>();
    private final BlockDataGenerator blockData;
    private final RecipeGenerator recipes;
    private final CircuitRecipes circuitRecipes;
    private final TagGenerator tagGenerator;

    /** Gradle 传入手写资源目录和独立的生成目录 */
    public static void main(String[] args) throws IOException {
        Path source = Path.of(args[0]);
        Path output = Path.of(args[1]);
        ResourceGenerator generator = new ResourceGenerator(source, output);
        ItemCatalog items = ItemCatalog.load();
        BlockCatalog blocks = BlockCatalog.load();
        generator.generate(items.getAll(), blocks.getAll());
    }

    /** 根据资源目录名确定命名空间，防止生成文件覆盖原始资源 */
    private ResourceGenerator(Path source, Path output) {
        this.source = source;
        this.namespace = source.getFileName().toString();
        Path assetsOutput = output.resolve("assets").resolve(namespace);
        this.assets = new JsonFiles(source, assetsOutput);
        this.gateModels = new GateModels(assets, namespace);
        for (ConverterModels models : ServiceLoader.load(ConverterModels.class)) {
            if (converters.put(models.id(), models) != null) {
                throw new IllegalArgumentException("转换器模型重复 " + models.id());
            }
        }
        Path resources = source.getParent().getParent();
        JsonFiles data = new JsonFiles(resources.resolve("data"), output.resolve("data"));
        this.blockData = new BlockDataGenerator(namespace, data);
        this.recipes = new RecipeGenerator(namespace, data);
        this.circuitRecipes = new CircuitRecipes(namespace, data);
        this.tagGenerator = new TagGenerator(data);
    }

    /** 先核对全部图片，再按登记顺序生成文件，避免缺图时清掉上次的结果 */
    private void generate(List<ItemDefinition> textures, List<BlockDefinition> blocks) throws IOException {
        Set<String> itemIds = new HashSet<>();
        for (ItemDefinition texture : textures) {
            checkImage(texture);
            itemIds.add(texture.id);
        }
        for (BlockDefinition block : blocks) {
            checkImage(block.item);
            if (gateModels.contains(block.id)) {
                checkImage("textures/gui/workbench", block.id + ".png");
            }
            if (hasItemIcon(block)) {
                checkImage("textures/item", block.id + ".png");
            }
            if (itemIds.contains(block.id)) {
                throw new IllegalArgumentException(block.id + " 已在 ItemCatalog 中登记，方块会自动创建同名物品");
            }
            String material = block.getMaterialId();
            if (material != null && !itemIds.contains(material)) {
                throw new IllegalArgumentException(block.id + " 的合成材料未在 ItemCatalog 中登记：" + material);
            }
        }
        TagCatalog tags = generateData(itemIds, blocks);
        JsonObject chinese = readLanguage("zh_cn");
        JsonObject english = readLanguage("en_us");

        assets.clear("models/item");
        assets.clear("models/block");
        assets.clear("blockstates");

        for (ItemDefinition texture : textures) {
            String key = "item." + namespace + "." + texture.id;
            addTranslation(chinese, key, texture.chinese);
            addTranslation(english, key, texture.english);
            // 旧版 BlockItem 使用方块的翻译键，即使它在背包中是平面粉末
            if (texture.getPlacement() != null) {
                String blockKey = "block." + namespace + "." + texture.id;
                addTranslation(chinese, blockKey, texture.chinese);
                addTranslation(english, blockKey, texture.english);
            }
            addLore(texture, chinese, english);
            writeItemModel(texture.id, texture.modelTexture());
        }
        for (BlockDefinition block : blocks) {
            String key = "block." + namespace + "." + block.id;
            addTranslation(chinese, key, block.item.chinese);
            addTranslation(english, key, block.item.english);
            addLore(block.item, chinese, english);
            writeBlockModel(block);
        }
        addTagNames(tags, chinese);
        addTagNames(tags, english);
        if (Boolean.getBoolean("sapphirelogic.legacyTagNames")) {
            addLegacyTagNames(chinese);
            addLegacyTagNames(english);
        }
        assets.write("lang/zh_cn.json", chinese);
        assets.write("lang/en_us.json", english);
    }

    /** 旧版 EMI 的标签键少了 item 一段，复用同一份翻译 */
    private void addLegacyTagNames(JsonObject language) {
        for (String key : List.copyOf(language.keySet())) {
            if (key.startsWith("tag.item.")) {
                String alias = "tag." + key.substring("tag.item.".length());
                if (!language.has(alias)) {
                    language.add(alias, language.get(key));
                }
            }
        }
    }

    /** 将两份清单合并为物品查询表，供配方和标签共用 */
    private TagCatalog generateData(Set<String> itemIds, List<BlockDefinition> blocks) throws IOException {
        Set<String> available = new HashSet<>(itemIds);
        Set<String> blockIds = new HashSet<>();
        for (BlockDefinition block : blocks) {
            available.add(block.id);
            blockIds.add(block.id);
        }
        RecipeItems items = new RecipeItems(namespace, available, blockIds);
        RecipeBook book = new RecipeBook(items);
        RecipeCatalog.define(book);
        for (BlockDefinition block : blocks) {
            if (block.getMaterialId() != null) {
                StorageRecipes.addTo(book, block.id, block.getMaterialId());
            }
        }
        TagCatalog tags = new TagCatalog(namespace, available, blockIds);
        tags.loadModules();
        recipes.generate(book.getAll());
        blockData.generate(blocks, tags);
        tagGenerator.generate(tags);
        circuitRecipes.generate();
        return tags;
    }

    /** 物品和方块的名称生成完毕后，再给对应的材料标签补上同一种语言的名称 */
    private void addTagNames(TagCatalog tags, JsonObject language) {
        Map<String, String> names = tags.translations();
        for (String key : names.keySet()) {
            String sourceKey = names.get(key);
            if (language.has(sourceKey)) {
                String name = language.get(sourceKey).getAsString();
                addTranslation(language, key, name);
            }
        }
    }

    /** 普通物品和方块物品使用同一套说明翻译键，与游戏读取的键保持一致 */
    private void addLore(ItemDefinition entry, JsonObject chinese, JsonObject english) {
        for (ItemDefinition.LoreLine line : entry.getLore()) {
            String key = line.translationKey(namespace);
            addTranslation(chinese, key, line.chinese);
            addTranslation(english, key, line.english);
        }
    }

    /** 只补充缺少的翻译，保留开发者手写的名称和说明 */
    private void addTranslation(JsonObject language, String key, String text) {
        if (!language.has(key)) {
            language.addProperty(key, text);
        }
    }

    /** 方块可以在物品贴图目录中提供一张以方块 ID 命名的背包图标 */
    private boolean hasItemIcon(BlockDefinition block) {
        Path folder = source.resolve("textures/item");
        return Files.isRegularFile(folder.resolve(block.id + ".png"));
    }

    /** 根据物品或方块的类型选择对应的贴图目录 */
    private void checkImage(TextureDefinition texture) throws IOException {
        String directory = "textures/" + texture.textureFolder();
        checkImage(directory, texture.path);
    }

    /** 核对文件、图片内容和实际大小写，避免 Windows 上能找到但打包后丢失 */
    private void checkImage(String directory, String path) throws IOException {
        Path folder = source.resolve(directory);
        Path file = folder.resolve(path);
        if (!Files.isRegularFile(file) || ImageIO.read(file.toFile()) == null) {
            throw new IOException("找不到或无法读取贴图 " + file);
        }
        String actual = file.toRealPath().toString();
        String normalized = actual.replace('\\', '/');
        if (!normalized.endsWith("/" + directory + "/" + path)) {
            throw new IOException("请检查贴图路径的大小写 " + actual);
        }
    }

    /** 将物品贴图放到平面模型的第一层 */
    private void writeItemModel(String id, String texture) throws IOException {

        JsonObject layers = new JsonObject();
        layers.addProperty("layer0", namespace + ":" + texture);
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:item/generated");
        model.add("textures", layers);
        assets.writeDefault("models/item/" + id + ".json", model);
    }

    /** 背包优先使用独立图标，放置后仍按方块状态和模型展示 */
    private void writeBlockModel(BlockDefinition block) throws IOException {
        String modelId = namespace + ":block/" + block.id;
        if (hasItemIcon(block)) {
            writeItemModel(block.id, "item/" + block.id);
        } else {
            assets.writeDefault("models/item/" + block.id + ".json", Map.of("parent", modelId));
        }

        ConverterModels converter = converters.get(block.id);
        if (converter != null) {
            converter.write(assets, namespace);
            return;
        }
        if (gateModels.contains(block.id)) {
            gateModels.write(block.id);
            return;
        }

        // 没有手写模型的方块默认使用六面相同的立方体
        JsonObject reference = new JsonObject();
        reference.addProperty("model", modelId);
        JsonObject variants = new JsonObject();
        variants.add("", reference);
        JsonObject state = new JsonObject();
        state.add("variants", variants);
        assets.writeDefault("blockstates/" + block.id + ".json", state);

        JsonObject faces = new JsonObject();
        faces.addProperty("all", namespace + ":" + block.item.modelTexture());
        JsonObject cube = new JsonObject();
        cube.addProperty("parent", "minecraft:block/cube_all");
        cube.add("textures", faces);
        assets.writeDefault("models/block/" + block.id + ".json", cube);
    }

    /** 返回该语言的手写翻译，尚未提供时返回空对象 */
    private JsonObject readLanguage(String language) throws IOException {
        Path file = source.resolve("lang/" + language + ".json");
        if (!Files.exists(file)) {
            return new JsonObject();
        }
        String text = Files.readString(file);
        return JsonParser.parseString(text).getAsJsonObject();
    }

}
