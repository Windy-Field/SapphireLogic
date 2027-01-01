package dev.sapphirelogic.resonance.tools.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

/** 把旧版的实体渲染入口同时提供给手册，资源重载后直接使用新模型 */
public final class DisplayCatalog {
    private static final Map<EntityType<?>, Preview> MODELS = new HashMap<>();

    /** 生物和吊篮各自解释姿态，手册不用知道具体实体类 */
    public interface Preview {
        /** 在手册给定的位置绘制一个独立模型 */
        void preview(CreaturePose state, PoseStack pose, MultiBufferSource buffers);
    }

    /** 类型编号和构造器由同一份登记表提供 */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> void register(ResourceLocation id, EntityRendererProvider<T> factory) {
        var type = (EntityType<T>) BuiltInRegistries.ENTITY_TYPE.get(id);
        EntityRendererRegistry.register(type, new Entry<>(type, factory));
    }

    /** 一帧教学画面不会创建临时生物，也不会更改当前世界 */
    public static void draw(CreaturePose state, PoseStack stack, MultiBufferSource buffers) {
        Preview renderer = MODELS.get(state.entityType);
        if (renderer != null) {
            renderer.preview(state, stack, buffers);
        }
    }

    /** 原版创建渲染器时自动更新该种生物的预览 */
    private static final class Entry<T extends Entity> implements EntityRendererProvider<T> {
        private final EntityType<T> type;
        private final EntityRendererProvider<T> factory;

        /** 保存注册项和实际负责制作模型的工厂 */
        Entry(EntityType<T> type, EntityRendererProvider<T> factory) {
            this.type = type;
            this.factory = factory;
        }

        /** 接受客户端的材质与模型上下文 */
        @Override
        public EntityRenderer<T> create(Context context) {
            EntityRenderer<T> renderer = factory.create(context);
            if (renderer instanceof Preview preview) {
                MODELS.put(type, preview);
            }
            return renderer;
        }
    }
}
