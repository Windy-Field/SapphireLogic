package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.travel.CourtLoading;
import dev.sapphirelogic.tools.wire.WireNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** 旧版在原版模板坐标后补上 strict，避免演算庭数万格接线在半成品上逐格触发相邻更新 */
public final class PlaceTemplate implements ModInitializer {
    /** 服务器读数据包之前登记命令 */
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register(PlaceTemplate::install);
    }

    /** 新选项挂在原版坐标参数下，已有的旋转、镜像和完整度分支保持原状 */
    private static void install(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context,
                                Commands.CommandSelection environment) {
        var place = Commands.literal("place");
        var template = Commands.literal("template");
        template.requires(PlaceTemplate::permitted);
        var name = Commands.argument("template", ResourceLocationArgument.id());
        var position = Commands.argument("pos", BlockPosArgument.blockPos());
        position.then(Commands.literal("strict").executes(PlaceTemplate::strict));
        name.then(position);
        template.then(name);
        place.then(template);
        dispatcher.register(place);
    }

    /** 和原版放置命令使用同一权限等级，允许数据包函数运行 */
    private static boolean permitted(CommandSourceStack source) {
        return source.hasPermission(2);
    }

    /** 保留模板中已经连好的线路形状，沿用原版方块实体和光照更新 */
    private static int strict(CommandContext<CommandSourceStack> command) throws CommandSyntaxException {
        return place(command, true);
    }

    /** 确认整片区块已载入再写入，失败时由原有建造流程保留进度 */
    private static int place(CommandContext<CommandSourceStack> command, boolean strict) throws CommandSyntaxException {
        ServerLevel level = command.getSource().getLevel();
        var id = ResourceLocationArgument.getId(command, "template");
        BlockPos start = BlockPosArgument.getLoadedBlockPos(command, "pos");
        if (strict && !CourtLoading.ready(level, id, start)) {
            return 0;
        }
        var result = level.getStructureManager().get(id);
        if (result.isEmpty()) {
            return 0;
        }
        var template = result.get();
        BlockPos end = start.offset(template.getSize()).offset(-1, -1, -1);
        if (!level.hasChunksAt(start, end) || level.isOutsideBuildHeight(start) || level.isOutsideBuildHeight(end)) {
            return 0;
        }
        var settings = new StructurePlaceSettings();
        settings.setKnownShape(strict);
        int flags = Block.UPDATE_CLIENTS;
        if (strict) {
            flags = flags | Block.UPDATE_KNOWN_SHAPE;
        }
        boolean placed;
        try (var batch = new WireNetwork.Placement(level)) {
            placed = template.placeInWorld(level, start, start, settings, level.random, flags);
        }
        if (placed) {
            return 1;
        }
        return 0;
    }
}
