package dev.sapphirelogic.tools.wire;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.Orientation;

/** 集中处理当前版本的注册、材质和游戏回调，普通粉线与交叉线使用相同的更新顺序 */
abstract class WirePlatform extends Block {
    /** 两种线路都沿用基础粉线的硬度、透光与活塞规则 */
    WirePlatform(BlockBehaviour.Properties settings) {
        super(settings);
    }

    /** 保留原版粉末被活塞推动时掉落的行为，发光判断交给共用的外观设置 */
    static BlockBehaviour.Properties prepare(BlockBehaviour.Properties settings) {
        settings.pushReaction(PushReaction.POPPED);
        settings.emissiveRendering(SapphireDustAppearance::lit);
        return settings;
    }

    /** 只给正在查看接线柱的玩家显示读数 */
    static void show(ServerPlayer user, Component hint) {
        user.sendOverlayMessage(hint);
    }

    /** 中键按这一格的实际结构取物，盖板上的粉线仍和盖板共用一个选框 */
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean copyData) {
        if (WireCover.present(state)) {
            return WireCover.item();
        }
        return new ItemStack(asItem());
    }

    /** 各版本创建物品碎屑需要的参数不同，统一在这里转换 */
    static ItemParticleOption fragments(ItemStack stack) {
        return new ItemParticleOption(ParticleTypes.ITEM, stack.getItem());
    }

    /** 用当前版本的颜色格式创建蓝晶粒子 */
    static DustParticleOptions grain() {
        return new DustParticleOptions(0xFF369FFF, 0.55F);
    }

    /** 各版本都从相同的模组命名空间读取隔离和联动标签 */
    static TagKey<Block> blockTag(String name) {
        var id = Identifier.tryParse(SapphireLogic.MOD_ID + ":" + name);
        return TagKey.create(Registries.BLOCK, id);
    }

    /** 只注册世界中的方块，原有的蓝晶粉仍是唯一的铺线物品 */
    static CrossingBlock registerCrossing() {
        var id = Identifier.tryParse("sapphirelogic:wire_crossing");
        var key = ResourceKey.create(Registries.BLOCK, id);
        var settings = BlockBehaviour.Properties.of();
        settings.setId(key);
        settings = SapphireWireFactory.settings(settings);
        Block dust = BuiltInRegistries.BLOCK.getValue(Identifier.tryParse("sapphirelogic:sapphire_dust"));
        CrossingBlock block = new CrossingBlock(settings, dust);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        return block;
    }

    /** 复用原版红石粉的支撑判定，漏斗等特殊表面也能铺线 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Blocks.REDSTONE_WIRE.defaultBlockState().canSurvive(level, pos);
    }

    /** 邻居变化时重算电平，交叉点的两路信号分别采样 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
                                   Orientation orientation, boolean moved) {
        WireNetwork.updateNow(level, pos);
    }

    /** 失去支撑后由原版统一处理整格掉落 */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
                                     BlockPos pos, Direction side, BlockPos neighborPos,
                                     BlockState neighbor, RandomSource random) {
        return WireLayout.refresh(state, level, pos);
    }

    /** 拆除后检查两端是否仍有电源 */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        WireNetwork.updateAround(level, pos);
    }

    /** 只在服务端结算触电，避免客户端重复扣血和播放粒子 */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effects, boolean moving) {
        if (level instanceof ServerLevel server) {
            WireShock.touch(server, pos, state, entity);
        }
    }
}
