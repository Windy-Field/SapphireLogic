package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.content.ValleyModule;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemDefinition;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** 每台机械提供自己的工作单元和配方，公共部分只负责属性与注册 */
public abstract class MachineModule implements ValleyModule, PlacedBlockFactory {
    public final String id;
    private final String chinese;
    private final String english;
    private final int order;
    private MachineBlock block;
    private BlockEntityType<MachineEntity> type;

    /** 记录物品名、双语名称和在机器组中的位置 */
    protected MachineModule(String id, String chinese, String english, int order) {
        this.id = id;
        this.chinese = chinese;
        this.english = english;
        this.order = order;
    }

    /** 机器共用铜质外壳，用镐回收，活塞不会挤走正在工作的设备 */
    @Override
    public final void define(BlockCatalog catalog) {
        var definition = catalog.add(id + ".png", chinese, english);
        definition.item.inSection(CreativeSection.MACHINES, order);
        describeItem(definition.item);
        definition.strength(3.0F, 6.0F);
        definition.sound(BlockDefinition.Sound.COPPER);
        definition.noOcclusion();
        definition.noMobSpawning();
        definition.noRedstoneConduction();
        definition.pistonProof();
        definition.createWith(this);
    }

    /** 有特殊操作的机型可以在背包里显示说明，普通机器保持原样 */
    protected void describeItem(ItemDefinition item) {
    }

    /** 尺寸和端口可由具体的方块类定制 */
    @Override
    public MachineBlock create(BlockBehaviour.Properties properties) {
        block = buildBlock(properties.requiresCorrectToolForDrops());
        return block;
    }

    /** 一般机器使用完整的外壳 */
    protected MachineBlock buildBlock(BlockBehaviour.Properties properties) {
        return new MachineBlock(this, properties);
    }

    /** 为每一台放置在世界里的机器建立独立记录 */
    protected abstract MachineEntity createUnit(BlockPos pos, BlockState state);

    /** 方块已经注册，此时才可以生成该方块专用的实体类型 */
    @Override
    public void bind() {
        var entity = new BlockEntityType<MachineEntity>(this::createUnit, Set.of(block));
        type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ValleyBlocks.id(id), entity);
    }

    /** 方块和工作单元共用一个类型，用于原版存档与网络同步 */
    public BlockEntityType<MachineEntity> type() {
        return type;
    }
}
