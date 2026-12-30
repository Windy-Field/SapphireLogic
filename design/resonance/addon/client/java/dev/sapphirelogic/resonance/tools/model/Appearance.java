package dev.sapphirelogic.resonance.tools.model;

import dev.sapphirelogic.resonance.tools.combat.Clockwork;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** 从服务端同步的体色选择结果，每次绘制时重新读取 */
public final class Appearance extends LivingEntityRenderState {
    public boolean bright;
    public boolean harvest;
    public float climb;
    public Clockwork.Phase clock = Clockwork.Phase.SLEEP;
    public float poseTime;
}
