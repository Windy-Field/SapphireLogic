package dev.sapphirelogic.resonance.tools.combat;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.Rotations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 没有方块展示实体的版本用六个无碰撞零件组成原来的铜指针 */
public final class ClockHand extends Entity {
    public static final ResourceLocation ID = ValleyBlocks.id("clock_hand");
    private static final EntityDataAccessor<Integer> BLOCK =
            SynchedEntityData.defineId(ClockHand.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Rotations> SIZE =
            SynchedEntityData.defineId(ClockHand.class, EntityDataSerializers.ROTATIONS);
    public static EntityType<ClockHand> type;

    /** 原点在零件中心，指针位置由钟庭已有的机芯更新 */
    private ClockHand(EntityType<ClockHand> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** 只供结构或存档读取，普通命令无法手动召唤 */
    public static void register() {
        EntityType.Builder<ClockHand> builder = EntityType.Builder.of(ClockHand::new, MobCategory.MISC);
        builder.sized(0.1F, 0.1F);
        builder.noSummon();
        builder.clientTrackingRange(10);
        type = Registry.register(Registry.ENTITY_TYPE, ID, builder.build(ID.toString()));
    }

    /** 普通齿轮和中心灯使用同一种同步格式 */
    @Override
    protected void defineSynchedData() {
        entityData.define(BLOCK, Block.getId(Blocks.CUT_COPPER.defaultBlockState()));
        entityData.define(SIZE, new Rotations(1, 1, 1));
    }

    /** 停摆和恢复时只替换轮毂表面 */
    public void setBlockState(BlockState state) {
        entityData.set(BLOCK, Block.getId(state));
    }

    /** 为渲染器提供已同步的原版材质 */
    public BlockState material() {
        return Block.stateById(entityData.get(BLOCK));
    }

    /** 三个分量依次是厚度、长度和宽度 */
    public Rotations size() {
        return entityData.get(SIZE);
    }

    /** 每个零件保存完整方块名，不记录可能随模组顺序变化的数字编号 */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Material", Registry.BLOCK.getKey(material().getBlock()).toString());
        tag.put("Scale", size().save());
    }

    /** 从结构或世界恢复尺寸，坐标和方向由原版处理 */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ResourceLocation name = ResourceLocation.tryParse(tag.getString("Material"));
        if (name != null) {
            setBlockState(Registry.BLOCK.get(name).defaultBlockState());
        }
        var values = tag.getList("Scale", Tag.TAG_FLOAT);
        if (values.size() == 3) {
            entityData.set(SIZE, new Rotations(values));
        }
    }

    /** 旁观者或稍后加入的玩家也要收到正在运行的时针 */
    @Override
    public Packet<?> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
