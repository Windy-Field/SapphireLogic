package dev.sapphirelogic.resonance.tools.viewer;

import dev.sapphirelogic.resonance.tools.engineering.ProcessingModule;
import dev.sapphirelogic.tools.viewer.ViewerExtension;
import dev.sapphirelogic.tools.viewer.ViewerGroup;

import java.util.ArrayList;
import java.util.List;

/** 只在查看器请求扩展时为每种加工机创建一个分类 */
public final class WorkshopViewer implements ViewerExtension {
    /** 由现有机器注册清单决定分类，不要求玩家安装任一特定查看器 */
    @Override
    public List<ViewerGroup> groups() {
        List<ViewerGroup> groups = new ArrayList<>();
        for (ProcessingModule machine : ProcessingModule.registered()) {
            MachinePages pages = new MachinePages(machine);
            groups.add(pages.group);
        }
        return List.copyOf(groups);
    }
}
