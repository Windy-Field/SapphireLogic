"""旧版的机器活动部件与在世界中绘制的光束、爆破弹"""
from changes import add_import, drop_import, method, section


def adapt(target, name, text):
    """用本帧的顶点缓冲绘制相同的几何体，沿用原有动画的时间和插值"""
    text = text.replace("net.minecraft.client.renderer.rendertype.RenderTypes", "net.minecraft.client.renderer.RenderType")
    text = text.replace("net.minecraft.client.renderer.rendertype.RenderType", "net.minecraft.client.renderer.RenderType")
    text = text.replace("RenderTypes.", "RenderType.")
    if name in ("MachineRenderer", "CarRenderer", "Foundry"):
        text = text.replace("net.minecraft.client.renderer.SubmitNodeCollector", "net.minecraft.client.renderer.MultiBufferSource")
        text = text.replace("SubmitNodeCollector", "MultiBufferSource")
        text = drop_import(text, "CameraRenderState")
        text = text.replace("stack.rotateDegrees(axis, angle);", "stack.mulPose(axis.rotationDegrees(angle));")
        text = text.replace("stack.rotateDegrees(Axis.YP, state.turn);", "stack.mulPose(Axis.YP.rotationDegrees(state.turn));")
        text = text.replace("stack.rotateDegrees(Axis.YP, 180 - state.front.toYRot());",
                            "stack.mulPose(Axis.YP.rotationDegrees(180 - state.front.toYRot()));")
    if name == "CarRenderer":
        text = car(text)
    if name == "Foundry":
        text = text.replace("RenderType.entityCutoutCull(", "RenderType.entityCutout(")
        text = text.replace("net.minecraft.util.LightCoordsUtil.lightCoordsWithEmission(light, emission)",
                            "light | Math.max(light & 240, emission << 4)")
        text = text.replace("output.submitModelPart(part, stack, MATERIAL, light, OverlayTexture.NO_OVERLAY, null);",
                            "part.render(stack, output.getBuffer(MATERIAL), light, OverlayTexture.NO_OVERLAY);")
    if name == "MechanismState":
        text = drop_import(text, "BlockEntityRenderState")
        text = text.replace(" extends BlockEntityRenderState {", " {\n    public int lightCoords;")
    if name in ("MachineRenderer", "PowerRenderer"):
        text = drop_import(text, "ModelFeatureRenderer")
        text = text.replace("Vec3 camera, ModelFeatureRenderer.CrumblingOverlay cracks", "Vec3 camera")
        text = text.replace("super.extractRenderState(machine, state, partialTicks, camera, cracks);",
                            "super.extractRenderState(machine, state, partialTicks, camera);")
        if name == "MachineRenderer":
            text = machine(target, text)
    if "public boolean shouldRenderOffScreen()" in text:
        text = text.replace("public boolean shouldRenderOffScreen()",
                            "public boolean shouldRenderOffScreen(dev.sapphirelogic.resonance.tools.engineering.MachineEntity unit)")
    if name == "WheelSlice":
        text = wheel(text)
    if name in ("Channel", "BlastBurst", "BlastShape", "AltarBeams"):
        text = drop_import(text, "SubmitNodeCollector")
        text = text.replace(" implements SubmitNodeCollector.CustomGeometryRenderer", "")
        text = text.replace(", SubmitNodeCollector.CustomGeometryRenderer", "")
        text = text.replace("    @Override\n    public void render(PoseStack.Pose", "    public void render(PoseStack.Pose")
    if name in ("StationTrails", "AltarView"):
        text = world(target, text)
    if name == "Channel":
        text = drop_import(text, "AtlasIds")
        text = add_import(text, "net.minecraft.client.renderer.texture.TextureAtlas")
        text = text.replace("getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)", "getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)")
        text = text.replace("sprite = blocks.getSprite(FLOW);", "sprite = blocks.apply(FLOW);")
        text = text.replace("painter.collector().submitCustomGeometry(pose, layer, this);",
                            "render(pose.last(), painter.buffers().getBuffer(layer));")
    return text


def machine(target, text):
    """原版只传入方块实体、光照和画面时间，在这一次绘制中创建状态"""
    text = drop_import(text, "BuiltInClientRegistries")
    text = drop_import(text, "Registry")
    text = add_import(text, "net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry")
    text = add_import(text, "net.minecraft.core.registries.BuiltInRegistries")
    text = text.replace("<MachineEntity, MechanismState>", "<MachineEntity>")
    text = text.replace("Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ValleyBlocks.id(name), provider);",
                        """var block = (MachineBlock) BuiltInRegistries.BLOCK.get(ValleyBlocks.id(name));
        BlockEntityRendererRegistry.register(block.type(), provider);""")
    text = text.replace("    @Override\n    public MechanismState createRenderState", "    public MechanismState createRenderState")
    text = text.replace("    @Override\n    public void extractRenderState", "    public void extractRenderState")
    text = text.replace("        BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, camera);\n", "")
    text = section(text, "        var frustum =", "    }\n", "        return true;\n")
    text = text.replace("game.gameRenderer.mainCamera().getFov()", "game.options.fov().get()")
    text = text.replace("public void submit(MechanismState state, PoseStack stack, MultiBufferSource collector, CameraRenderState camera) {",
                        """public void render(MachineEntity machine, float partialTicks, PoseStack stack,
                       MultiBufferSource collector, int light, int overlay) {
        MechanismState state = createRenderState();
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        extractRenderState(machine, state, partialTicks, camera);
        state.lightCoords = light;""")
    return text


