package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

/** 同步体色变化的开关，让客户端直接读结果，避免重复检测电路 */
public abstract class ValeAnimal extends PathfinderMob implements Markings {
    private static final EntityDataAccessor<Boolean> BRIGHT =
            SynchedEntityData.defineId(ValeAnimal.class, EntityDataSerializers.BOOLEAN);

    /** 使用原版寻路和受伤处理 */
    protected ValeAnimal(EntityType<? extends ValeAnimal> type, Level level) {
        super(type, level);
    }

    /** 地面动物共用避水、跟随手中物品和闲逛行为 */
    protected void groundGoals(Predicate<ItemStack> lure) {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new TemptGoal(this, 1.12, lure, false, 1.65));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    /** 草食动物和昆虫会留在原处，离开视距后仍能再次遇到 */
    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    /** 新实体先使用普通颜色 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(BRIGHT, false);
    }

    /** 判断是否应绘制亮色花纹 */
    public boolean isBright() {
        return entityData.get(BRIGHT);
    }

    /** 服务端根据物种的行为更新颜色 */
    protected void setBright(boolean active) {
        entityData.set(BRIGHT, active);
    }
}
