package dev.sapphirelogic.resonance.tools.arena;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** 管理员站在场地内查看登记、确认存疑的旧守卫或重开已结束的挑战 */
final class ArenaCommands {
    private static final String PREFIX = "command.sapphirelogic_resonance.arena.";

    /** 命令随组合版服务端加载，普通玩家不需要命令就能开战 */
    static void register() {
        CommandRegistrationCallback.EVENT.register(ArenaCommands::install);
    }

    /** 三个子命令共用管理员权限和当前建筑的边界 */
    private static void install(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context,
                                Commands.CommandSelection environment) {
        var root = Commands.literal("sapphirearena");
        root.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS));
        root.then(Commands.literal("inspect").executes(ArenaCommands::inspect));
        var target = Commands.argument("guardian", EntityArgument.entity());
        root.then(Commands.literal("bind").then(target.executes(ArenaCommands::bind)));
        root.then(Commands.literal("reset").executes(ArenaCommands::reset));
        dispatcher.register(root);
    }

    /** 列出所有仍在场内的守卫，包括因身份冲突而暂时隐藏的个体 */
    private static int inspect(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        ArenaSite site = locate(source);
        if (site == null) {
            return 0;
        }
        var level = source.getLevel();
        ArenaSession session = ArenaRegistry.get(level).find(site.center);
        if (session == null) {
            source.sendSystemMessage(Component.translatable(PREFIX + "unknown"));
        } else {
            var state = Component.translatable(PREFIX + session.state());
            source.sendSystemMessage(Component.translatable(PREFIX + "status", state, session.owner.toString()));
        }
        for (var entity : level.getEntitiesOfClass(ArenaGuardian.class, site.bounds)) {
            source.sendSystemMessage(Component.translatable(PREFIX + "entity", entity.getDisplayName(),
                    entity.getUUID().toString(), entity.blockPosition().toShortString()));
        }
        return 1;
    }

    /** 仅在登记缺失、原始凭据也不存在的旧场地允许手工选择，不替换现役守卫 */
    private static int bind(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var source = context.getSource();
        ArenaSite site = locate(source);
        if (site == null) {
            return 0;
        }
        var level = source.getLevel();
        var entity = EntityArgument.getEntity(context, "guardian");
        if (!(entity instanceof ArenaGuardian guardian) || !entity.isAlive() || entity.level() != level
                || !guardian.binding().candidate(site) || !site.residentsReady(level)) {
            return refuse(source);
        }
        if (ArenaRegistry.get(level).find(site.center) != null || ArenaRegistry.stamp(level, site.center) != null) {
            return refuse(source);
        }
        guardian.binding().confirm(level, site);
        return inspect(context);
    }

    /** 已结束的场地可以重新创建一只守卫，存疑、未载入或仍有守卫的场地拒绝覆盖 */
    private static int reset(CommandContext<CommandSourceStack> context) {
        var source = context.getSource();
        ArenaSite site = locate(source);
        if (site == null) {
            return 0;
        }
        var level = source.getLevel();
        ArenaSession session = ArenaRegistry.get(level).find(site.center);
        if (site.kind.naturalOnly || !site.residentsReady(level) || session != null && !session.closed()) {
            return refuse(source);
        }
        for (var actor : level.getEntitiesOfClass(ArenaGuardian.class, site.bounds)) {
            if (actor.binding().official() || !actor.isAlive() || session == null && actor.binding().candidate(site)) {
                return refuse(source);
            }
        }
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(site.kind.guardian);
        if (!(type.create(level, EntitySpawnReason.COMMAND) instanceof ArenaGuardian next)) {
            return refuse(source);
        }
        Vec3 point = Vec3.atBottomCenterOf(site.center);
        next.snapTo(point.x, point.y, point.z);
        if (!next.binding().replace(level, site)) {
            return refuse(source);
        }
        return inspect(context);
    }

    /** 从执行位置查自然建筑，拒绝在场外或仿建建筑中登记 */
    private static ArenaSite locate(CommandSourceStack source) {
        var site = ArenaSite.at(source.getLevel(), BlockPos.containing(source.getPosition()));
        if (site == null) {
            source.sendSystemMessage(Component.translatable(PREFIX + "outside"));
        }
        return site;
    }

    /** 只给管理员回显命令结果，正常战斗没有额外弹字 */
    private static int refuse(CommandSourceStack source) {
        source.sendSystemMessage(Component.translatable(PREFIX + "refuse"));
        return 0;
    }
}
