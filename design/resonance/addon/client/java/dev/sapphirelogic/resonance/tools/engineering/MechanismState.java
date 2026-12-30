package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

/** 游戏线程采样一次姿态，绘制时不再查询周围方块 */
public class MechanismState extends BlockEntityRenderState {
    public Direction front;
    public int stage;
    public float degrees;
    // 在当前画面中，一个模型像素占多少屏幕像素
    public float pixelSize;
    public float glide;
    public boolean processing;
}
