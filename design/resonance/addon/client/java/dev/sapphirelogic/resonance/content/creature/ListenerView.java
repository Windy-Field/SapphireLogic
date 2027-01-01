package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.resonance.tools.model.ModelSkin;
import dev.sapphirelogic.resonance.tools.station.StationTrails;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** 一只报务员的收音盘、铜甲和电报码共用同一个服务端起拍时刻 */
public final class ListenerView extends MobRenderer<Listener, ListenerView.Pose, ListenerModel> {
    private static final Identifier ID = Identifier.parse("sapphirelogic_resonance:listener");

    private final Map<Listener, ListenerWalk> walks = new WeakHashMap<>();

    /** 渲染阶段只使用提取过的数据，不持有整个世界或玩家对象 */
    public static final class Pose extends LivingEntityRenderState {
        public Phase phase = Phase.SLEEP;
        public StationSignal call = StationSignal.SILENT;
        public float age;
        public float closing = 100;
        public float recoil = 100;
        public Vec3 leftHook = Vec3.ZERO;
        public Vec3 rightHook = Vec3.ZERO;
        public int gripSide;
        public int releaseAt = RescueHook.STRIKE;
        public final double[] across = new double[ListenerLeg.COUNT];
        public final double[] along = new double[ListenerLeg.COUNT];
        public final float[] lift = new float[ListenerLeg.COUNT];

        /** 手册和刚进入视野的机器先从六足自然站姿开始 */
        public Pose() {
            for (int index = 0; index < ListenerLeg.COUNT; index = index + 1) {
                across[index] = ListenerLeg.restX(index);
                along[index] = ListenerLeg.restZ(index);
            }
        }

        /** 求救不停地循环，普通来报和停机时的最后一封只发一次 */
        float signalTime() {
            if (phase == Phase.DISTRESS) {
                return age % StationSignal.SOS.cycle();
            }
            return age;
        }

        /** 只有真正发报时才敲动胸锤 */
        boolean tapping() {
            if (phase == Phase.DEFEAT) {
                return age < ListenerEffects.LAST_SIGNAL;
            }
            return phase == Phase.CALL || phase == Phase.DISTRESS || phase == Phase.REPLY;
        }
    }

    /** 脚下阴影按整机缩放前的尺寸设置 */
    private ListenerView(EntityRendererProvider.Context context) {
        super(context, new ListenerModel(), 1.1F);
        addLayer(new Lamps(this));
    }

    /** 注册机身和不依赖粒子设置的场地预警 */
    public static void register() {
        EntityRendererProvider<Listener> factory = ListenerView::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ID, factory);
        StationTrails.register();
    }

    /** 每个渲染器保留一份姿势快照 */
    @Override
    public Pose createRenderState() {
        return new Pose();
    }

    /** 中途进入场地也显示相同的一封来报，停机时不用原版的侧翻姿势 */
    @Override
    public void extractRenderState(Listener boss, Pose state, float partialTicks) {
        super.extractRenderState(boss, state, partialTicks);
        state.phase = boss.phase();
        state.age = boss.poseTicks() + partialTicks;
        state.call = boss.question();
        state.closing = boss.closingTicks() + partialTicks;
        state.recoil = 100;
        state.gripSide = boss.hooks.gripSide();
        state.releaseAt = boss.hooks.releaseAt();
        state.leftHook = Vec3.ZERO;
        state.rightHook = Vec3.ZERO;
        if (state.phase == Phase.DODGE && state.age >= RescueHook.AIM) {
            locateHooks(boss, state, partialTicks);
        }
        if (boss.shots.count() > 0) {
            state.recoil = boss.level().getGameTime() - boss.shots.start() + partialTicks;
        }
        ListenerWalk walk = walks.get(boss);
        if (walk == null) {
            walk = new ListenerWalk();
            walks.put(boss, walk);
        }
        walk.follow(state);
        if (state.phase == Phase.DEFEAT) {
            state.call = StationSignal.SOS;
            state.deathTime = 0;
            state.hasRedOverlay = state.age < 4;
        }
    }

    /** 命中前保持各自的落点，命中后只让抓住玩家的那一只跟随身体 */
    private void locateHooks(Listener boss, Pose state, float partialTicks) {
        state.leftHook = boss.hooks.offset(RescueHook.LEFT);
        state.rightHook = boss.hooks.offset(RescueHook.RIGHT);
        if (boss.hooks.heldPlayer() < 0) {
            return;
        }
        var player = boss.level().getEntity(boss.hooks.heldPlayer());
        if (player == null) {
            return;
        }
        Vec3 contact = player.getPosition(partialTicks).subtract(boss.getPosition(partialTicks));
        if (state.gripSide == RescueHook.LEFT) {
            state.leftHook = contact;
        } else {
            state.rightHook = contact;
        }
    }

    /** 收音盘与腕座伸出原版碰撞箱，转动镜头时仍要保留屏幕边缘的零件 */
    @Override
    protected AABB getBoundingBoxForCulling(Listener boss, float partialTicks) {
        Vec3 origin = boss.getPosition(partialTicks);
        AABB box = ListenerModel.visibleBounds(boss.getScale()).move(origin);
        if (boss.phase() != Phase.DODGE || boss.poseTicks() < RescueHook.AIM) {
            return box;
        }
        for (int side : ListenerFrame.SIDES) {
            Vec3 point = origin.add(boss.hooks.offset(side));
            box = box.minmax(AABB.ofSize(point, 5, 6, 5));
        }
        // 目标被拉下高台时，接触点也跟着下降
        if (boss.hooks.heldPlayer() >= 0) {
            var player = boss.level().getEntity(boss.hooks.heldPlayer());
            if (player != null) {
                box = box.minmax(player.getInterpolatedBoundingBox(partialTicks).inflate(2));
            }
        }
        return box;
    }

    /** 露出核心时蓝晶发亮，铜件仍保留原来的阴影 */
    @Override
    public Identifier getTextureLocation(Pose state) {
        return ModelSkin.LISTENER.select(state.phase == Phase.OPEN || state.phase == Phase.DISTRESS || state.closing < 6);
    }

    /** 保证夜间也能看清八个孔位 */
    @Override
    protected int getBlockLightLevel(Listener boss, BlockPos pos) {
        return Math.max(7, super.getBlockLightLevel(boss, pos));
    }

    /** 沿用原版发光层，夜里只补亮灯丝、拾音针和露出的晶核 */
    private static final class Lamps extends EyesLayer<Pose, ListenerModel> {
        private static final Identifier LIGHTS = ID.withPath("textures/entity/listener_lights.png");

        /** 与机身共用同一个姿态快照，亮点跟着转动的关节移动 */
        Lamps(ListenerView parent) {
            super(parent);
        }

        /** 使用亮部贴图，不需要照亮周围的世界方块 */
        @Override
        public RenderType renderType() {
            return RenderTypes.eyes(LIGHTS);
        }
    }
}
