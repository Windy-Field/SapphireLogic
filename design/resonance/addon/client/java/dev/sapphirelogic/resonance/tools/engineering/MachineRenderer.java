package dev.sapphirelogic.resonance.tools.engineering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Registry;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 分离机壳和活动部件，客户端按实际渲染帧绘制角度，服务器只在启停时同步 */
public abstract class MachineRenderer implements BlockEntityRenderer<MachineEntity, MechanismState> {
    protected static final float DETAIL_SIZE = 1.65F;

    /** 每种设备只声明自己需要绘制的活动零件 */
    protected abstract void draw(Foundry view, MechanismState state);

    /** 资源重载时按机型登记独立渲染器 */
    protected static void bind(String name, BlockEntityRendererProvider<MachineEntity, MechanismState> provider) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ValleyBlocks.id(name), provider);
    }

    /** 每个可见方块都有独立姿态，避免邻近机型共享角度 */
    @Override
    public MechanismState createRenderState() {
        return new MechanismState();
    }

    /** 先把整数时间与帧内小数组合，再把结果缩小到四圈以容纳四比一减速比，避免长时存档丢失精度 */
    @Override
    public void extractRenderState(MachineEntity machine, MechanismState state, float partialTicks,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, camera, cracks);
        state.front = machine.front();
        state.pixelSize = projectedSize(machine, camera);
        state.stage = machine.stage();
        double now = partialTicks;
        if (machine.getLevel() != null) {
            now = now + machine.getLevel().getGameTime();
        }
        state.degrees = (float) (machine.motion().degrees(now) % 1440);
        state.processing = machine instanceof Processor processor && processor.processing();
        state.glide = extension(machine, now);
    }

    /** 超出本格的水轮和闸板必须从全局列表取出，再按整件的边界剔除 */
    @Override
    public boolean shouldRender(MachineEntity machine, Vec3 camera) {
        var pos = machine.getBlockPos();
        double distance = camera.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (distance > getViewDistance() * getViewDistance()) {
            return false;
        }
        var frustum = Minecraft.getInstance().gameRenderer.mainCamera().getCullFrustum();
        return frustum == null || frustum.isVisible(bounds(machine));
    }

    /** 普通机器的活动件不越出机壳，水轮和水闸按真实尺寸扩展 */
    protected AABB bounds(MachineEntity machine) {
        return new AABB(machine.getBlockPos());
    }

    /** 按视野和窗口尺寸估算投影，让望远镜和高分屏保留能辨认的零件 */
    private float projectedSize(MachineEntity machine, Vec3 camera) {
        var game = Minecraft.getInstance();
        var pos = machine.getBlockPos();
        double squared = camera.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        double distance = Math.sqrt(Math.max(1.0, squared));
        float angle = game.gameRenderer.mainCamera().getFov();
        double half = Math.toRadians(Math.max(1, angle)) / 2;
        double viewHeight = 2 * distance * Math.tan(half);
        return (float) (game.getWindow().getHeight() / (16 * viewHeight));
    }

    /** 升降或滑动装置可以额外提交一个伸缩量 */
    protected float extension(MachineEntity machine, double now) {
        return 0;
    }

    /** 所有模型都以朝北的中心为原点，旋转后再逐件绘制 */
    @Override
    public void submit(MechanismState state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        stack.pushPose();
        stack.translate(0.5F, 0.5F, 0.5F);
        stack.rotateDegrees(Axis.YP, 180 - state.front.toYRot());
        draw(new Foundry(stack, collector, state.lightCoords), state);
        stack.popPose();
    }

    /** 正反两端看过去方向相反，但同一条轴的世界转向保持一致 */
    protected float axisAngle(MechanismState state) {
        if (state.front.getAxisDirection().getStep() > 0) {
            return -state.degrees;
        }
        return state.degrees;
    }
}
