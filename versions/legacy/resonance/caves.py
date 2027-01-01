"""1.18.2 的世界生成、界面和原版类型适配"""
import re
from changes import add_import, drop_import, section


def convert(name, text):
    """旧版的随机数、文字、序列化与命令入口沿用原版提供的工具"""
    text = drop_import(text, "HolderLookup")
    text = text.replace("net.minecraft.util.RandomSource", "java.util.Random")
    text = re.sub(r"\bRandomSource\b", "Random", text)
    text = text.replace("UUIDUtil", "SerializableUUID")
    if "Component.translatable(" in text:
        text = add_import(text, "net.minecraft.network.chat.TranslatableComponent")
        text = text.replace("Component.translatable(", "new TranslatableComponent(")
    if name in ("ArenaCommands", "PlaceTemplate"):
        text = drop_import(text, "CommandBuildContext")
        text = text.replace("api.command.v2.", "api.command.v1.")
        text = re.sub(r"dispatcher, CommandBuildContext context,\s*Commands.CommandSelection environment\)",
                      "dispatcher, boolean dedicated)", text)
        if name == "PlaceTemplate":
            # 这一版还没有模板命令，除严格安放外也要支持村落和祭坛的普通安放
            text = text.replace('        position.then(Commands.literal("strict")',
                                '        position.executes(PlaceTemplate::normal);\n        position.then(Commands.literal("strict")')
            text = text.replace("    /** 保留模板中已经连好的", """    /** 普通模板允许方块在安放后根据邻居调整朝向和连接 */
    private static int normal(CommandContext<CommandSourceStack> command) throws CommandSyntaxException {
        return place(command, false);
    }

    /** 保留模板中已经连好的""")
        text = re.sub(r"source\.sendSystemMessage\(([^;]+)\);", r"source.sendSuccess(\1, false);", text)
    if name in ("ArenaSite", "KnightDetour"):
        text = add_import(text, "net.minecraft.util.Mth")
        text = re.sub(r"SectionPos.blockToSectionCoord\(((?:Math.nextDown\()?(?:box|region)\.[^)]+\)?)\);",
                      r"SectionPos.blockToSectionCoord(Mth.floor(\1));", text)
    text = world(name, text)
    text = blocks(name, text)
    text = client(name, text)
    if ".nextIntBetweenInclusive(" in text:
        text = add_import(text, "net.minecraft.util.Mth")
        text = re.sub(r"(\w+\.getRandom\(\)|random)\.nextIntBetweenInclusive\(", r"Mth.nextInt(\1, ", text)
    return text


def world(name, text):
    """1.18.2 的结构登记在已配置的结构特性表中，先选址再按实际地块落地"""
    if name == "ArenaSite":
        text = text.replace("chunk.getReferencesForStructure(", "chunk.getReferencesForFeature(")
        text = text.replace("Registry.STRUCTURE_REGISTRY", "Registry.CONFIGURED_STRUCTURE_FEATURE_REGISTRY")
        text = text.replace("level.structureManager().startsForStructure(", "level.structureFeatureManager().startsForFeature(")
    if name == "Foundation":
        text = text.replace("StructureManager", "StructureFeatureManager")
    if name == "ExpeditionSites":
        text = text.replace("Terrace.CODEC.codec()", "Terrace.CODEC")
        text = text.replace('Registry.register(Registry.STRUCTURE_TYPES, id("landmark"), Landmark.TYPE);',
                            'Landmark.register(id("landmark"));')
    if name == "OutsideBuildings":
        text = text.replace("site instanceof Landmark", "site.config instanceof Landmark")
    if name == "ValleySurface":
        text = drop_import(text, "Structure")
        text = add_import(text, "net.minecraft.world.level.levelgen.structure.pieces.PieceGeneratorSupplier")
        text = text.replace("Structure.GenerationContext", "PieceGeneratorSupplier.Context<Landmark>")
        text = text.replace("!terrain.generatorSettings().is(SETTINGS)",
                            "!terrain.stable(context.seed(), SETTINGS) && !terrain.stable(0, SETTINGS)")
        text = text.replace("context.heightAccessor(), context.randomState()", "context.heightAccessor()")
        text = text.replace("context.randomState().router()", "terrain.router()")
    if name == "Plot":
        text = drop_import(text, "Structure")
        text = add_import(text, "net.minecraft.world.level.levelgen.structure.pieces.PieceGeneratorSupplier")
        text = text.replace("Structure.GenerationContext", "PieceGeneratorSupplier.Context<Landmark>")
        text = text.replace("context, BoundingBox bounds)", "context, BoundingBox bounds, java.util.Random random)")
        text = text.replace("context.random().nextIntBetweenInclusive", "random.nextIntBetweenInclusive")
        text = text.replace("context.heightAccessor(), context.randomState()", "context.heightAccessor()")
        text = text.replace("StringRepresentable.fromEnum(Layer::values)", "StringRepresentable.fromEnum(Layer::values, Layer::read)")
        text = text.replace("        /**", """        /** 旧版用枚举名称查表，不认识的地层交给数据包报错 */
        static Layer read(String name) {
            for (Layer layer : values()) {
                if (layer.getSerializedName().equals(name)) {
                    return layer;
                }
            }
            return null;
        }

        /**""", 1)
    if name in ("ValleyAxis", "Terrace"):
        text = drop_import(text, "KeyDispatchDataCodec")
        text = add_import(text, "com.mojang.serialization.Codec")
        text = text.replace("KeyDispatchDataCodec<", "Codec<")
        text = text.replace("KeyDispatchDataCodec.of(MapCodec.unit(this))", "MapCodec.unit(this).codec()")
        text = text.replace("axis.codec.codec()", "axis.codec")
        text = re.sub(r"KeyDispatchDataCodec.of\(\s*RecordCodecBuilder.mapCodec\(Terrace::fields\)\)",
                      "RecordCodecBuilder.create(Terrace::fields)", text)
    return text


