package dev.sapphirelogic.tools;

import java.util.Locale;

/** 物品和方块共用的贴图信息，文件名决定 ID，子目录只影响贴图位置 */
public abstract class TextureDefinition {
    public final String id;
    public final String path;
    public final String chinese;
    public final String english;

    /** 从相对路径中提取不含扩展名的 ID，并补全省略的中英文名 */
    protected TextureDefinition(String path, String chinese, String english) {
        this.path = path.replace('\\', '/');
        if (!this.path.matches("([a-z0-9_-]+/)*[a-z0-9_-]+[.]png")) {
            throw new IllegalArgumentException("请填写小写 PNG 相对路径：" + path);
        }
        int start = this.path.lastIndexOf('/') + 1;
        int end = this.path.lastIndexOf('.');
        this.id = this.path.substring(start, end);

        if (english.isBlank()) {
            english = defaultName(id);
        }
        if (chinese.isBlank()) {
            chinese = english;
        }
        this.english = english;
        this.chinese = chinese;
    }

    /** 返回模型要用的路径，保留子目录，去掉 .png 扩展名 */
    public String modelTexture() {
        int end = path.lastIndexOf('.');
        return textureFolder() + "/" + path.substring(0, end);
    }

    /** 由具体类型决定使用 textures 下的哪个文件夹 */
    public abstract String textureFolder();

    /** 将 copper_coin 这样的文件名转换为 Copper coin */
    private static String defaultName(String id) {
        String words = id.replace('_', ' ').replace('-', ' ');
        String firstLetter = words.substring(0, 1);
        return firstLetter.toUpperCase(Locale.ROOT) + words.substring(1);
    }
}
