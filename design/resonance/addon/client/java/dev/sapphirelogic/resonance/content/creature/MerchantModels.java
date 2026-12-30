package dev.sapphirelogic.resonance.content.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sapphirelogic.resonance.tools.creature.Family;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;

/** 五位居民直接使用游戏的村民渲染器，资源包替换的面部、服装和帽子都会生效 */
public final class MerchantModels extends VillagerRenderer {
    /** 把谷地职业的刺绣叠在工作服上，脸和鼻子完全交给原版 */
    private MerchantModels(EntityRendererProvider.Context context, Identifier uniform) {
        super(context);
        addLayer(new Embroidery(this, uniform));
    }

    /** 只为回声谷登记的村民添加衣饰，不改变主世界村民 */
    public static void register() {
        for (Identifier id : Family.merchants()) {
            Identifier uniform = Identifier.fromNamespaceAndPath(id.getNamespace(),
                    "textures/entity/apron/" + id.getPath() + ".png");
            Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, id, new Tailor(uniform));
        }
    }

    /** 保留原版的头部、交易与手持物动作，成年工匠只显示一套职业服装 */
    @Override
    public void extractRenderState(Villager villager, VillagerRenderState state, float partialTick) {
        super.extractRenderState(villager, state, partialTick);
        if (!state.isBaby) {
            state.villagerData = null;
        }
    }

    /** 每次资源重载都从当前材质包取出衣饰 */
    private static final class Tailor implements EntityRendererProvider<Villager> {
        private final Identifier uniform;

        /** 一个职业对应一张透明围裙纹理 */
        private Tailor(Identifier uniform) {
            this.uniform = uniform;
        }

        /** 模型骨架和职业图层由游戏创建 */
        @Override
        public MerchantModels create(Context context) {
            return new MerchantModels(context, uniform);
        }
    }

    /** 袖口、围裙和下摆随原版村民动作一起移动 */
    private static final class Embroidery extends RenderLayer<VillagerRenderState, VillagerModel> {
        private final Identifier uniform;
        private final Identifier sleepwear;

        /** 持有对应职业的工作服和不带帽子的睡眠服装 */
        private Embroidery(MerchantModels renderer, Identifier uniform) {
            super(renderer);
            this.uniform = uniform;
            String path = uniform.getPath().replace(".png", "_rest.png");
            sleepwear = Identifier.fromNamespaceAndPath(uniform.getNamespace(), path);
        }

        /** 跟随原版的隐身、光照和受伤效果 */
        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light,
                           VillagerRenderState state, float yaw, float pitch) {
            if (!state.isBaby) {
                Identifier clothes = uniform;
                if (state.hasPose(Pose.SLEEPING)) {
                    clothes = sleepwear;
                }
                coloredCutoutModelCopyLayerRender(getParentModel(), clothes, pose, collector, light, state, -1, 1);
            }
        }
    }
}
