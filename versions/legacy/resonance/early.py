"""为 1.19.2 和 1.18.2 对齐注册表、伤害、物品栏和网络字段"""
import re
import early_models
from changes import add_import, drop_import, method, section

REGISTRY_NAMES = {
    "NOISE_SETTINGS_REGISTRY": "NOISE_GENERATOR_SETTINGS_REGISTRY",
    "DENSITY_FUNCTION_TYPE": "DENSITY_FUNCTION_TYPES",
    "STRUCTURE_TYPE": "STRUCTURE_TYPES",
    "PLACEMENT_MODIFIER_TYPE": "PLACEMENT_MODIFIERS"
}
NETWORK = "dev.sapphirelogic.resonance.tools.combat.StationData"


def convert(name, text):
    """先适配通用接口，再单独处理有游戏行为差异的类"""
    text = creative(name, text)
    text = registries(text)
    text = text.replace("BlockPos.containing(", "new BlockPos(")
    text = text.replace("protected Optional<GenerationStub> findGenerationPoint(", "public Optional<GenerationStub> findGenerationPoint(")
    text = text.replace("SoundEvents.RESPAWN_ANCHOR_DEPLETE.value()", "SoundEvents.RESPAWN_ANCHOR_DEPLETE")
    text = combat(name, text)
    text = sync(name, text)
    text = blocks(name, text)
    return client(name, text)


def registries(text):
    """旧版把注册表的键和值都放在 Registry 里，两者用不同的后缀区分"""
    if "Registries." not in text:
        return text
    text = drop_import(text, "BuiltInRegistries")
    text = drop_import(text, "Registries")
    text = add_import(text, "net.minecraft.core.Registry")
    text = re.sub(r"\bRegistries\.([A-Z_]+)", r"Registry.\1_REGISTRY", text)
    text = text.replace("BuiltInRegistries.", "Registry.")
    for current, early in REGISTRY_NAMES.items():
        text = re.sub(r"\bRegistry\." + current + r"\b", "Registry." + early, text)
    return text


def creative(name, text):
    """用基础版的延迟填充接口保持栏目顺序和刷怪蛋分组"""
    if name not in ("ValleyBlocks", "SpawnEggs"):
        return text
    text = drop_import(text, "FabricItemGroupEntries")
    text = text.replace("FabricItemGroupEntries output", "java.util.List<Item> output")
    text = text.replace("output.accept(", "output.add(")
    text = add_import(text, "dev.sapphirelogic.tools.item.CreativePlatform")
    if name == "SpawnEggs":
        text = add_import(text, "dev.sapphirelogic.tools.item.CreativeCategory")
        text = text.replace("new Item.Properties()", "CreativePlatform.properties(CreativeCategory.NATURE)")
    if name == "ValleyBlocks":
        text = drop_import(text, "ItemGroupEvents")
        text = drop_import(text, "CreativeModeTab")
        text = section(text, "            ResourceLocation tabId =", "            TabSection section", "")
        text = text.replace("ItemGroupEvents.modifyEntriesEvent(key).register(", "CreativePlatform.extend(category, ")
    return text


def combat(name, text):
    """旧版通过伤害来源本身辨认近战、爆炸、虚空与投射物"""
    text = drop_import(text, "DamageTypes")
    text = drop_import(text, "DamageTypeTags")
    text = text.replace("source.is(DamageTypes.PLAYER_ATTACK)", '"player".equals(source.getMsgId())')
    text = text.replace("source.is(DamageTypes.OUT_OF_WORLD)", "(source == DamageSource.OUT_OF_WORLD)")
    text = text.replace("source.is(DamageTypeTags.IS_PROJECTILE)", "source.isProjectile()")
    text = text.replace("source.is(DamageTypeTags.IS_EXPLOSION)", "source.isExplosion()")
    text = text.replace("source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)", "source.isBypassInvul()")
    if "damageSources()." in text:
        text = add_import(text, "net.minecraft.world.damagesource.DamageSource")
        text = text.replace("source.damageSources().", "DamageSource.")
        text = text.replace("damageSources().", "DamageSource.")
        text = text.replace("DamageSource.explosion(source, source)", "DamageSource.explosion(source)")
    if name == "ArenaGuardian":
        text = method(text, "public boolean teleportTo(ServerLevel", """    /** 早期传送接口只提供最终坐标，限制守卫离开所属场地 */
    @Override
    public void teleportTo(double x, double y, double z) {
        if (this.level instanceof ServerLevel server && binding.allowsMove(server, new Vec3(x, y, z))) {
            super.teleportTo(x, y, z);
        }
    }""")
    if name == "Listener":
        text = text.replace("getBoundingBox().distanceToSqr(player.getEyePosition())",
                            "StationData.distanceSquared(getBoundingBox(), player.getEyePosition())")
    if name == "ClockDisplay":
        text = drop_import(text, "Display")
        text = text.replace("Display.BlockDisplay", "ClockHand")
    return text


