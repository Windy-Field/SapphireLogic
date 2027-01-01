"""把手册预览与场地信息接入旧版的界面回调"""
from changes import drop_import, section


def adapt(target, name, text):
    """手册继续使用机件原模型，开战提示仍给原版动作栏让位"""
    if name == "MachineRenderer":
        text = text.replace("        state.lightCoords = light;\n        stack.pushPose();", """        state.lightCoords = light;
        preview(state, stack, collector);
    }

    /** 手册和世界共用机壳原点及旋转方向 */
    public void preview(MechanismState state, PoseStack stack, MultiBufferSource collector) {
        stack.pushPose();""")
    if name == "MachinePart":
        text = text.replace("net.minecraft.client.renderer.blockentity.BlockEntityRenderer",
                            "dev.sapphirelogic.resonance.tools.engineering.MachineRenderer")
        text = text.replace("BlockEntityRenderer<MachineEntity, MechanismState>", "MachineRenderer")
        text = section(text, "        var lookup = new MechanismState();", "        model.lightCoords",
                       """        var lookup = machine.newBlockEntity(new BlockPos(x, y, z), state);
        var dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        renderer = (MachineRenderer) dispatcher.getRenderer(lookup);
        model = renderer.createRenderState();
""")
        text = text.replace("renderer.submit(model, pose, painter.collector(), painter.camera());",
                            "renderer.preview(model, pose, painter.buffers());")
    if name == "ArenaHintMixin":
        text = text.replace("net.minecraft.client.gui.Hud", "net.minecraft.client.gui.Gui")
        text = text.replace("@Mixin(Hud.class)", "@Mixin(Gui.class)")
    if name == "ArenaHints":
        text = hint(target, text)
    if name == "GuardianBarMixin":
        text = text.replace("GuiGraphicsExtractor", "GuiGraphics")
        text = text.replace("extractBar(", "drawBar(")
        text = text.replace("Mth.lerpDiscrete(fraction, 0, BAR_WIDTH)", "Math.round(fraction * BAR_WIDTH)")
        text = text.replace("level.getEntity(bar.getId()) instanceof ArenaGuardian guardian", "find(level, bar) instanceof ArenaGuardian guardian")
        text = text.rstrip()[:-1] + """
    /** 旧版实体索引按临时数字编号查询，守卫条的 UUID 则来自场地登记 */
    private static net.minecraft.world.entity.Entity find(net.minecraft.client.multiplayer.ClientLevel level, BossEvent bar) {
        for (var entity : level.entitiesForRendering()) {
            if (entity.getUUID().equals(bar.getId())) {
                return entity;
            }
        }
        return null;
    }
}
"""
    return text


def hint(target, text):
    """使用物品栏上方同一个位置，暂停、离场和开战时都不绘制"""
    text = drop_import(text, "HudElementRegistry")
    text = drop_import(text, "VanillaHudElements")
    text = text.replace("v1.hud.HudElement", "v1.HudRenderCallback")
    text = text.replace("Unload, HudElement", "Unload, HudRenderCallback")
    text = text.replace("GuiGraphicsExtractor", "GuiGraphics")
    text = text.replace("        HudElementRegistry.attachElementBefore(VanillaHudElements.OVERLAY_MESSAGE, LAYER, observer);",
                        "        HudRenderCallback.EVENT.register(observer);")
    delta = "net.minecraft.client.DeltaTracker delta"
    if target.java17:
        delta = "float delta"
    text = text.replace("extractRenderState(GuiGraphics graphics)", "onHudRender(GuiGraphics graphics, " + delta + ")")
    text = text.replace("if (message == null || occupied(game))", "if (game.options.hideGui || message == null || occupied(game))")
    text = text.replace("        graphics.nextStratum();\n", "")
    text = text.replace("graphics.centeredText", "graphics.drawCenteredString")
    text = text.replace("game.gui.hud", "game.gui")
    return text
