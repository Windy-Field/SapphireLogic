package dev.sapphirelogic.resonance.tools.hud.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 只读原版动作栏的占用情况，场地提示不接管其他消息的计时或内容 */
@Mixin(Hud.class)
public interface ArenaHintMixin {
    /** 剩余时间为零时原版不再绘制上一条消息 */
    @Accessor("overlayMessageTime")
    int sapphirelogicTime();

    /** 原版收到空文本时会清屏，不能在随后三秒仍然占着位置 */
    @Accessor("overlayMessageString")
    Component sapphirelogicMessage();
}
