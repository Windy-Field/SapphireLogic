package dev.sapphirelogic.tools.config;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.SapphireLogicClient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandBuildContext;

/** 不安装 Mod Menu 时也能用 /sapphirelogic config 在游戏中打开设置 */
public final class ConfigCommand implements ClientCommandRegistrationCallback, Command<FabricClientCommandSource>, Runnable {
    /** 【接口固定】注册只在本机执行的配置命令 */
    @Override
    public void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext context) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal(SapphireLogic.MOD_ID);
        LiteralArgumentBuilder<FabricClientCommandSource> config = ClientCommandManager.literal("config");
        config.executes(this);
        root.then(config);
        dispatcher.register(root);
    }

    /** 等聊天框关闭后再显示配置页，避免被聊天框的退出动作覆盖 */
    @Override
    public int run(CommandContext<FabricClientCommandSource> context) {
        Minecraft client = Minecraft.getInstance();
        client.tell(this);
        return Command.SINGLE_SUCCESS;
    }

    /** 从游戏中打开页面，退出时直接回到世界 */
    @Override
    public void run() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(SapphireLogicClient.configScreen(null));
    }
}
