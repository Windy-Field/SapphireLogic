package dev.sapphirelogic.tools.handbook;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import dev.sapphirelogic.tools.wire.SapphireDustAppearance;
import dev.sapphirelogic.tools.wire.CrossingBlock;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.wire.TraceColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.lwjgl.system.MemoryStack;

import java.util.ArrayList;

/** 使用游戏自己的三维预览渲染器，书中的方块只进入独立的深度缓冲 */
public final class ScenePainter extends PictureInPictureRenderer<ScenePainter.View> {
    public static final int LIGHT = 0xF000F0;
    private final GpuBuffer daylight;
    private final RandomSource random = RandomSource.create(0);
    private final CameraRenderState camera = new CameraRenderState();
    private PoseStack pose;
    private SubmitNodeCollector collector;
    private float yaw;
    private float pitch;

    /** 两个光源只上传一次，布局和原版光照一致，书页之间共用同一个缓冲区 */
    private ScenePainter() {
        try (MemoryStack memory = MemoryStack.stackPush()) {
            var lights = Std140Builder.onStack(memory, Lighting.UBO_SIZE);
            lights.putVec3(Scene.FRONT_LIGHT);
            lights.putVec3(Scene.BACK_LIGHT);
            var device = RenderSystem.getDevice();
            daylight = device.createBuffer(this::getTextureLabel, GpuBuffer.USAGE_UNIFORM, lights.get());
        }
    }

    /** 在客户端的渲染器初始化阶段登记一种画中画 */
    static void register() {
        PictureInPictureRendererRegistry.register(ScenePainter::create);
    }

    /** 渲染管线重载时创建独立的渲染器 */
    private static ScenePainter create(PictureInPictureRendererRegistry.Context context) {
        return new ScenePainter();
    }

    /** 将本帧要画的内容和目标矩形一起交给游戏 */
    static final class View implements PictureInPictureRenderState {
        private final Scene scene;
        private final int x0;
        private final int y0;
        private final int x1;
        private final int y1;
        private final float scale;

        /** 记录本帧的演示内容、图框边界和缩放比例 */
        View(Scene scene, int x0, int y0, int x1, int y1, float scale) {
            this.scene = scene;
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.scale = scale;
        }

        /** 返回图框左边界 */
        @Override
        public int x0() {
            return x0;
        }

        /** 返回图框上边界 */
        @Override
        public int y0() {
            return y0;
        }

        /** 返回图框右边界 */
        @Override
        public int x1() {
            return x1;
        }

        /** 返回图框下边界 */
        @Override
        public int y1() {
            return y1;
        }

        /** 返回这一帧的显示比例 */
        @Override
        public float scale() {
            return scale;
        }

        /** 预览的范围由手册中的插图框限定 */
        @Override
        public ScreenRectangle bounds() {
            return new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
        }

        /** 预览已经绘制到自己的纹理，不需要外层裁剪 */
        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }
    }

    /** 原点在图框正中，便于按模型尺寸缩放 */
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    /** 预览画面提交完才恢复原来的灯光，避免影响后面的物品栏和其他界面 */
    @Override
    public void prepare(View view, GuiRenderState gui, FeatureRenderDispatcher renderer, int scale) {
        var original = RenderSystem.getShaderLights();
        try {
            RenderSystem.setShaderLights(daylight.slice());
            super.prepare(view, gui, renderer, scale);
        } finally {
            RenderSystem.setShaderLights(original);
        }
    }

    /** 镜头只改变物体在画面里的位置，受光方向固定在展示台上 */
    @Override
    protected void renderToTexture(View view, PoseStack stack, SubmitNodeCollector target) {
        pose = stack;
        collector = target;
        Scene scene = view.scene;
        yaw = scene.yaw;
        pitch = scene.pitch;
        stack.pushPose();
        stack.scale(1, -1, -1);
        stack.rotateDegrees(Axis.XP, scene.pitch);
        stack.rotateDegrees(Axis.YP, scene.yaw);
        stack.translate(0, -scene.focus, 0);
        // 法线决定每个面朝向光源的角度，水轮等零件还会叠加自己的旋转
        stack.last().normal().identity();
        for (Scene.Part part : scene.parts) {
            part.draw(this);
        }
        stack.popPose();
        pose = null;
        collector = null;
    }

    /** 直接从当前资源包的方块状态模型读取面片，蓝晶粉沿用游戏里的开关颜色 */
    void block(Scene.Cube cube) {
        var state = cube.state;
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        var parts = new ArrayList<BlockStateModelPart>();
        random.setSeed(0);
        models.get(state).collectParts(random, parts);
        if (parts.isEmpty()) {
            return;
        }
        int color = 0xFFFFFFFF;
        if (state.getBlock() instanceof SapphireWireBlock || state.getBlock() instanceof CrossingBlock) {
            color = SapphireDustAppearance.OFF_COLOR;
            if (state.getValue(SapphireWireBlock.POWERED)) {
                color = SapphireDustAppearance.ON_COLOR;
            }
        }
        if (state.is(Blocks.REDSTONE_WIRE)) {
            int power = state.getValue(BlockStateProperties.POWER);
            color = 0xFF000000 | RedstoneWireBlock.getColorForPower(power);
        }
        if (state.is(Blocks.GRASS_BLOCK)) {
            color = 0xFF89B759;
        } else if (state.is(Blocks.OAK_LEAVES)) {
            color = 0xFF64A648;
        }
        pose.pushPose();
        pose.translate(cube.x, cube.y, cube.z);
        pose.scale(cube.width, cube.height, cube.depth);
        pose.translate(-0.5F, 0, -0.5F);
        // 机壳与活动件都使用按面计算光照的绘制方式
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        var layer = RenderTypes.entityCutoutCull(atlas.location());
        int[] colors = {color};
        if (state.getBlock() instanceof CrossingBlock) {
            colors = new int[]{color, TraceColor.top(state)};
        }
        collector.submitBlockModel(pose, layer, parts, colors,
                LIGHT, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** 原料和成品使用物品栏模型，转动视角时仍朝向读者 */
    void item(Scene.ModelItem item) {
        Minecraft game = Minecraft.getInstance();
        var model = new ItemStackRenderState();
        game.getItemModelResolver().updateForTopItem(model, item.stack, ItemDisplayContext.GUI, game.level, null, 0);
        pose.pushPose();
        pose.translate(item.x, item.y, item.z);
        pose.rotateDegrees(Axis.YP, -yaw);
        pose.rotateDegrees(Axis.XP, -pitch);
        pose.scale(item.size, item.size, item.size);
        pose.last().normal().identity();
        if (!model.usesBlockLight()) {
            // 平面物品的正面朝向读者，受光方向与展示台的上表面保持一致
            pose.last().normal().rotationX(-Mth.HALF_PI);
        }
        model.submit(pose, collector, LIGHT, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** 附加模组绘制水轮和生物时复用这次绘制的坐标系 */
    public PoseStack pose() {
        return pose;
    }

    /** 交给本帧的提交器，不接触真实世界的方块队列 */
    public SubmitNodeCollector collector() {
        return collector;
    }

    /** 供原版实体渲染器读取观察方向 */
    public CameraRenderState camera() {
        return camera;
    }

    /** 指定本渲染器接收的画面类型 */
    @Override
    public Class<View> getRenderStateClass() {
        return View.class;
    }

    /** 重载资源或退出游戏时一并释放预览用的灯光 */
    @Override
    public void close() {
        daylight.close();
        super.close();
    }

    /** 标记当前使用的预览纹理 */
    @Override
    protected String getTextureLabel() {
        return "SapphireLogic handbook";
    }
}
