package dev.sapphirelogic.resonance.tools.worldgen;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.resonance.tools.worldgen.mixin.DimensionSettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldGenSettings;

import java.io.IOException;

/** 1.19.2 内置客户端新建存档时只带上预设内的维度。保留原预设和其他模组，再补齐缺失的谐振界 */
public final class ValleyDimension implements ModInitializer {
    private static final ResourceLocation FILE = new ResourceLocation("sapphirelogic", "dimension/resonance.json");

    /** 在原版创建各世界之前检查一次，读档时已有的维度不会重复添加 */
    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(ValleyDimension::prepare);
    }

    /** 不改动已冻结的注册表，复制每个已登记的维度及其原有存档标记 */
    private static void prepare(MinecraftServer server) {
        var settings = server.getWorldData().worldGenSettings();
        var previous = settings.dimensions();
        var key = WorldGenSettings.levelToLevelStem(Passage.VALLEY);
        if (previous.get(key) != null) {
            return;
        }
        var next = new MappedRegistry<LevelStem>(Registry.LEVEL_STEM_REGISTRY, previous.lifecycle(), null);
        for (var entry : previous.entrySet()) {
            var world = entry.getValue();
            next.register(entry.getKey(), world, previous.lifecycle(world));
        }
        next.register(key, read(server), Lifecycle.stable());
        ((DimensionSettings) (Object) settings).sapphirelogicDimensions(next.freeze());
    }

    /** 使用当前世界已经读入的群系、噪声和维度类型，数据包覆盖仍然生效 */
    private static LevelStem read(MinecraftServer server) {
        var reader = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        try (var stream = server.getResourceManager().openAsReader(FILE)) {
            var settings = JsonParser.parseReader(stream);
            return LevelStem.CODEC.parse(reader, settings).getOrThrow(false, System.err::println);
        } catch (IOException error) {
            throw new IllegalStateException("无法读取谐振界配置 " + FILE, error);
        }
    }
}
