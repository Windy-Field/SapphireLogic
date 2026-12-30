package dev.sapphirelogic.tools.viewer;

import java.util.List;

/** 可选内容通过 Fabric 客户端入口提供分类，无需引用具体查看器的类 */
public interface ViewerExtension {
    String ENTRYPOINT = "sapphirelogic:viewer";

    /** 返回独立分类，原料和产物放到各分类的读取方法中 */
    List<ViewerGroup> groups();
}