def sync(name, text):
    """旧版没有长整数和向量同步器，保留完整的世界时间和相对坐标"""
    if "EntityDataSerializers.LONG" in text:
        text = add_import(text, NETWORK)
        text = add_import(text, "net.minecraft.nbt.CompoundTag")
        text = text.replace("EntityDataAccessor<Long>", "EntityDataAccessor<CompoundTag>")
        text = text.replace("EntityDataSerializers.LONG", "EntityDataSerializers.COMPOUND_TAG")
        keys = r"(START|CLOSED_AT|READY_AT|fields\.start|start)"
        text = re.sub(r"(\.(?:set|define)\(" + keys + r", )([^\n]+)\);", r"\1StationData.time(\3));", text)
        text = re.sub(r"\.get\(" + keys + r"\)", r'.get(\1).getLong("tick")', text)
    if name in ("ListenerHooks", "ListenerShots"):
        text = add_import(text, NETWORK)
        text = text.replace("org.joml.Vector3f", "net.minecraft.core.Rotations")
        text = text.replace("new Vector3f()", "new Rotations(0, 0, 0)")
        text = text.replace("EntityDataAccessor<Vector3f>", "EntityDataAccessor<Rotations>")
        text = text.replace("EntityDataSerializers.VECTOR3", "EntityDataSerializers.ROTATIONS")
        text = re.sub(r"(\w+\.subtract\([^\n]+?\))\.toVector3f\(\)", r"StationData.offset(\1)", text)
        for axis in ("x", "y", "z"):
            text = text.replace("." + axis + "()", ".get" + axis.upper() + "()")
    return text


def blocks(name, text):
    """保留机器只放入一个原料、关界面校验和升降台跟踪范围"""
    if name == "LiftCar":
        text = add_import(text, "net.minecraft.network.protocol.Packet")
        text = add_import(text, "net.minecraft.network.protocol.game.ClientboundAddEntityPacket")
        text = text.rstrip()[:-1] + """
    /** 首次进入跟踪范围时，把升降台当前位置同步给乘客和旁观者 */
    @Override
    public Packet<?> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
"""
    if name == "BatchMachine":
        text = text.replace("slots.set(INPUT, stack.copyWithCount(1));", """var single = stack.copy();
        single.setCount(1);
        slots.set(INPUT, single);""")
        text = text.replace("return Container.stillValidBlockEntity(this, player);",
                            """if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)) <= 64;""")
    if name == "WildCrop":
        text = text.replace("isValidBonemealTarget(LevelReader", "isValidBonemealTarget(net.minecraft.world.level.BlockGetter")
    return text


def client(name, text):
    """早期原版用自身的矩阵和步态字段绘制同一批模型"""
    if "com.mojang.math.Axis" in text:
        text = text.replace("com.mojang.math.Axis", "com.mojang.math.Vector3f")
        text = re.sub(r"(?<!\.)\bAxis\b", "Vector3f", text)
    if name == "CreatureRenderer":
        text = text.replace("mob.walkAnimation.position(delta)", "mob.animationPosition - mob.animationSpeed * (1 - delta)")
        text = text.replace("mob.walkAnimation.speed(delta)", "Mth.lerp(delta, mob.animationSpeedOld, mob.animationSpeed)")
    if name == "ListenerView":
        text = text.replace("ID.withPath(", "new ResourceLocation(ID.getNamespace(), ")
    if name == "WorksTexture":
        text = text.replace("            NativeImage[] base = {original};\n", "")
        text = text.replace("generateMipLevels(base,", "generateMipLevels(original,")
    if name == "Channel":
        text = text.replace("sprite.atlasLocation()", "net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS")
    if name == "StationTrails":
        text = text.replace("RenderType.debugQuads()", "RenderType.lightning()")
    return early_models.adapt(name, text)
