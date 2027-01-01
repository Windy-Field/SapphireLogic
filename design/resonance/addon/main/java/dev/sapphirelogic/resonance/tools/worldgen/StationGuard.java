package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.content.machine.ReaderBlock;
import dev.sapphirelogic.resonance.content.engineering.LiftStation;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.tools.signal.SapphireButton;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 末班站允许查阅名册、编辑纸带和按发报钮，保护其余建筑与信号源 */
public final class StationGuard extends FixedArenaGuard {
    /** 只在自然生成的末班站生效 */
    private StationGuard() {
        super(ArenaKind.STATION);
    }

    /** 注册一次站台规则 */
    public static void register() {
        ChallengeEdits.add(new StationGuard());
        StationRailUpgrade.register();
    }

    /** 禁止潜行放置方块覆盖控制台，但保留读带机的空手快捷播放 */
    @Override
    boolean usable(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack stack) {
        if (player.isShiftKeyDown() && !stack.isEmpty()) {
            return false;
        }
        if (stack.isEmpty() && level.getBlockEntity(pos) instanceof LiftStation) {
            return true;
        }
        return state.getBlock() instanceof SapphireButton || state.getBlock() instanceof ReaderBlock
                || state.is(Blocks.CHEST);
    }
}
