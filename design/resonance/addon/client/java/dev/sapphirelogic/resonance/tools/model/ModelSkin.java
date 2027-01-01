package dev.sapphirelogic.resonance.tools.model;

import net.minecraft.resources.Identifier;

/** 一个模型的正常与发光材质成对登记，生物共享色板时也共用资源位置 */
public final class ModelSkin {
    public static final ModelSkin COAT = new ModelSkin("coat", "bright");
    public static final ModelSkin COPPER = new ModelSkin("clockwork", "clockwork_open");
    public static final ModelSkin LISTENER = new ModelSkin("listener", "listener_open");
    private final Identifier normal;
    private final Identifier bright;

    /** 参数使用贴图名，资源域和目录统一在这里拼接 */
    public ModelSkin(String normal, String bright) {
        this.normal = texture(normal);
        this.bright = texture(bright);
    }

    /** 状态由各生物自己决定，材质只负责选择图像 */
    public Identifier select(boolean lit) {
        if (lit) {
            return bright;
        }
        return normal;
    }

    /** 使用模组自己的实体贴图目录，玩家可以通过资源包替换 */
    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("sapphirelogic_resonance", "textures/entity/" + name + ".png");
    }
}
