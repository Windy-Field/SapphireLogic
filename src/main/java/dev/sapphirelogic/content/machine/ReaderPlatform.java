package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemPropertyFactory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.Set;

/** 新版在构造物品和方块之前就要提供注册键 */
final class ReaderPlatform {
    /** 存放纸带的机器不能被活塞推走 */
    static ReaderBlock createReader(Identifier id) {
        BlockBehaviour.Properties settings = BlockBehaviour.Properties.of();
        settings.setId(ResourceKey.create(Registries.BLOCK, id));
        settings.strength(3.0F, 6.0F);
        settings.sound(BlockSoundSets.COPPER);
        settings.requiresCorrectToolForDrops();
        settings.pushReaction(PushReaction.IMMOVEABLE);
        return new ReaderBlock(settings);
    }

    /** 方块物品沿用放置后的名称 */
    static Item.Properties properties(ItemDefinition description, Identifier id) {
        Item.Properties settings = ItemPropertyFactory.create(description);
        settings.setId(ResourceKey.create(Registries.ITEM, id));
        if (description.textureFolder().equals("block")) {
            settings.useBlockDescriptionPrefix();
        }
        return settings;
    }

    /** 限定读带机实体可使用的方块 */
    static BlockEntityType<ReaderEntity> createEntity(ReaderBlock block) {
        return new BlockEntityType<>(ReaderEntity::new, Set.of(block));
    }
}
