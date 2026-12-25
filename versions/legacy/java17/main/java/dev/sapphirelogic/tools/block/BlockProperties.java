package dev.sapphirelogic.tools.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;


/** 将清单里的设置分组交给原版方块，新增普通方块无需修改这里 */
final class BlockProperties {
    /** 把当前方块的属性写入独立的原版配置 */
    static void apply(BlockBehaviour.Properties properties, BlockDefinition block) {
        properties.friction(block.friction);
        properties.speedFactor(block.speed);
        properties.jumpFactor(block.jump);
        applySound(properties, block.sound);
        applyEnvironment(properties, block);
        if (block.getPickaxe() != BlockDefinition.Pickaxe.NONE) {
            properties.requiresCorrectToolForDrops();
        }
        if (!block.dropsSelf()) {
            properties.noLootTable();
        }
    }

    /** 按清单中的声音名称查找游戏自带的声音常量 */
    private static void applySound(BlockBehaviour.Properties properties, BlockDefinition.Sound sound) {
        switch (sound) {
            case STONE:
                properties.sound(SoundType.STONE);
                break;
            case METAL:
                properties.sound(SoundType.METAL);
                break;
            case WOOD:
                properties.sound(SoundType.WOOD);
                break;
            case GLASS:
                properties.sound(SoundType.GLASS);
                break;
            case GRASS:
                properties.sound(SoundType.GRASS);
                break;
            case WOOL:
                properties.sound(SoundType.WOOL);
                break;
            case SAND:
                properties.sound(SoundType.SAND);
                break;
            case SNOW:
                properties.sound(SoundType.SNOW);
                break;
            case SLIME_BLOCK:
                properties.sound(SoundType.SLIME_BLOCK);
                break;
            case HONEY_BLOCK:
                properties.sound(SoundType.HONEY_BLOCK);
                break;
            case COPPER:
                properties.sound(SoundType.COPPER);
                break;
            case SILENT:
                throw new IllegalArgumentException("当前游戏版本不支持此静音配置");
        }
    }

    /** 逐项设置碰撞、遮挡、粒子以及与周围环境的互动 */
    private static void applyEnvironment(BlockBehaviour.Properties properties, BlockDefinition block) {
        if (block.noCollision) {
            properties.noCollission();
        }
        if (block.noOcclusion) {
            properties.noOcclusion();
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
