package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;

/** 旧版渲染时从实体读取参数，手册则直接填写同样的姿态 */
public class CreaturePose {
    public EntityType<?> entityType;
    public Pose pose = Pose.STANDING;
    public double x;
    public double y;
    public double z;
    public float ageInTicks;
    public float bodyRot;
    public float xRot;
    public float yRot;
    public float scale = 1;
    public float ageScale = 1;
    public float walkAnimationSpeed;
    public float walkAnimationPos;
    public float deathTime;
    public boolean hasRedOverlay;
    public int lightCoords;
}
