package dev.rubylogic;

import dev.rubylogic.compat.LegacyContent;
import dev.rubylogic.tools.config.ClientPreferences;
import dev.rubylogic.tools.config.ConfigCommand;
import dev.rubylogic.tools.config.ConfigScreen;
import dev.rubylogic.tools.config.TooltipFeature;
import dev.rubylogic.tools.wire.RubyDustTint;
import dev.rubylogic.tools.wire.RubyWireBlock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 注册客户端开关和打开设置的命令，不依赖 Mod Menu */
public final class RubyLogicClient implements ClientModInitializer, ItemTooltipCallback {
    private static final Logger LOGGER = LoggerFactory.getLogger(RubyLogic.MOD_ID);
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve(RubyLogic.MOD_ID + "-client.json");
    private static final Path OLD_CONFIG = CONFIG_DIR.resolve(LegacyContent.OLD_ID + "-client.json");
    private static final ClientPreferences PREFERENCES = loadPreferences();

    /** 【接口固定】只在客户端启动时登记回调 */
    @Override
    public void onInitializeClient() {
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
        if (id == null || !RubyLogic.MOD_ID.equals(id.getNamespace())) {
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

    /** 首次使用新名称时复制旧版设置，保留旧文件，绝不覆盖已保存的新配置 */
    private static ClientPreferences loadPreferences() {
        if (!Files.exists(CONFIG_FILE) && Files.isRegularFile(OLD_CONFIG)) {
            if (!FabricLoader.getInstance().isModLoaded(LegacyContent.OLD_ID)) {
                try {
                    Files.copy(OLD_CONFIG, CONFIG_FILE);
                } catch (IOException error) {
                    LOGGER.warn("无法复制旧版客户端配置，原文件仍保留在 {}", OLD_CONFIG, error);
                }
            }
        }
        return new ClientPreferences(CONFIG_FILE);
    }

    /** 只给红晶线的原版粉末模型着色，原版红石仍然按信号强度变色 */
    private static void registerDustColor() {
        BlockTintSource tint = new RubyDustTint();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof RubyWireBlock) {
                BlockColorRegistry.register(List.of(tint), block);
            }
        }
    }
}
