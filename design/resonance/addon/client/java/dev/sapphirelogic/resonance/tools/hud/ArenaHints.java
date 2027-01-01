package dev.sapphirelogic.resonance.tools.hud;

import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.resonance.tools.hud.mixin.ArenaHintMixin;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;

/** 只跟踪客户端已经加载的守卫，开战、离场或换维度时不残留上一座场馆的文字 */
public final class ArenaHints implements ClientEntityEvents.Load, ClientEntityEvents.Unload, HudElement {
    private static final Identifier LAYER = Identifier.parse("sapphirelogic_resonance:arena_entry");
    private static final int BOTTOM = 72;
    private static final String PREFIX = "arena.sapphirelogic_resonance.";
    private static final Set<ArenaGuardian> RESIDENTS = new HashSet<>();

    /** 使用原有实体同步，不需要服务器反复发送倒计时或聊天消息 */
    public static void register() {
        ArenaHints observer = new ArenaHints();
        ClientEntityEvents.ENTITY_LOAD.register(observer);
        ClientEntityEvents.ENTITY_UNLOAD.register(observer);
        HudElementRegistry.attachElementBefore(VanillaHudElements.OVERLAY_MESSAGE, LAYER, observer);
    }

    /** 场地提示占用原版物品栏上方的一行，其他动作栏消息优先 */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Minecraft game = Minecraft.getInstance();
        Component message = current(game.player);
        if (message == null || occupied(game)) {
            return;
        }
        int middle = graphics.guiWidth() / 2;
        int top = graphics.guiHeight() - BOTTOM;
        int halfWidth = game.font.width(message) / 2 + 4;
        graphics.nextStratum();
        graphics.fill(middle - halfWidth, top - 2, middle + halfWidth, top + 10, 0x7A101921);
        graphics.centeredText(game.font, message, middle, top, 0xFFF7F7F7);
    }

    /** 既检查剩余时间，也检查内容，空动作栏会立即让出位置 */
    public static boolean occupied(Minecraft game) {
        ArenaHintMixin hud = (ArenaHintMixin) (Object) game.gui.hud;
        Component message = hud.sapphirelogicMessage();
        return hud.sapphirelogicTime() > 0 && message != null && !message.getString().isEmpty();
    }

    /** 选择唯一一条必要的唤醒说明，未进场和战斗期间都不提供提示 */
    public static Component current(Player viewer) {
        if (viewer == null) {
            return null;
        }
        for (ArenaGuardian guardian : RESIDENTS) {
            if (!guardian.awaiting(viewer)) {
                continue;
            }
            if (viewer.level().getDifficulty() == Difficulty.PEACEFUL) {
                return Component.translatable(PREFIX + "peaceful");
            }
            ArenaKind kind = guardian.binding().kind();
            if (kind == ArenaKind.STATION && viewer.isCreative()) {
                return Component.translatable(PREFIX + "creative");
            }
            return Component.translatable(PREFIX + kind.structure.getPath());
        }
        return null;
    }

    /** 试打个体也能被跟踪，但它们没有正式场地边界，不会触发提示 */
    @Override
    public void onLoad(Entity entity, ClientLevel level) {
        if (entity instanceof ArenaGuardian guardian) {
            RESIDENTS.add(guardian);
        }
    }

    /** 区块卸载时立刻释放实体引用 */
    @Override
    public void onUnload(Entity entity, ClientLevel level) {
        if (entity instanceof ArenaGuardian guardian) {
            RESIDENTS.remove(guardian);
        }
    }
}
