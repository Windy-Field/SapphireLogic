"""不同游戏版本共用的名称、数据存取和实体事件调整"""
import re

TAGS = "dev.sapphirelogic.resonance.tools.storage.SavedTags"


def rename(text):
    """共用的类型名称按完整包名替换，避免误改模组自己的注册编号"""
    text = text.replace("net.minecraft.world.entity.npc.villager.", "net.minecraft.world.entity.npc.")
    text = text.replace("net.minecraft.world.level.block.sounds.SoundType", "net.minecraft.world.level.block.SoundType")
    text = text.replace("RedstoneWireBlock", "RedStoneWireBlock")
    text = text.replace("HolderGetter.Provider", "HolderLookup.Provider")
    text = text.replace("import net.minecraft.core.HolderGetter;", "import net.minecraft.core.HolderLookup;")
    text = text.replace(".getMinY()", ".getMinBuildHeight()")
    text = text.replace(".getMaxY()", ".getMaxBuildHeight()")
    text = text.replace("ChunkPos.containing(", "new ChunkPos(")
    text = text.replace("ChunkPos.unpack(", "new ChunkPos(")
    text = text.replace(".markUnsaved()", ".setUnsaved(true)")
    text = text.replace("damageCooldownTime", "invulnerableTime")
    text = text.replace(".snapTo(", ".moveTo(")
    text = text.replace("setHomeTo(", "restrictTo(")
    text = text.replace("isWithinHome()", "isWithinRestriction()")
    text = text.replace("getHomePosition()", "getRestrictCenter()")
    text = re.sub(r"(BuiltInRegistries[.][A-Z_]+|registry)[.]getValue\(", r"\1.get(", text)
    text = re.sub(r"[.]sendOverlayMessage\(([^;]+)\);", r".displayClientMessage(\1, true);", text)
    text = re.sub(r"^ *\w+[.]noLootTable\(\);\n", "", text, flags=re.MULTILINE)
    text = re.sub(r"^ *\w+[.]setId\(key\);\n", "", text, flags=re.MULTILINE)
    text = text.replace("builder.build(key)", "builder.build(key.location().toString())")
    text = text.replace("ServerLevel level = player.level();", "ServerLevel level = player.serverLevel();")
    return text


def storage(target, text):
    """旧版直接读写复合标签，注册表参数由 1.21.1 的方块实体接口提供"""
    if "ValueInput" not in text and "ValueOutput" not in text:
        return text
    text = text.replace("import net.minecraft.world.level.storage.ValueInput;\n", "")
    text = text.replace("import net.minecraft.world.level.storage.ValueOutput;\n", "")
    if "import net.minecraft.nbt.CompoundTag;" not in text:
        text = text.replace("\n\n", "\n\nimport net.minecraft.nbt.CompoundTag;\n", 1)
    text = text.replace("ValueInput input", "CompoundTag input")
    text = text.replace("ValueOutput output", "CompoundTag output")
    text = text.replace("protected void readAdditionalSaveData", "public void readAdditionalSaveData")
    text = text.replace("protected void addAdditionalSaveData", "public void addAdditionalSaveData")
    text = text.replace('input.getInt("ClockLocks").isPresent()', 'input.contains("ClockLocks")')
    for kind in ("Int", "Long", "Float", "Boolean", "Double", "String"):
        text = text.replace("input.get" + kind + "Or(", "SavedTags.read" + kind + "(input, ")
    text = text.replace("input.read(", "SavedTags.read(input, ")
    text = text.replace("output.storeNullable(", "SavedTags.write(output, ")
    text = text.replace("output.store(", "SavedTags.write(output, ")
    if "SavedTags." in text:
        text = text.replace("\n\n", "\n\nimport " + TAGS + ";\n", 1)
    if target.java17:
        text = text.replace("protected void loadAdditional(", "public void load(")
        text = text.replace("super.loadAdditional(input)", "super.load(input)")
        text = text.replace("getUpdateTag(HolderLookup.Provider registries)", "getUpdateTag()")
        text = text.replace("saveCustomOnly(registries)", "saveWithoutMetadata()")
    else:
        for method, param in (("saveAdditional", "output"), ("loadAdditional", "input")):
            header = method + "(CompoundTag " + param + ")"
            text = text.replace(header, header[:-1] + ", net.minecraft.core.HolderLookup.Provider registries)")
            text = text.replace("super." + method + "(" + param + ");", "super." + method + "(" + param + ", registries);")
            text = text.replace("AllItems(" + param + ", slots)", "AllItems(" + param + ", slots, registries)")
    return text


def events(text):
    """沿用旧版的受伤入口，服务端行为中再取当前世界，客户端不会重复扣血"""
    text = text.replace("protected void customServerAiStep(ServerLevel level) {",
                        "protected void customServerAiStep() {\n        ServerLevel level = (ServerLevel) level();")
    text = text.replace("super.customServerAiStep(level)", "super.customServerAiStep()")
    text = re.sub(r"public boolean hurtServer\(ServerLevel level, ([^\n]+)\) \{",
                  r"public boolean hurt(\1) {\n        if (!(level() instanceof ServerLevel level)) {\n            return false;\n        }", text)
    text = text.replace(".hurtServer(level, ", ".hurt(")
    text = text.replace("spawnAtLocation(level, ", "spawnAtLocation(")
    return text
