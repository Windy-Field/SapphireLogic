package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.content.plant.AmberReed;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.Harvestable;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 芦背龟背上常挂芦穗，受到攻击会缩进壳中，平静时可以用刷子梳理 */
public final class Reedback extends ValeAnimal implements Harvestable {
    private static final Family FAMILY = new Family("reedback", 1.04F, 0.69F, 0.36F);
    private static final int REED_INTERVAL = 4800;
    private static final int HIDE_TICKS = 80;
    private static final EntityDataAccessor<Long> READY_AT =
            SynchedEntityData.defineId(Reedback.class, EntityDataSerializers.LONG);
    private int hiding;

    /** 保留原版地面行走和浅水浮游行为 */
    public Reedback(EntityType<Reedback> type, Level level) {
        super(type, level);
    }

    /** 只在苇泽的动物刷怪表中出现 */
    public static void register() {
        FAMILY.register(Reedback::new, 18, 0.13);
    }

    /** 同步一次再生时刻即可，生长期间不必每刻发包 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(READY_AT, 0L);
    }

    /** 芦穗长好前模型和刷子都使用同一条判断 */
    @Override
    public boolean hasHarvest() {
        return level().getGameTime() >= entityData.get(READY_AT);
    }

    /** 手持琥珀芦能引导芦背龟，刷毛不需要击杀它 */
    @Override
    protected void registerGoals() {
        groundGoals(Reedback::likes);
    }

    /** 受伤后缩壳四秒，此时外壳能挡住飞来的箭 */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (hiding > 0 && source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            playSound(SoundEvents.SHIELD_BLOCK, 0.6F, 1.35F);
            return false;
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            hiding = HIDE_TICKS;
            setBright(true);
        }
        return hurt;
    }

    /** 缩壳时停下寻路，不改变原版的水流推动和重力 */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (hiding > 0) {
            getNavigation().stop();
            setSpeed(0);
            hiding = hiding - 1;
            if (hiding == 0) {
                setBright(false);
            }
        }
    }

    /** 同一只龟每次长好新芦穗后可取得一株，工具耐久只在成功时扣除 */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        var brush = player.getItemInHand(hand);
        if (!brush.is(Items.BRUSH) || hiding > 0 || !hasHarvest()) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel server) {
            var reed = BuiltInRegistries.ITEM.getValue(ValleyBlocks.id(AmberReed.ID));
            spawnAtLocation(server, reed);
            brush.hurtAndBreak(1, player, hand);
            entityData.set(READY_AT, level().getGameTime() + REED_INTERVAL);
            playSound(SoundEvents.BRUSH_GENERIC, 0.8F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    /** 认出玩家拿着的本地芦穗 */
    private static boolean likes(ItemStack stack) {
        return stack.is(BuiltInRegistries.ITEM.getValue(ValleyBlocks.id(AmberReed.ID)));
    }

    /** 记住重新长出芦穗的时间，防止读档重置 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("ReedsReady", entityData.get(READY_AT));
        output.putInt("Hiding", hiding);
    }

    /** 在区块恢复时按剩余时间决定是否缩壳 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(READY_AT, input.getLongOr("ReedsReady", 0));
        hiding = Math.clamp(input.getIntOr("Hiding", 0), 0, HIDE_TICKS);
        setBright(hiding > 0);
    }
}
