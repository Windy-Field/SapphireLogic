package dev.rubylogic.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.rubylogic.tools.block.BlockCatalog;
import dev.rubylogic.tools.item.ItemCatalog;
import dev.rubylogic.tools.recipe.RecipeCatalog;
import dev.rubylogic.tools.block.BlockDataGenerator;
import dev.rubylogic.tools.block.BlockDefinition;
import dev.rubylogic.tools.item.ItemDefinition;
import dev.rubylogic.tools.recipe.RecipeGenerator;
import dev.rubylogic.tools.recipe.RecipeBook;
import dev.rubylogic.tools.recipe.RecipeItems;
import dev.rubylogic.tools.tag.TagCatalog;
import dev.rubylogic.tools.tag.TagGenerator;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 构建时同时读取物品和方块清单，将它们合并到同一对语言文件中 */
public final class ResourceGenerator {
    private final Path source;
    private final String namespace;
    private final JsonFiles assets;
    private final BlockDataGenerator blockData;
    private final RecipeGenerator recipes;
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
        Path resources = source.getParent().getParent();
        JsonFiles data = new JsonFiles(resources.resolve("data"), output.resolve("data"));
        this.blockData = new BlockDataGenerator(namespace, data);
        this.recipes = new RecipeGenerator(namespace, data);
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
        assets.clear("items");
        assets.clear("models/item");
        assets.clear("models/block");
        assets.clear("blockstates");

        for (ItemDefinition texture : textures) {
            String key = "item." + namespace + "." + texture.id;
            addTranslation(chinese, key, texture.chinese);
            addTranslation(english, key, texture.english);
            addLore(texture, chinese, english);
            writeItemModel(texture);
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
        assets.write("lang/zh_cn.json", chinese);
        assets.write("lang/en_us.json", english);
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
                book.storage(block.id, block.getMaterialId());
            }
        }
        TagCatalog tags = new TagCatalog(namespace, available, blockIds);
        tags.loadModules();
        recipes.generate(book.getAll());
        blockData.generate(blocks, tags);
        tagGenerator.generate(tags);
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

    /** 核对文件、图片内容和实际大小写，避免 Windows 上能找到但打包后丢失 */
    private void checkImage(TextureDefinition texture) throws IOException {
        String directory = "textures/" + texture.textureFolder();
        Path folder = source.resolve(directory);
        Path file = folder.resolve(texture.path);
        if (!Files.isRegularFile(file) || ImageIO.read(file.toFile()) == null) {
            throw new IOException("找不到或无法读取贴图 " + file);
        }
        String actual = file.toRealPath().toString();
        String normalized = actual.replace('\\', '/');
        if (!normalized.endsWith("/" + directory + "/" + texture.path)) {
            throw new IOException("请检查贴图路径的大小写 " + actual);
        }
    }

    /** 背包里的普通物品使用平面模型，方块物品直接使用方块的立体模型 */
    private void writeDisplay(String id, String modelId) throws IOException {
        JsonObject reference = new JsonObject();
        reference.addProperty("type", "minecraft:model");
        reference.addProperty("model", modelId);
        JsonObject definition = new JsonObject();
        definition.add("model", reference);
        assets.writeDefault("items/" + id + ".json", definition);
    }

    /** 将物品贴图放到平面模型的第一层 */
    private void writeItemModel(ItemDefinition texture) throws IOException {
        writeDisplay(texture.id, namespace + ":item/" + texture.id);
        JsonObject layers = new JsonObject();
        layers.addProperty("layer0", namespace + ":" + texture.modelTexture());
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:item/generated");
        model.add("textures", layers);
        assets.writeDefault("models/item/" + texture.id + ".json", model);
    }

    /** 将方块所有状态指向同一个立方体，六个面共用一张贴图 */
    private void writeBlockModel(BlockDefinition block) throws IOException {
        String modelId = namespace + ":block/" + block.id;
        writeDisplay(block.id, modelId);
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
