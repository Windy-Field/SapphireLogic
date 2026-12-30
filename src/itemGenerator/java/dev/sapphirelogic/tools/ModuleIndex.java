package dev.sapphirelogic.tools;

import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.logic.GateModule;
import dev.sapphirelogic.tools.ore.GemOreModule;
import dev.sapphirelogic.tools.item.ItemModule;
import dev.sapphirelogic.tools.recipe.RecipeModule;
import dev.sapphirelogic.tools.tag.TagModule;
import dev.sapphirelogic.tools.workbench.AssemblyRecipe;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/** 构建时查找内容模块，自动写出 Java 的 ServiceLoader 索引，游戏启动时直接读索引 */
public final class ModuleIndex {
    // 本体和独立附加模组使用各自的内容包，不把可选模块写进本体索引
    private static final String CONTENT_PACKAGE = System.getProperty("sapphirelogic.contentPackage", "dev.sapphirelogic.content");

    /** Gradle 传入类目录和输出目录，客户端任务还会指定专用的接口名 */
    public static void main(String[] args) throws IOException, ClassNotFoundException {
        Path classes = Path.of(args[0]);
        Path services = Path.of(args[1]).resolve("META-INF/services");
        Files.createDirectories(services);
        clearGeneratedIndexes(services);
        List<Class<?>> candidates = findClasses(classes);
        // 单独扫描客户端，避免独立服务器解析界面和渲染相关的类
        if (args.length > 2) {
            for (int index = 2; index < args.length; index = index + 1) {
                Class<?> clientContract = Class.forName(args[index]);
                writeIndex(services, clientContract, candidates);
            }
            return;
        }
        writeIndex(services, ItemModule.class, candidates);
        writeIndex(services, BlockModule.class, candidates);
        writeIndex(services, GateModule.class, candidates);
        writeIndex(services, GemOreModule.class, candidates);
        writeIndex(services, AssemblyRecipe.class, candidates);
        writeIndex(services, RecipeModule.class, candidates);
        writeIndex(services, TagModule.class, candidates);
    }

    /** 只查找本模组 content 包中的顶层类，按完整类名排序，保证每次构建顺序一致 */
    private static List<Class<?>> findClasses(Path classes) throws IOException, ClassNotFoundException {
        List<Class<?>> result = new ArrayList<>();
        Path folder = classes.resolve(CONTENT_PACKAGE.replace('.', '/'));
        if (!Files.isDirectory(folder)) {
            return result;
        }
        List<String> names = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(folder)) {
            for (Path file : paths.toList()) {
                String filename = file.getFileName().toString();
                if (!filename.endsWith(".class") || filename.contains("$") || filename.equals("package-info.class")) {
                    continue;
                }
                String relative = classes.relativize(file).toString();
                String name = relative.substring(0, relative.length() - ".class".length());
                names.add(name.replace('\\', '.').replace('/', '.'));
            }
        }
        Collections.sort(names);
        ClassLoader loader = ModuleIndex.class.getClassLoader();
        for (String name : names) {
            // false 表示只检查类实现了哪些接口，不运行物品注册逻辑
            result.add(Class.forName(name, false, loader));
        }
        return result;
    }

    /** 每个生成任务有独立目录，接口更名后清除其中失效的服务声明 */
    private static void clearGeneratedIndexes(Path services) throws IOException {
        try (DirectoryStream<Path> indexes = Files.newDirectoryStream(services, "dev.sapphirelogic.*")) {
            for (Path file : indexes) {
                Files.delete(file);
            }
        }
    }

    /** 筛选实现指定接口的具体类，为该接口生成一份服务提供者文件 */
    private static void writeIndex(Path services, Class<?> contract, List<Class<?>> candidates) throws IOException {
        List<String> providers = new ArrayList<>();
        for (Class<?> candidate : candidates) {
            if (!contract.isAssignableFrom(candidate) || Modifier.isAbstract(candidate.getModifiers())) {
                continue;
            }
            if (!Modifier.isPublic(candidate.getModifiers())) {
                throw new IllegalArgumentException(candidate.getName() + " 必须声明为 public");
            }
            try {
                candidate.getConstructor();
            } catch (NoSuchMethodException error) {
                throw new IllegalArgumentException(candidate.getName() + " 需要公开的无参构造方法", error);
            }
            providers.add(candidate.getName());
        }
        // 即使一个模块都没有也重写文件，避免删除模块后仍加载旧类
        Files.write(services.resolve(contract.getName()), providers);
    }
}
