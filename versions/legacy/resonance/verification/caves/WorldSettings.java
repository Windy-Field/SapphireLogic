package dev.sapphirelogic.resonance.check.mixin;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.18.2 的原版测试服只装入内置注册表。按这一版新建存档的顺序读取附加世界 */
@Mixin(GameTestServer.class)
abstract class WorldSettings {
    /** 复用原版测试的平坦主世界和测试规则，在同一个数据包中读取谐振界 */
    @Inject(method = "method_40377", at = @At("RETURN"), cancellable = true)
    private static void sapphirelogicLoad(ResourceManager resources, DataPackConfig packs,
            CallbackInfoReturnable<Pair<WorldData, RegistryAccess.Frozen>> callback) {
        var original = callback.getReturnValue();
        var world = original.getFirst();
        var before = RegistryOps.create(JsonOps.INSTANCE, original.getSecond());
        var registries = RegistryAccess.builtinCopy();
        var after = RegistryOps.createAndLoad(JsonOps.INSTANCE, registries, resources);
        var settings = world.worldGenSettings();
        var options = new WorldGenSettings(settings.seed(), true, false, settings.dimensions());
        var stored = WorldGenSettings.CODEC.encodeStart(before, options).getOrThrow(false, System.err::println);
        var loaded = WorldGenSettings.CODEC.parse(after, stored).getOrThrow(false, System.err::println);
        var next = new PrimaryLevelData(world.getLevelSettings(), loaded, Lifecycle.stable());
        callback.setReturnValue(Pair.of(next, registries.freeze()));
    }
}
