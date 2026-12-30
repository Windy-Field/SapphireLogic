package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.model.ModelSkin;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/** 钟摆巨像独用的铜甲材质和动作参数。野生动物和其他守卫不必了解它的节拍与锁扣 */
public final class ColossusView extends MobRenderer<PendulumColossus, ColossusView.Pose, PendulumModel> {
    private static final String MOD = "sapphirelogic_resonance";
    private static final float SHADOW = 1.58F;
    private static final int MIN_LIGHT = 6;
    private static final int CORE_LIGHT = 12;

    /** 游戏和手册都使用相同的姿势，渲染时不会访问世界中的实体 */
    public static final class Pose extends LivingEntityRenderState {
        public Phase clock = Phase.SLEEP;
        public float poseTime;
        public int beatLength = PendulumColossus.NORMAL_BEAT;
        public int savedBeat;
        public int brokenLocks;

        /** 指针回到空拍或巨像被反击时，甲片展开露出亮蓝色的内芯 */
        boolean open() {
            return clock == Phase.OPEN || clock == Phase.STALLED
                    || clock == Phase.DEFEAT && poseTime < ColossusEffects.STOP;
        }
    }

    /** 模型按自身比例制作，实际大小和眼高由游戏的体型属性决定 */
    private ColossusView(EntityRendererProvider.Context context) {
        super(context, new PendulumModel(), SHADOW);
    }

    /** 只替换钟摆巨像自己的绘制入口 */
    public static void register() {
        Identifier id = Identifier.fromNamespaceAndPath(MOD, "pendulum_colossus");
        EntityRendererProvider<PendulumColossus> factory = ColossusView::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, id, factory);
    }

    /** 每一尊巨像都有独立的关节状态 */
    @Override
    public Pose createRenderState() {
        return new Pose();
    }

    /** 直接沿用服务端同步的拍长，半血后摆锤和钟声一起加快 */
    @Override
    public void extractRenderState(PendulumColossus boss, Pose state, float partialTicks) {
        super.extractRenderState(boss, state, partialTicks);
        state.clock = boss.phase();
        state.poseTime = boss.poseTicks() + partialTicks;
        state.beatLength = boss.period();
        state.savedBeat = boss.savedBeat();
        state.brokenLocks = boss.brokenLocks();
        if (state.clock == Phase.DEFEAT) {
            // 让机身围绕脚座停摆，盖掉原版的侧翻动画
            state.deathTime = 0;
            state.hasRedOverlay = state.poseTime < 4;
        }
    }

    /** 手册与战斗都用相同的材质切换，暗色铜壳不会随蓝晶同时变白 */
    @Override
    public Identifier getTextureLocation(Pose state) {
        return ModelSkin.COPPER.select(state.open());
    }

    /** 只补足夜间照明，白天保留模型各个朝向的明暗差 */
    @Override
    protected int getBlockLightLevel(PendulumColossus boss, BlockPos pos) {
        int floor = MIN_LIGHT;
        if (boss.isBright()) {
            floor = CORE_LIGHT;
        }
        return Math.max(floor, super.getBlockLightLevel(boss, pos));
    }
}
