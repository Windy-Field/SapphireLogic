"""用旧版直接绘制接口执行共用的骨骼动画和手册演示"""
import re
from changes import add_import, drop_import, method

MODELS = "dev.sapphirelogic.resonance.tools.model."


def convert(target, name, text):
    """模型数据与动作时间不变，只调整从原版实体读取和提交画面的入口"""
    if "import net.minecraft.client.model.EntityModel;" in text:
        text = text.replace("net.minecraft.client.model.EntityModel", MODELS + "AnimatedModel")
        text = text.replace("EntityModel<", "AnimatedModel<")
    if name in ("AnimalView", "ListenerView", "ColossusView"):
        text = text.replace("net.minecraft.client.renderer.entity.MobRenderer", MODELS + "CreatureRenderer")
        text = text.replace("extends MobRenderer<", "extends CreatureRenderer<")
    if name in ("AnimalView", "ListenerView", "ColossusView", "CarRenderer"):
        text = drop_import(text, "BuiltInClientRegistries")
        text = drop_import(text, "Registry")
        text = add_import(text, MODELS + "DisplayCatalog")
        text = text.replace("Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ", "DisplayCatalog.register(")
    if name in ("Appearance", "ListenerView", "ColossusView", "CarRenderer", "Specimen"):
        for pose in ("LivingEntityRenderState", "VillagerRenderState", "EntityRenderState"):
            text = drop_import(text, pose)
            text = text.replace(pose, "CreaturePose")
        text = add_import(text, MODELS + "CreaturePose")
    if name == "ListenerView":
        text = lamps(text)
    if name == "Specimen":
        text = add_import(text, MODELS + "DisplayCatalog")
        text = method(text, "public void draw(ScenePainter painter)", """    /** 手册只绘制模型，客户端不会向服务器提交实体 */
    @Override
    public void draw(ScenePainter painter) {
        var stack = painter.pose();
        stack.pushPose();
        stack.translate(x, y, z);
        DisplayCatalog.draw(state, stack, painter.buffers());
        stack.popPose();
    }""")
    text = re.sub(r"Blocks[.]CONCRETE[.]pick[(]DyeColor[.](\w+)[)]", r"Blocks.\1_CONCRETE", text)
    text = re.sub(r"Blocks[.]STAINED_GLASS[.]pick[(]DyeColor[.](\w+)[)]", r"Blocks.\1_STAINED_GLASS", text)
    if "Blocks.CONCRETE.pick(color)" in text:
        text = add_import(text, MODELS + "LessonBlocks")
        text = text.replace("Blocks.CONCRETE.pick(color)", "LessonBlocks.concrete(color)")
    return text


def lamps(text):
    """眼灯在机身之后用同一份变换绘制，保留自发光纹理"""
    for unused in ("RenderType", "RenderTypes", "EyesLayer"):
        text = drop_import(text, unused)
    text = text.replace("        addLayer(new Lamps(this));\n", "")
    text = text.replace("player.getInterpolatedBoundingBox(partialTicks)", "player.getBoundingBox()")
    index = text.rindex("    /**", 0, text.index("    private static final class Lamps"))
    return text[:index] + """    /** 机身材质和发光灯使用同一套关节，玩家静音时也能判断电码 */
    @Override
    protected ResourceLocation lights() {
        return LIGHTS;
    }
}
""".replace("return LIGHTS;", 'return ID.withPath("textures/entity/listener_lights.png");')
