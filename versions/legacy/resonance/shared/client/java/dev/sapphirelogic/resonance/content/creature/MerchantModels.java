package dev.sapphirelogic.resonance.content.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sapphirelogic.resonance.tools.creature.Family;
import dev.sapphirelogic.resonance.tools.model.CreaturePose;
import dev.sapphirelogic.resonance.tools.model.DisplayCatalog;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;

/** 由原版村民模型驱动行走和睡姿，最后叠加谐振界的职业围裙 */
public final class MerchantModels extends VillagerRenderer implements DisplayCatalog.Preview {
    private static final ResourceLocation SKIN = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");
    private final ResourceLocation uniform;
    private final ResourceLocation rest;

    /** 保留原版渲染器的身体和转向逻辑，职业纹理交给本模组绘制 */
    private MerchantModels(EntityRendererProvider.Context context, ResourceLocation id) {
        super(context);
        layers.clear();
        String base = "textures/entity/apron/" + id.getPath();
        uniform = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), base + ".png");
        rest = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), base + "_rest.png");
        addLayer(new Uniform(this));
    }

    /** 每种职业只有一份材质选择器 */
    public static void register() {
        for (ResourceLocation id : Family.merchants()) {
            DisplayCatalog.register(id, new Tailor(id));
        }
    }

    /** 在书页中展示平时穿着的制服，不需要生成交易实体 */
    @Override
    public void preview(CreaturePose pose, PoseStack stack, MultiBufferSource buffers) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - pose.bodyRot));
        stack.scale(-0.9375F, -0.9375F, 0.9375F);
        stack.translate(0, -1.501F, 0);
        var root = getModel().root();
        root.getAllParts().forEach(net.minecraft.client.model.geom.ModelPart::resetPose);
        root.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), pose.lightCoords, OverlayTexture.NO_OVERLAY);
        root.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(uniform)), pose.lightCoords, OverlayTexture.NO_OVERLAY);
        stack.popPose();
    }

    /** 穿衣层只覆盖村民模型，休息时换成收起帽檐的材质 */
    private final class Uniform extends net.minecraft.client.renderer.entity.layers.RenderLayer<Villager,
            net.minecraft.client.model.VillagerModel<Villager>> {
        /** 直接读取父渲染器已经摆好的动作 */
        Uniform(MerchantModels renderer) {
            super(renderer);
        }

        /** 小村民保持原版外观，成年后按职业穿衣 */
        @Override
        public void render(PoseStack stack, MultiBufferSource buffers, int light, Villager villager,
                           float swing, float amount, float delta, float age, float yaw, float pitch) {
            if (!villager.isBaby() && !villager.isInvisible()) {
                ResourceLocation texture = uniform;
                if (villager.isSleeping()) {
                    texture = rest;
                }
                var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
                getParentModel().root().render(stack, vertices, light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    /** 在资源加载完毕时交给原版构造对应职业的渲染器 */
    private static final class Tailor implements EntityRendererProvider<Villager> {
        private final ResourceLocation id;

        /** 编号同时决定注册项和衣服文件名 */
        Tailor(ResourceLocation id) {
            this.id = id;
        }

        /** 由原版客户端提供烘焙好的模型层 */
        @Override
        public MerchantModels create(Context context) {
            return new MerchantModels(context, id);
        }
    }
}
