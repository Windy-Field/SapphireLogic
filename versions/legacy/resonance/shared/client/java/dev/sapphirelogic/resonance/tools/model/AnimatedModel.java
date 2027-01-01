package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;

/** 同一份几何体供游戏和手册使用，绘制下一个角色前先恢复关节初始姿态 */
public abstract class AnimatedModel<S extends CreaturePose> {
    private final ModelPart root;
    private final List<ModelPart> parts = new ArrayList<>();

    /** 烘焙时只收集一次部件，避免每帧重新查找模型树 */
    protected AnimatedModel(ModelPart root) {
        this.root = root;
        root.getAllParts().forEach(parts::add);
    }

    /** 构造机身和关节时从模型根节点向下查找 */
    public final ModelPart root() {
        return root;
    }

    /** 子类在还原后，按步伐、报文和攻击状态设置各关节 */
    public void setupAnim(S pose) {
        for (ModelPart part : parts) {
            part.resetPose();
        }
    }
}
