package dev.sapphirelogic.resonance.content.travel;

import dev.sapphirelogic.resonance.tools.travel.AltarEffects;
import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 门芯负责检查周围的装置，踩上去之后才由服务端开始蓄能 */
public final class ResonanceCore extends Block {
    /** 使用镐回收，方便把在家调好的装置搬到遗迹 */
    public ResonanceCore(Properties properties) {
        super(properties.requiresCorrectToolForDrops());
    }

    /** 空手右键只提示第一个缺失部件，避免反复发送整张材料清单 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player.isSpectator() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer traveler) {
            String problem = AltarPattern.problem(level, pos);
            if (level.dimension() != Level.OVERWORLD && level.dimension() != Passage.VALLEY) {
                problem = "missing";
            } else if (problem.isEmpty()) {
                problem = "stand";
            }
            AltarEffects.tell(traveler, problem);
        }
        return InteractionResult.SUCCESS;
    }
}
