package dev.sapphirelogic.resonance.tools.worldgen.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerFunctionLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.Set;

/** 旧命令方块仍能调用四个传送入口，补全列表只展示实际存在的短名称 */
@Mixin(ServerFunctionLibrary.class)
abstract class OldFunctionMixin {
    @Unique
    private static final Set<String> SAPPHIRE_ROUTES = Set.of(
            "resonance/land", "resonance/leave", "resonance/enter", "resonance/computer");

    /** 优先执行整合包提供的同名函数，只在找不到旧入口时查找新函数 */
    @Inject(method = "getFunction", at = @At("RETURN"), cancellable = true)
    private void sapphirelogicFindEntry(Identifier id,
            CallbackInfoReturnable<Optional<CommandFunction<CommandSourceStack>>> result) {
        if (result.getReturnValue().isPresent() || !id.getNamespace().equals("sapphirelogic")) {
            return;
        }
        String path = id.getPath();
        if (SAPPHIRE_ROUTES.contains(path)) {
            String name = path.substring("resonance/".length());
            Identifier current = Identifier.fromNamespaceAndPath(id.getNamespace(), name);
            ServerFunctionLibrary library = (ServerFunctionLibrary) (Object) this;
            result.setReturnValue(library.getFunction(current));
        }
    }
}
