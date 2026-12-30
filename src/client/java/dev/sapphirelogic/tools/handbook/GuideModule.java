package dev.sapphirelogic.tools.handbook;

/** 附加内容只登记自己的章节，不需要在基础版引用可选方块 */
public interface GuideModule {
    /** 将本模块的动作和文本绑定到书中 */
    void addChapters(GuideBook book);
}
