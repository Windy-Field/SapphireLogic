package dev.sapphirelogic.resonance.tools.plant;

import dev.sapphirelogic.resonance.tools.content.ValleyModule;
import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.PlacedBlockFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 栽培植物共用采收与注册流程，物种负责选择自己的生长条件和加工方法 */
public abstract class PlantModule implements ValleyModule, PlacedBlockFactory {
    protected final String name;
    private final String chinese;
    private final String english;
    private final int order;

    /** 登记这株植物的名称和在材料组中的顺序 */
    protected PlantModule(String name, String chinese, String english, int order) {
        this.name = name;
        this.chinese = chinese;
        this.english = english;
        this.order = order;
    }

    /** 移栽后仍从幼苗开始，背包物品与自然生成的植物共用同一个注册名 */
    @Override
    public final void define(BlockCatalog catalog) {
        var plant = catalog.add(name + ".png", chinese, english);
        plant.item.inSection(CreativeSection.PLANTS, order);
        plant.sound(BlockDefinition.Sound.GRASS);
        plant.strength(0, 0);
        plant.noCollision();
        plant.noRedstoneConduction();
        plant.breaksWhenPushed();
        plant.createWith(this);
    }

    /** 仅在游戏实际启动时绑定随机刻与方块亮度 */
    @Override
    public final Block create(BlockBehaviour.Properties properties) {
        properties.randomTicks();
        properties.offsetType(BlockBehaviour.OffsetType.XZ);
        properties.lightLevel(this::light);
        return new WildCrop(properties, this);
    }

    /** 默认植物不会发光 */
    protected int light(BlockState state) {
        return 0;
    }

    /** 返回平均需要多少次随机刻生长一级，零表示当前条件不适合生长 */
    protected abstract int growthInterval(Level level, BlockPos pos);
}
