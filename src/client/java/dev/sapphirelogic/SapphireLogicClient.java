package dev.sapphirelogic;

import dev.sapphirelogic.tools.config.ClientPreferences;
import dev.sapphirelogic.tools.config.ConfigCommand;
import dev.sapphirelogic.tools.config.ConfigScreen;
import dev.sapphirelogic.tools.config.TooltipFeature;
import dev.sapphirelogic.tools.ore.OreSpriteSource;
import dev.sapphirelogic.tools.wire.SapphireDustTint;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.CrossingTint;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchView;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import dev.sapphirelogic.tools.logic.GateBlock;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.nio.file.Path;
import java.util.List;

/** 注册客户端开关和打开设置的命令，不依赖 Mod Menu */
public final class SapphireLogicClient implements ClientModInitializer, ItemTooltipCallback {
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve(SapphireLogic.MOD_ID + "-client.json");
    private static final ClientPreferences PREFERENCES = new ClientPreferences(CONFIG_FILE);

    /** 【接口固定】只在客户端启动时登记回调 */
    @Override
    public void onInitializeClient() {
        OreSpriteSource.register();
        WorkbenchView.registerAll();
        registerDustColor();
        ItemTooltipCallback.EVENT.register(this);
        ClientCommandRegistrationCallback.EVENT.register(new ConfigCommand());
    }

    /** Mod Menu 和客户端命令从这里打开同一页面 */
    public static Screen configScreen(Screen parent) {
        return new ConfigScreen(parent, PREFERENCES);
    }

    /** 只处理本模组的可见物品，避免修改其他模组或隐藏物品的提示 */
    @Override
    public void getTooltip(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        if (stack.isEmpty() || lines.isEmpty()) {
            return;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !SapphireLogic.MOD_ID.equals(id.getNamespace())) {
            return;
        }
        TooltipDisplay display = stack.get(DataComponents.TOOLTIP_DISPLAY);
        if (display != null && display.hideTooltip()) {
            return;
        }
        for (TooltipFeature feature : PREFERENCES.features()) {
            if (PREFERENCES.enabled(feature)) {
                feature.append(stack, id, lines);
            }
        }
    }

    /** 蓝晶线和逻辑门输入都沿用粉末贴图，原版红石保持自己的配色 */
    private static void registerDustColor() {
        BlockTintSource tint = new SapphireDustTint();
        BlockTintSource contact = BlockTintSources.constant(0xFF548CF0);
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof CrossingBlock) {
                BlockColorRegistry.register(List.of(tint, new CrossingTint()), block);
            } else if (block instanceof SapphireWireBlock) {
                BlockColorRegistry.register(List.of(tint), block);
            } else if (block instanceof GateBlock) {
                BlockColorRegistry.register(List.of(contact), block);
            }
        }
    }
}
