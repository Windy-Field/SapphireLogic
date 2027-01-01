package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

import java.util.IdentityHashMap;
import java.util.Map;

/** 1.18.2 的模型只提供姿势的保存和恢复，绘制前需要自己保留初始值 */
public final class RestPose {
    private final Map<ModelPart, PartPose> initial = new IdentityHashMap<>();

    /** 从根部开始记录每个关节，只在模型创建时执行一次 */
    public RestPose(ModelPart root) {
        root.getAllParts().forEach(this::remember);
    }

    /** 同一模型可被多个玩家和手册预览复用，每次从相同姿势开始 */
    public void restore() {
        for (var entry : initial.entrySet()) {
            entry.getKey().loadPose(entry.getValue());
        }
    }

    /** 保存未受动画影响的位置和角度 */
    private void remember(ModelPart part) {
        initial.put(part, part.storePose());
    }
}
