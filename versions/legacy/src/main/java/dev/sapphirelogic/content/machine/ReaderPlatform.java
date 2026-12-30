package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.ItemPropertyFactory;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 旧版在登记方块和物品时才绑定名称，带容器的方块默认不可推动 */
final class ReaderPlatform {
    /** 机身硬度、工具要求与新版相同 */
    static ReaderBlock createReader(ResourceLocation id) {
        BlockBehaviour.Properties settings = BlockBehaviour.Properties.of();
        settings.strength(3.0F, 6.0F);
        settings.sound(SoundType.COPPER);
        settings.requiresCorrectToolForDrops();
        return new ReaderBlock(settings);
    }

    /** 复用旧版原有物品工厂，让早期版本的创造栏搜索也能找到纸带 */
    static Item.Properties properties(ItemDefinition description, ResourceLocation id) {
        return ItemPropertyFactory.create(description);
    }

    /** 通过 Fabric 的公开构造器关联方块和容器 */
    static BlockEntityType<ReaderEntity> createEntity(ReaderBlock block) {
        return FabricBlockEntityTypeBuilder.create(ReaderEntity::new, block).build();
    }
}
