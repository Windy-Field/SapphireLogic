package dev.sapphirelogic.tools.handbook;

import dev.sapphirelogic.content.item.HandbookItems;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 阅读只用客户端已有的资源，服务器不保存画面和页码 */
public final class HandbookClient implements ClientModInitializer, UseItemCallback {
    private Item handbook;

    /** 只在客户端登记翻阅入口，原版还没有绑定完整的物品组件 */
    @Override
    public void onInitializeClient() {
        ScenePainter.register();
        UseItemCallback.EVENT.register(this);
    }

    /** 支持主手和副手，忽略本地服务器收到的同一次使用请求 */
    @Override
    public InteractionResult interact(Player player, Level level, InteractionHand hand) {
        Minecraft game = Minecraft.getInstance();
        if (level != game.level || player != game.player) {
            return InteractionResult.PASS;
        }
        // 第一次使用物品时再读注册表，此时堆叠和名称组件已经就绪
        if (handbook == null) {
            handbook = WorkbenchMenu.stack(HandbookItems.ID, 1).getItem();
        }
        if (!player.getItemInHand(hand).is(handbook)) {
            return InteractionResult.PASS;
        }
        game.gui.setScreen(new HandbookScreen());
        return InteractionResult.SUCCESS;
    }
}
