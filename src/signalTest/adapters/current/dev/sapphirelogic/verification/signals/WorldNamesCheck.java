package dev.sapphirelogic.verification.signals;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.commands.ParseContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** 在真实注册表中检查定位、模板、函数和旧存档引用，基础版则确认没有加载谐振界 */
final class WorldNamesCheck {
    private static final String DOMAIN = "sapphirelogic";
    private static final String[] ENTRIES = {"land", "leave", "enter", "computer"};
    private final MinecraftServer server;
    private final ParseContext context;

    /** 使用测试服务器的命令树，按管理员身份解析，避免实际改动试验区 */
    WorldNamesCheck(ServerLevel level) {
        server = level.getServer();
        context = ParseContext.of(server.createCommandSourceStack(level));
    }

    /** 除了公开入口，还要检查旧名是否映射回同一座建筑 */
    void verify(ServerPlayer player) {
        boolean combined = FabricLoader.getInstance().isModLoaded("sapphirelogic_resonance");
        var manager = server.getAdvancements();
        var root = manager.get(id("resonance"));
        require((root != null) == combined, "谐振界进度页与版别不符");
        checkChallenge("all_gates", 50);
        checkChallenge("thirteen", 50);
        if (!combined) {
            return;
        }
        checkChallenge("three_outposts", 75);
        checkChallenge("tide_court", 75);
        checkChallenge("copper_knight", 100);
        checkChallenge("pendulum_colossus", 100);
        checkChallenge("listener", 100);
        checkStructures();
        checkTemplates();
        for (String entry : ENTRIES) {
            var functions = server.getFunctions();
            var current = functions.get(id(entry));
            require(current.isPresent(), "缺少入口函数 " + entry);
            var previous = functions.get(id("resonance/" + entry));
            require(previous.equals(current), "旧命令方块无法调用 " + entry);
            parse("function sapphirelogic:" + entry);
        }
        parse("locate biome sapphirelogic:dusk_glade");
        parse("place feature sapphirelogic:windplume");
        var plants = server.registryAccess().lookupOrThrow(Registries.FEATURE);
        require(plants.containsKey(id("windplume")), "没有登记风羽草地物");
        var target = ResourceKey.create(Registries.DIMENSION, id("resonance"));
        var arrival = manager.get(id("fourth_beat"));
        require(arrival != null, "缺少跨维度进度");
        CriteriaTriggers.CHANGED_DIMENSION.trigger(player, Level.OVERWORLD, target);
        var progress = player.getAdvancements().getOrStartProgress(arrival);
        require(progress.isDone(), "进入谐振界后没有记录第四拍");
        System.out.println("LAB WORLD OK short names aliases functions dimension");
    }

    /** 验证游戏实际读到的紫色挑战和经验值，避免只改到翻译或文件名 */
    private void checkChallenge(String name, int experience) {
        var entry = server.getAdvancements().get(id(name));
        require(entry != null, "缺少挑战 " + name);
        var display = entry.value().display().orElseThrow();
        require(display.type() == AdvancementType.CHALLENGE, "不是挑战框 " + name);
        require(display.type().getChatColor() == ChatFormatting.DARK_PURPLE, "公告不是紫色 " + name);
        require(entry.value().rewards().experience() == experience, "挑战经验错误 " + name);
    }

    /** 读取所有本模组的自然建筑，短名可定位，旧名不重复出现在候选列表里 */
    private void checkStructures() {
        var registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        int count = 0;
        for (Identifier current : registry.keySet()) {
            if (!current.getNamespace().equals(DOMAIN)) {
                continue;
            }
            require(!current.getPath().contains("/"), "仍有分层建筑名 " + current);
            Identifier old = id("ruins/" + current.getPath());
            var structure = registry.getValue(current);
            require(registry.getValue(old) == structure, "旧区块起点无法恢复 " + old);
            var reference = registry.get(ResourceKey.create(Registries.STRUCTURE, old));
            require(reference.isPresent() && reference.get().value() == structure, "旧区块引用无法恢复 " + old);
            parse("locate structure " + current);
            parse("place structure " + current);
            count = count + 1;
        }
        require(count >= 20, "自然建筑登记数异常 " + count);
    }

    /** 旧拼图读模板时绕过注册表，额外核对地表模板和锻场的旧版图纸 */
    private void checkTemplates() {
        var templates = server.getStructureTemplateManager();
        for (String name : new String[]{"echo_village", "induction_forge", "induction_forge_timed"}) {
            var current = templates.get(id(name));
            require(current.isPresent(), "缺少模板 " + name);
            require(current.equals(templates.get(id("ruins/" + name))), "已保存的拼图找不到 " + name);
        }
        require(templates.get(id("waterworks")).isPresent(), "缺少水工坊模板");
        parse("place template sapphirelogic:waterworks");
    }

    /** 解析完整参数，未消费的命令尾部也必须报错 */
    private void parse(String command) {
        try {
            var parser = server.getCommands().parseBox();
            parser.parse(command, context).unpack();
        } catch (CommandSyntaxException failure) {
            throw new IllegalStateException("命令不可用 " + command, failure);
        }
    }

    /** 按游戏内的实际命名空间查找资源 */
    private Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(DOMAIN, path);
    }

    /** 提示不符合要求的注册名或入口 */
    private void require(boolean success, String reason) {
        if (!success) {
            throw new IllegalStateException(reason);
        }
    }
}
