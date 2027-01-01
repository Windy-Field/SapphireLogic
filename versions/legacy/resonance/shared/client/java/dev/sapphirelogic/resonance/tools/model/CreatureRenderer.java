package dev.sapphirelogic.resonance.tools.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** 在旧版一次渲染回调中完成姿态采样和模型绘制，沿用各个角色的原始动画 */
public abstract class CreatureRenderer<T extends Mob, S extends CreaturePose, M extends AnimatedModel<S>>
        extends EntityRenderer<T> implements DisplayCatalog.Preview {
    private final M shape;

    /** 只在资源重载时建立实体模型 */
    protected CreatureRenderer(EntityRendererProvider.Context context, M shape, float shadow) {
        super(context);
        this.shape = shape;
        shadowRadius = shadow;
    }

    /** 每一种生物有自己需要的动作参数 */
    protected abstract S createRenderState();

    /** 选择普通、发光或开甲材质 */
    public abstract ResourceLocation getTextureLocation(S state);

    /** 原版查询材质时不依赖之前绘制的是哪名角色 */
    @Override
    public ResourceLocation getTextureLocation(T mob) {
        S state = createRenderState();
        extractRenderState(mob, state, 0);
        return getTextureLocation(state);
    }

    /** 记录实体本帧位置、转向和行走进度，关节之间共用同一份时间 */
    protected void extractRenderState(T mob, S state, float delta) {
        var point = mob.getPosition(delta);
        state.x = point.x;
        state.y = point.y;
        state.z = point.z;
        state.ageInTicks = mob.tickCount + delta;
        state.bodyRot = Mth.rotLerp(delta, mob.yBodyRotO, mob.yBodyRot);
        state.yRot = Mth.wrapDegrees(Mth.rotLerp(delta, mob.yHeadRotO, mob.yHeadRot) - state.bodyRot);
        state.xRot = mob.getViewXRot(delta);
        state.scale = mob.getScale();
        state.walkAnimationPos = mob.walkAnimation.position(delta);
        state.walkAnimationSpeed = mob.walkAnimation.speed(delta);
        state.hasRedOverlay = mob.hurtTime > 0 || mob.deathTime > 0;
        if (mob.deathTime > 0) {
            state.deathTime = mob.deathTime + delta;
        }
    }

    /** 默认检查碰撞箱，携带长钩和大型机械臂的守卫可扩大可见范围 */
    protected AABB getBoundingBoxForCulling(T mob, float delta) {
        return mob.getBoundingBox().inflate(0.5);
    }

    /** 将正在飞行的钩爪计入视野判断 */
    @Override
    public boolean shouldRender(T mob, Frustum view, double x, double y, double z) {
        if (!mob.shouldRender(x, y, z)) {
            return false;
        }
        return view.isVisible(getBoundingBoxForCulling(mob, 1));
    }

    /** 原版处理名牌和阴影，本模块负责机械动作 */
    @Override
    public void render(T mob, float yaw, float delta, PoseStack stack, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, delta, stack, buffers, light);
        if (!mob.isInvisible()) {
            S state = createRenderState();
            extractRenderState(mob, state, delta);
            state.lightCoords = light;
            draw(state, stack, buffers);
        }
    }

    /** 登记时已经按实体类型匹配了姿态和模型 */
    @Override
    @SuppressWarnings("unchecked")
    public void preview(CreaturePose state, PoseStack stack, MultiBufferSource buffers) {
        draw((S) state, stack, buffers);
    }

    /** 按原版模型的脚底基准翻转坐标，单独绘制眼灯时沿用同一组关节 */
    private void draw(S state, PoseStack stack, MultiBufferSource buffers) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - state.bodyRot));
        if (state.deathTime > 0) {
            float progress = Mth.clamp(state.deathTime / 20, 0, 1);
            stack.mulPose(Axis.ZP.rotationDegrees(90 * Mth.sqrt(progress)));
        }
        stack.scale(-state.scale, -state.scale, state.scale);
        stack.translate(0, -1.501F, 0);
        shape.setupAnim(state);
        int overlay = OverlayTexture.pack(0, state.hasRedOverlay);
        var skin = RenderType.entityCutoutNoCull(getTextureLocation(state));
        shape.root().render(stack, buffers.getBuffer(skin), state.lightCoords, overlay);
        ResourceLocation glow = lights();
        if (glow != null) {
            var eyes = buffers.getBuffer(RenderType.eyes(glow));
            shape.root().render(stack, eyes, 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
        stack.popPose();
    }

    /** 普通生物没有单独的自发光层 */
    protected ResourceLocation lights() {
        return null;
    }
}
