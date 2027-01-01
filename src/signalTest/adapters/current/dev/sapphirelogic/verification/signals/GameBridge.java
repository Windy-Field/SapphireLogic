package dev.sapphirelogic.verification.signals;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.ChunkPos;

/** 当前版本的测试入口。只在独立的 Fabric 测试服务器运行 */
public final class GameBridge {
    /** 抗性提升五级会挡住普通伤害，用它检查每个版本的触电能否穿透减伤 */
    static void resist(Mob mob) {
        mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 4));
    }

    /** 空白模板用于启动测试，真实电路在单独的测试区构建 */
    @GameTest(maxTicks = 12000)
    public void signals(GameTestHelper game) {
        Experiment experiment = new Experiment(game);
        ProgressCheck progress = new ProgressCheck(game);
        progress.verify(game);
        game.onEachTick(experiment);
    }

    /** 触电验证只用原版牛和铁傀儡，避免测试世界依赖附加模组 */
    static Mob subject(ServerLevel level, boolean golem) {
        if (golem) {
            return EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
        }
        return EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
    }

    /** 按注册名查找电路方块 */
    static Block block(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("sapphirelogic", name);
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    /** 区块编号使用各版本提供的原生打包方法 */
    static long chunkKey(BlockPos pos) {
        return ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** 模拟玩家拉动已有的拉杆，不直接向目标门写入电平 */
    static void pull(ServerLevel level, BlockPos pos) {
        LeverBlock lever = (LeverBlock) level.getBlockState(pos).getBlock();
        lever.pull(level.getBlockState(pos), level, pos, null);
    }

    /** 触发真实按钮，验证原有的脉冲时长 */
    static void press(ServerLevel level, BlockPos pos) {
        ButtonBlock button = (ButtonBlock) level.getBlockState(pos).getBlock();
        button.press(level.getBlockState(pos), level, pos, null);
    }
}
