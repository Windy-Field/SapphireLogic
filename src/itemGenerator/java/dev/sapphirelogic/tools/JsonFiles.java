package dev.sapphirelogic.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/** 物品和方块共用的 JSON 写入工具，所有输出都放在构建目录 */
public final class JsonFiles {
    private final Path source;
    private final Path output;
    private final Gson json;

    /** 分开手写目录和生成目录，防止清理生成结果时误删源文件 */
    public JsonFiles(Path source, Path output) {
        this.source = source.toAbsolutePath().normalize();
        this.output = output.toAbsolutePath().normalize();
        if (this.output.startsWith(this.source) || this.source.startsWith(this.output)) {
            throw new IllegalArgumentException("生成目录和手写目录不能重叠");
        }
        GsonBuilder builder = new GsonBuilder();
        builder.setPrettyPrinting();
        this.json = builder.create();
    }

    /** 同一相对路径已有手写文件时，保留它并跳过自动生成 */
    public void writeDefault(String path, Object content) throws IOException {
        if (!Files.exists(source.resolve(path))) {
            write(path, content);
        }
    }

    /** 创建缺少的目录，把配置写成 UTF-8 文件 */
    public void write(String path, Object content) throws IOException {
        Path file = output.resolve(path);
        Files.createDirectories(file.getParent());
        String text = json.toJson(content);
        Files.writeString(file, text + "\n");
    }

    /** 删除构建目录中的旧标签，包括嵌套的材料分类，避免移除模块后残留 */
    public void clearTags() throws IOException {
        if (!Files.isDirectory(output)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(output)) {
            for (Path file : paths.toList()) {
                Path relative = output.relativize(file);
                if (relative.getNameCount() < 4 || !relative.getName(1).toString().equals("tags")) {
                    continue;
                }
                String type = relative.getName(2).toString();
                if (type.equals("block") || type.equals("item")) {
                    if (Files.isRegularFile(file) && file.toString().endsWith(".json")) {
                        Files.delete(file);
                    }
                }
            }
        }
    }

    /** 清理指定生成目录中的旧 JSON，使取消登记的内容不再打包 */
    public void clear(String directory) throws IOException {
        Path folder = output.resolve(directory);
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : files) {
                Files.delete(file);
            }
        }
    }
}
