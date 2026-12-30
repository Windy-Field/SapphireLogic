package dev.sapphirelogic.resonance.content.engineering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import dev.sapphirelogic.resonance.tools.engineering.Foundry;
import dev.sapphirelogic.resonance.tools.engineering.MachineMesh;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Registry;
import net.minecraft.world.phys.AABB;

import static dev.sapphirelogic.resonance.tools.engineering.Foundry.*;

/** 铜包木底的吊篮，乘客两侧有矮护栏，前后留出上下车的位置 */
public final class CarRenderer extends EntityRenderer<LiftCar, CarRenderer.State> {
    private final ModelPart cabin;
    private final ModelPart bracket;
    private final ModelPart ropes;

    /** 提交本帧朝向与绳长，位移由原版的实体插值负责 */
    public static final class State extends EntityRenderState {
        private float turn;
        private float reach;

        /** 手册里用与实体相同的吊篮，绳长取自当前篮底到上站卷筒的距离 */
        public static State preview(float length) {
            State state = new State();
            state.turn = 180;
            state.reach = Math.max(0, length);
            return state;
        }
    }

    /** 地板和扶手都围绕同一轴线转向 */
    private CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        MachineMesh body = new MachineMesh();
        for (int side : new int[]{-1, 1}) {
            body.side(side, IRON, 0, 0, -14, 14, 1.75F, 14);
            body.side(side, IRON, 0, 0, 0, 14, 1.75F, 14);
            body.side(side, WALNUT, 0, 1.75F, -14, 14, 2.25F, 14);
            body.side(side, WALNUT, 0, 1.75F, 0, 14, 2.25F, 14);
            body.side(side, PATINA, 11.9F, 4, -13, 2, 1.15F, 26);
            body.side(side, OAK, 12.42F, 16.1F, -13, 1.31F, 1.56F, 26);
            for (float z : new float[]{-12.8F, 10.8F}) {
                body.side(side, COPPER, 11.8F, 4.5F, z, 2, 11.7F, 2);
                body.side(side, BRASS, 11.6F, 16.2F, z - 0.1F, 2.36F, 1.9F, 2.23F);
                body.side(side, GLASS, 11.75F, 18.1F, z, 2.04F, 1.5F, 2.03F);
            }
        }
        for (float z : new float[]{-14.18F, 13.1F}) {
            body.box(COPPER, -14, 1.55F, z, 28, 1.55F, 1.1F);
            body.box(GLASS, -2, 1.42F, z - 0.1F, 4, 1.82F, 1.3F);
        }
        cabin = bake(body);
        bracket = support();
        ropes = cables();
    }

    /** 上站卷筒前侧的两只铜滑轮，宽度与吊篮的后沿对齐 */
    private static ModelPart support() {
        MachineMesh parts = new MachineMesh();
        parts.box(IRON, -11.5F, -0.85F, 15.1F, 23, 1.7F, 1.6F);
        for (int side : new int[]{-1, 1}) {
            parts.side(side, COPPER, 2.1F, -1.2F, 15, 1.3F, 2.4F, 5.2F);
            parts.side(side, PATINA, 8.8F, -1.8F, 13.5F, 3.4F, 3.6F, 3.8F);
            parts.side(side, BRASS, 9.6F, -1, 13.25F, 1.8F, 2, 0.5F);
        }
        return bake(parts);
    }

    /** 两根绳子共用一个网格，只沿高度方向伸缩 */
    private static ModelPart cables() {
        MachineMesh parts = new MachineMesh();
        for (int side : new int[]{-1, 1}) {
            parts.side(side, LEATHER, 10, 0, 13.3F, 1, 16, 1);
        }
        return bake(parts);
    }

    /** 注册实体渲染入口，专用服务器不需要客户端类型 */
    public static void register() {
        EntityRendererProvider<LiftCar> view = CarRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ValleyBlocks.id(LiftCar.ID), view);
    }

    /** 按实体分别保留渲染状态 */
    @Override
    public State createRenderState() {
        return new State();
    }

    /** 吊篮开口始终朝向站台 */
    @Override
    public void extractRenderState(LiftCar car, State state, float partialTicks) {
        super.extractRenderState(car, state, partialTicks);
        state.turn = 180 - car.getDirection().toYRot();
        state.reach = (float) (car.drumHeight() - state.y);
    }

    /** 相机只看见一截绳索时也要保留吊篮渲染 */
    @Override
    protected AABB getBoundingBoxForCulling(LiftCar car, float partialTicks) {
        var box = super.getBoundingBoxForCulling(car, partialTicks);
        double length = Math.max(1.3, car.drumHeight() - car.getY());
        return box.expandTowards(0, length, 0).inflate(0.25);
    }

    /** 沿用原版传入的光照和镜头变换 */
    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, stack, collector, camera);
        stack.pushPose();
        stack.rotateDegrees(Axis.YP, state.turn);
        Foundry view = new Foundry(stack, collector, state.lightCoords);
        view.draw(cabin, 0, 0, 0);
        view.draw(bracket, 0, state.reach * 16, 0);
        if (state.reach > 0.2F) {
            stack.translate(0, 0.125F, 0);
            stack.scale(1, state.reach - 0.125F, 1);
            view.draw(ropes, 0, 0, 0);
        }
        stack.popPose();
    }
}
