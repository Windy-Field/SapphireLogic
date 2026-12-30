package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.creature.ValeAnimal;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

/** 铜背甲虫停下时仍有重量，可以帮玩家压住原版压力板 */
public final class Copperback extends ValeAnimal {
    private static final Family FAMILY = new Family("copperback", 0.8F, 0.61F, 0.32F);
    private static final String WAIT_KEY = "Waiting";

    /** 新甲虫在地面自由行动 */
    public Copperback(EntityType<Copperback> type, Level level) {
        super(type, level);
    }

    /** 用铜锭引导甲虫到想要的地点 */
    private static boolean likes(ItemStack stack) {
        return stack.is(Items.COPPER_INGOT);
    }

    /** 空手右键切换停驻，其他物品交还原版处理 */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            setBright(!isBright());
            String message = "message.sapphirelogic_resonance.walk";
            if (isBright()) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                setPersistenceRequired();
                playSound(SoundEvents.COPPER_BULB_TURN_ON, 0.7F, 1.15F);
                message = "message.sapphirelogic_resonance.wait";
            } else {
                playSound(SoundEvents.COPPER_BULB_TURN_OFF, 0.7F, 1.15F);
            }
            player.sendOverlayMessage(Component.translatable(message));
        }
        return InteractionResult.SUCCESS;
    }

    /** 站稳时不容易被路过的玩家推下压力板 */
    @Override
    public boolean isPushable() {
        return !isBright() && super.isPushable();
    }

    /** 登记碰撞箱、生命值和行走速度 */
    public static void register() {
        FAMILY.register(Copperback::new, 12.0, 0.22);
    }

    /** 停驻比跟随优先，但落水时仍可以游上来 */
    @Override
    protected void registerGoals() {
        groundGoals(Copperback::likes);
        goalSelector.addGoal(1, new StayHere());
    }

    /** 存档时记住甲虫是否在等候 */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(WAIT_KEY, isBright());
    }

    /** 读取旧存档时默认可以走动 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setBright(input.getBooleanOr(WAIT_KEY, false));
    }

    /** 暂停主动行走和跳跃，保留重力和玩家交互 */
    private final class StayHere extends Goal {
        /** 使用与寻路目标相同的移动权限，两者不会同时运行 */
        private StayHere() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        /** 水中优先自救 */
        @Override
        public boolean canUse() {
            return isBright() && !isInWater();
        }

        /** 取消停驻前已经规划好的路径 */
        @Override
        public void start() {
            getNavigation().stop();
        }
    }
}
