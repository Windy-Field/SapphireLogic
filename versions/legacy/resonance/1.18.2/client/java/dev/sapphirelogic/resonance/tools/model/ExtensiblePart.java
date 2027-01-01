package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.geom.ModelPart;

/** 报务员的滑杆、导轨和缆绳需要在各自的局部坐标系伸缩 */
public interface ExtensiblePart {
    /** 在旋转之后按零件的高度和长度分别缩放 */
    void sapphirelogicStretch(float height, float length);

    /** 所有可伸缩部件和模型使用同一份关节，不会另加一层重合表面 */
    static void stretch(ModelPart part, float height, float length) {
        ExtensiblePart joint = (ExtensiblePart) (Object) part;
        joint.sapphirelogicStretch(height, length);
    }
}
