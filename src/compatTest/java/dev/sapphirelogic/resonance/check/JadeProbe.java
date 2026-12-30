package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.DelayBody;
import dev.sapphirelogic.tools.memory.MemoryBoard;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import snownee.jade.impl.Tooltip;
import snownee.jade.impl.WailaClientRegistration;

/** 从 Jade 真实的注册表选出组件，验证它在游戏里能生成非空提示 */
final class JadeProbe {
    /** 检查独立单元和寄存器两端，组合版另外检查加工机 */
    static void check(Minecraft game, boolean combined) {
        var cell = state("sapphirelogic:memory_cell");
        var high = cell.setValue(MemoryBoard.OUTPUT, true);
        verify(game, cell, "Q = 0");
        verify(game, high.setValue(MemoryBoard.LEFT, true), "Q = 1");
        verify(game, high.setValue(MemoryBoard.RIGHT, true), "CLK = 0");
        verify(game, state("sapphirelogic:amethyst_oscillator"), "20");
        var delay = state("sapphirelogic:sapphire_delay");
        verify(game, delay, "1");
        verify(game, delay.setValue(DelayBody.DELAY, 14), "14");
        verify(game, state("sapphirelogic:sapphire_dust"), "0");
        verify(game, state("sapphirelogic:and_gate"), "0");
        verify(game, state("sapphirelogic:sapphire_codec"), "0000");
        verify(game, state("sapphirelogic_resonance:tape_reader"), "");
        if (combined) {
            verify(game, state("sapphirelogic_resonance:resonance_kiln"), "");
            verify(game, state("sapphirelogic_resonance:stone_mill"), "");
        }
    }

    /** 使用当前客户端已有的状态，不依赖服务器安装 Jade */
    private static BlockState state(String id) {
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
        return block.defaultBlockState();
    }

    /** 调用 Jade 的实际提示组件，并核对输出文字和语言键 */
    private static void verify(Minecraft game, BlockState state, String expected) {
        var registration = WailaClientRegistration.instance();
        BlockPos pos = game.player.blockPosition().east(2);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var builder = registration.blockAccessor();
        builder.level(game.level);
        builder.player(game.player);
        builder.hit(hit);
        builder.blockState(state);
        var target = builder.build();
        var components = registration.blockComponentProviders.get(state.getBlock().getClass());
        for (var provider : components) {
            if (!provider.getUid().getNamespace().equals("sapphirelogic")) {
                continue;
            }
            var tooltip = new Tooltip();
            provider.appendTooltip(tooltip, target, null);
            String line = tooltip.getNarration();
            System.out.println("COMPAT JADE " + provider.getUid() + " " + line);
            if (line.isBlank() || !line.contains(expected) || line.contains("sapphirelogic.")) {
                throw new IllegalStateException("Jade 提示错误 " + line);
            }
            return;
        }
        throw new IllegalStateException("Jade 没有找到提示组件 " + state);
    }
}
