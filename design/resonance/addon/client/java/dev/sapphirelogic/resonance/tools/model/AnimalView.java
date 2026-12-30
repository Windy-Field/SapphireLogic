package dev.sapphirelogic.resonance.tools.model;

import dev.sapphirelogic.resonance.tools.combat.Clockwork;
import dev.sapphirelogic.resonance.tools.creature.Harvestable;
import dev.sapphirelogic.resonance.tools.creature.Markings;
import net.minecraft.world.entity.Mob;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/** 生物共用纹理和光照处理，独立模型决定外形与动作 */
public final class AnimalView<T extends Mob> extends MobRenderer<T, Appearance, EntityModel<Appearance>> {
    private static final String NAMESPACE = "sapphirelogic_resonance";
    private final ModelSkin skin;
    private final int minimumLight;

    /** 指定模型、地面阴影半径以及夜间最低亮度 */
    private AnimalView(EntityRendererProvider.Context context, EntityModel<Appearance> model, Factory settings) {
        super(context, model, settings.shadow);
        minimumLight = settings.light;
        skin = settings.skin;
    }

    /** 资源重载时重新建立模型，各物种不共享关节位置 */
    public static void register(String name, Supplier<EntityModel<Appearance>> model, float shadow, int light) {
        register(name, model, shadow, light, ModelSkin.COAT);
    }

    /** 机械守卫可以选用独立的金属材质，普通动物仍使用默认色表 */
    public static void register(String name, Supplier<EntityModel<Appearance>> model, float shadow, int light,
                                ModelSkin skin) {
        Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, name);
        Factory provider = new Factory(model, shadow, light, skin);
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, id, provider);
    }

    /** 创建供渲染线程使用的状态 */
    @Override
    public Appearance createRenderState() {
        return new Appearance();
    }

    /** 保留原版步态和头部朝向，只添加体色状态 */
    @Override
    public void extractRenderState(T animal, Appearance state, float partialTicks) {
        super.extractRenderState(animal, state, partialTicks);
        state.bright = bright(animal);
        state.harvest = animal instanceof Harvestable carrier && carrier.hasHarvest();
        state.climb = (float) animal.getDeltaMovement().y;
        if (animal instanceof Clockwork clock) {
            state.clock = clock.phase();
            state.poseTime = clock.poseTicks() + partialTicks;
            if (state.clock == Clockwork.Phase.DEFEAT) {
                // 关节已经完成倒下动作，不再叠加原版生物侧翻
                state.deathTime = 0;
                state.hasRedOverlay = state.poseTime < 4;
            }
        }
    }

    /** 只有会改变花纹的生物才提供这项同步状态 */
    private boolean bright(T animal) {
        if (animal instanceof Markings) {
            Markings markings = (Markings) animal;
            return markings.isBright();
        }
        return false;
    }

    /** 不修改世界亮度，只提高生物自身在暗处的可见度 */
    @Override
    protected int getBlockLightLevel(T animal, BlockPos pos) {
        int light = super.getBlockLightLevel(animal, pos);
        if (bright(animal)) {
            return Math.max(light, 13);
        }
        return Math.max(light, minimumLight);
    }

    /** 在相同的模型坐标上切换花纹 */
    @Override
    public Identifier getTextureLocation(Appearance state) {
        return skin.select(state.bright);
    }

    /** 在原版资源准备就绪后再创建渲染器 */
    private static final class Factory implements EntityRendererProvider<Mob> {
        private final Supplier<EntityModel<Appearance>> model;
        private final float shadow;
        private final int light;
        private final ModelSkin skin;

        /** 记住各物种的模型构造方法和显示参数 */
        private Factory(Supplier<EntityModel<Appearance>> model, float shadow, int light, ModelSkin skin) {
            this.model = model;
            this.shadow = shadow;
            this.light = light;
            this.skin = skin;
        }

        /** 每次重载都使用一套新零件 */
        @Override
        public AnimalView<Mob> create(Context context) {
            return new AnimalView<>(context, model.get(), this);
        }
    }
}
