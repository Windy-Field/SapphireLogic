package dev.sapphirelogic.tools.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

import java.util.Locale;

/** 将清单里的设置分组交给原版方块，新增普通方块无需修改这里 */
final class BlockProperties {
    /** 把当前方块的属性写入独立的原版配置 */
    static void apply(BlockBehaviour.Properties properties, BlockDefinition block) {
        properties.friction(block.friction);
        properties.speedFactor(block.speed);
        properties.jumpFactor(block.jump);
        properties.bounceRestitution(block.bounce);
        properties.fallDistanceReduction(block.cushioning);
        properties.pushReaction(PushReaction.valueOf(block.piston.name()));
        applySound(properties, block.sound);
        applyEnvironment(properties, block);
        if (block.getPickaxe() != BlockDefinition.Pickaxe.NONE) {
            properties.requiresCorrectToolForDrops();
        }
        if (!block.dropsSelf()) {
            properties.noLootTable();
        }
    }

    /** 将声音选项转为原版音效组的注册键，静音时直接关闭音效 */
    private static void applySound(BlockBehaviour.Properties properties, BlockDefinition.Sound sound) {
        if (sound == BlockDefinition.Sound.SILENT) {
            properties.noSound();
            return;
        }
        String name = sound.name().toLowerCase(Locale.ROOT);
        Identifier id = Identifier.withDefaultNamespace(name);
        ResourceKey<BlockSoundSet> key = ResourceKey.create(Registries.BLOCK_SOUND_SET, id);
        properties.sound(key);
    }

    /** 逐项设置碰撞、遮挡、粒子以及与周围环境的互动 */
    private static void applyEnvironment(BlockBehaviour.Properties properties, BlockDefinition block) {
        if (block.noCollision) {
            properties.noCollision();
        }
        if (block.noOcclusion) {
            properties.noOcclusion();
        }
        if (block.noParticles) {
            properties.noTerrainParticles();
        }
        if (block.replaceable) {
            properties.replaceable();
        }
        if (block.ignitedByLava) {
            properties.ignitedByLava();
        }
        if (block.noSpawning) {
            properties.isValidSpawn(new PreventSpawning());
        }
        if (block.noConduction) {
            properties.isRedstoneConductor(new PreventConduction());
        }
    }

    /** 禁用这个方块作为普通生物的生成表面 */
    private static class PreventSpawning implements BlockBehaviour.StateArgumentPredicate<EntityType<?>> {
        /** 【接口固定】无论位置和生物类型，都拒绝本次表面检查 */
        @Override
        public boolean test(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
            return false;
        }
    }

    /** 关闭这个方块的红石传导 */
    private static class PreventConduction implements BlockBehaviour.StatePredicate {
        /** 【接口固定】任意位置的这种方块都不作为红石导体 */
        @Override
        public boolean test(BlockState state, BlockGetter level, BlockPos pos) {
            return false;
        }
    }
}
