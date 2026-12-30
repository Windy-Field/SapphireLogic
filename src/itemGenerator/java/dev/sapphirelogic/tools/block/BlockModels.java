package dev.sapphirelogic.tools.block;

import dev.sapphirelogic.tools.JsonFiles;

import java.io.IOException;

/** 在构建时为多种状态共用底板的方块生成模型 */
public interface BlockModels {
    /** 返回内容清单里的方块注册名 */
    String id();

    /** 把状态文件和各部件写到生成目录，保留手写的模型 */
    void write(JsonFiles assets, String namespace) throws IOException;
}