def car(text):
    """吊篮按服务器同步的位置绘制钢缆，手册使用同一个绘制入口"""
    text = text.replace("extends EntityRenderer<LiftCar, CarRenderer.State>",
                        "extends EntityRenderer<LiftCar> implements DisplayCatalog.Preview")
    text = add_import(text, "net.minecraft.resources.ResourceLocation")
    text = text.replace("    @Override\n    public State createRenderState", "    public State createRenderState")
    text = text.replace("    @Override\n    public void extractRenderState", "    public void extractRenderState")
    text = text.replace("super.extractRenderState(car, state, partialTicks);", "state.y = car.getPosition(partialTicks).y;")
    text = method(text, "protected AABB getBoundingBoxForCulling(", """    /** 缆绳可比吊篮高几十格，视锥判断覆盖整段绳索 */
    @Override
    public boolean shouldRender(LiftCar car, net.minecraft.client.renderer.culling.Frustum view,
                                double x, double y, double z) {
        double length = Math.max(1.3, car.drumHeight() - car.getY());
        return view.isVisible(car.getBoundingBox().expandTowards(0, length, 0).inflate(0.25));
    }

    /** 导轮和篮框都使用工坊材质 */
    @Override
    public ResourceLocation getTextureLocation(LiftCar car) {
        return dev.sapphirelogic.resonance.tools.engineering.WorksTexture.ID;
    }

    /** 世界中的吊篮按实体当前高度计算到卷扬机的距离 */
    @Override
    public void render(LiftCar car, float yaw, float delta, PoseStack stack, MultiBufferSource buffers, int light) {
        super.render(car, yaw, delta, stack, buffers, light);
        State state = createRenderState();
        extractRenderState(car, state, delta);
        state.lightCoords = light;
        preview(state, stack, buffers);
    }""")
    text = text.replace("public void submit(State state, PoseStack stack, MultiBufferSource collector, CameraRenderState camera) {",
                        "public void preview(CreaturePose pose, PoseStack stack, MultiBufferSource collector) {")
    return text.replace("super.submit(state, stack, collector, camera);", "State state = (State) pose;")


def wheel(text):
    """保留切片顶点的位置和法线，轮缘的两端仍与相邻木板共用接缝"""
    text = add_import(text, "dev.sapphirelogic.resonance.tools.hud.mixin.WheelFaces")
    text = text.replace("        for (int index = 0; index < cube.polygons.length;",
                        """        var faces = ((WheelFaces) (Object) cube).sapphirelogicFaces();
        for (int index = 0; index < faces.length;""")
    text = text.replace("cube.polygons[index]", "faces[index]")
    text = text.replace("face.vertices()", "face.vertices").replace("face.normal()", "face.normal")
    text = text.replace("faces[index] = new ModelPart.Polygon(vertices, new Vector3f(x, y, normal.z()));",
                        "normal.set(x, y, normal.z());")
    for axis in ("x", "y", "z"):
        text = text.replace("corner." + axis + "()", "corner.pos." + axis + "()")
    return text.replace("corner.u(), corner.v()", "corner.u, corner.v")


def world(target, text):
    """世界实体绘制结束后仍有可用的深度缓冲，警示标线被实体方块正常遮挡"""
    text = text.replace("v1.level.LevelRenderEvents", "v1.WorldRenderEvents")
    text = text.replace("v1.level.LevelSubmitContext", "v1.WorldRenderContext")
    text = text.replace("LevelRenderEvents.CollectSubmits", "WorldRenderEvents.AfterEntities")
    text = text.replace("LevelRenderEvents.COLLECT_SUBMITS", "WorldRenderEvents.AFTER_ENTITIES")
    text = text.replace("LevelSubmitContext", "WorldRenderContext")
    text = text.replace("void collectSubmits(", "void afterEntities(")
    text = text.replace("context.levelState().cameraRenderState.pos", "context.camera().getPosition()")
    time = "context.tickCounter().getGameTimeDeltaPartialTick(false)"
    if target.java17:
        time = "context.tickDelta()"
    text = text.replace("context.levelState().worldPartialTicks", time)
    for shape, layer in (("shell", "debugQuads"), ("burst", "debugQuads"), ("mesh", "lightning")):
        source = "context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderType." + layer + "(), " + shape + ");"
        draw = shape + ".render(context.matrixStack().last(), context.consumers().getBuffer(RenderType." + layer + "()));"
        text = text.replace(source, draw)
    return text