def blocks(name, text):
    """平移钟面零件，统一旧版作物偏移、近战距离和机器注册入口"""
    if name == "ClockDisplay":
        text = text.replace(".relative(back.getOpposite(), HAND_PLANE)", ".add(offset(back.getOpposite(), HAND_PLANE))")
        text = text.replace("center.relative(back, depth)", "center.add(offset(back, depth))")
        text = text.replace("pivot.relative(right, distance * Math.sin(angle))", "pivot.add(offset(right, distance * Math.sin(angle)))")
        text = text.rstrip()[:-1] + """
    /** 按钟面朝向将小数格的距离转换成三维位移 */
    private Vec3 offset(Direction side, double distance) {
        return Vec3.atLowerCornerOf(side.getNormal()).scale(distance);
    }
}
"""
    if name == "ClockworkSoldier":
        text = text.replace("!isWithinMeleeAttackRange(victim)", "distanceToSqr(victim) > reachSquared(victim)")
        text = text.rstrip()[:-1] + """
    /** 和这一版的原版近战目标采用相同的宽度判定 */
    private double reachSquared(LivingEntity victim) {
        float reach = getBbWidth() * 2;
        return reach * reach + victim.getBbWidth();
    }
}
"""
    if name == "MachineModule":
        text = add_import(text, "net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder")
        text = text.replace("BlockEntityType.Builder.of(this::createUnit, block).build(null)",
                            "FabricBlockEntityTypeBuilder.create(this::createUnit, block).build()")
    if name == "PlantModule":
        text = text.replace("        properties.offsetType(BlockBehaviour.OffsetType.XZ);\n", "")
    if name == "WildCrop":
        text = text.rstrip()[:-1] + """
    /** 在地面范围内略微错开植株，不改变实际生长高度 */
    @Override
    public OffsetType getOffsetType() {
        return OffsetType.XZ;
    }
}
"""
    return text


def client(name, text):
    """旧版没有默认姿势表，在模型烘焙时保存各关节原来的位置和转角"""
    if name == "MachineRenderer":
        text = text.replace("game.options.fov().get()", "(float) game.options.fov")
    if name == "WorksTexture":
        text = text.replace("assets.open(ID)", "assets.getResource(ID).getInputStream()")
        text = text.replace("options.mipmapLevels().get()", "options.mipmapLevels")
    if name == "AnimatedModel":
        text = drop_import(text, "ArrayList")
        text = drop_import(text, "List")
        text = text.replace("List<ModelPart> parts = new ArrayList<>();", "RestPose rest;")
        text = text.replace("root.getAllParts().forEach(parts::add);", "rest = new RestPose(root);")
        text = section(text, "        for (ModelPart part : parts)", "\n    }", "        rest.restore();")
    if name == "MerchantModels":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.model.RestPose")
        text = text.replace("    private final ResourceLocation uniform;", """    private final RestPose neutral;
    private final ResourceLocation uniform;""")
        text = text.replace("        layers.clear();", "        neutral = new RestPose(getModel().root());\n        layers.clear();")
        text = text.replace("root.getAllParts().forEach(net.minecraft.client.model.geom.ModelPart::resetPose);", "neutral.restore();")
    if name == "GrapnelMotion":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.model.ExtensiblePart")
        text = re.sub(r"runner\.yScale = (.*?);", r"ExtensiblePart.stretch(runner, \1, 1);", text)
        text = re.sub(r"(beam|rope)\.zScale = (.*?);", r"ExtensiblePart.stretch(\1, 1, \2);", text)
    return text
