"""处理 1.19.4 及以前的存档、区块凭据和客户端界面"""
import re
from changes import add_import, drop_import, method, section


def convert(target, name, text):
    """旧版世界字段和较早期的方法名称"""
    text = text.replace("player.serverLevel()", "player.getLevel()")
    text = text.replace(".level()", ".level")
    text = re.sub(r"(?<![.\w])level\(\)", "this.level", text)
    text = text.replace("onGround()", "isOnGround()")
    text = text.replace("SoundEvents.AMETHYST_BLOCK_RESONATE", "SoundEvents.AMETHYST_BLOCK_CHIME")
    text = text.replace("SoundEvents.BRUSH_GENERIC", "SoundEvents.SHEEP_SHEAR")
    text = text.replace("Items.BRUSH", "Items.SHEARS")
    text = text.replace("DamageTypes.GENERIC_KILL", "DamageTypes.OUT_OF_WORLD")
    if name == "GatePanel":
        text = text.replace("        properties.pushReaction(PushReaction.BLOCK);\n", "")
        text = text.rstrip()[:-1] + """
    /** 旧版活塞查询方块方法而不是属性列表，水闸关闭后不能被侧推 */
    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }
}
"""
        text = text.replace("BlockBehaviour.Properties.of()", "BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.METAL)")
    if name == "ForgeDrawing":
        text = text.replace("cell.pos()", "cell.pos").replace("cell.state()", "cell.state")
        text = text.replace("marker.pos()", "marker.pos")
    if name == "ReedOtter":
        text = text.replace("this.level.isLoaded(getRestrictCenter())", "ReedOtter.this.level.isLoaded(getRestrictCenter())")
    if name == "RustWarden":
        text = text.replace("this.level instanceof ServerLevel server", "RustWarden.this.level instanceof ServerLevel server")
    if name == "GroveFeature":
        text = text.replace("context.level", "context.level()")
    if name == "ValleyBlocks" and not target.early:
        text = section(text, "            ResourceKey<CreativeModeTab> key", "            TabSection section", "")
        text = text.replace("ItemGroupEvents.modifyEntriesEvent(key)", "ItemGroupEvents.modifyEntriesEvent(tabId)")
    if name in ("ArenaRegistry", "Passage", "LiftChoice", "ResonanceLift", "AmethystPassage", "Foundation"):
        text = storage(name, text)
    if name in ("ArenaHints", "GuardianBarMixin"):
        text = hud(name, text)
    return text


def storage(name, text):
    """旧版没有区块附件，守卫凭据随建筑地基保存，旅客数据由主世界管理"""
    text = drop_import(text, "AttachmentType")
    text = drop_import(text, "AttachmentRegistry")
    if name == "Foundation":
        text = foundation(text)
    if name == "ArenaRegistry":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.worldgen.Foundation")
        text = re.sub("    private static final ResourceLocation STAMP.*?;\\n", "", text)
        text = re.sub("    private static AttachmentType<UUID> original;\\n", "", text)
        text = text.replace("        original = AttachmentRegistry.create(STAMP, ArenaRegistry::persist);\n", "")
        text = section(text, "        if (origin.getAttached(original)", "    }\n\n    /** 用已经载入",
                       """        Foundation slab = Foundation.at(origin, pos);
        if (slab != null) {
            slab.stamp(guardian.getUUID());
        }
""")
        text = text.replace("        return chunk.getAttached(original);", """        Foundation slab = Foundation.at(chunk, center);
        if (slab == null) {
            return null;
        }
        return slab.original();""")
        text = method(text, "private static void persist(", "")
    if name == "Passage":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.storage.TravelerNotes")
        text = text.replace('private static AttachmentType<BlockPos> origin;', 'private static final String ENTRANCE = "Origin";')
        text = method(text, "public static void registerOrigin(", "")
        text = method(text, "private static void saveOrigin(", "")
        text = text.replace("player.getAttached(origin)", "TravelerNotes.read(player, ENTRANCE, BlockPos.CODEC).orElse(null)")
        text = text.replace("player.setAttached(origin, gate)", "TravelerNotes.write(player, ENTRANCE, BlockPos.CODEC, gate)")
    if name == "LiftChoice":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.storage.TravelerNotes")
        text = text.replace("private static AttachmentType<List<LiftChoice>> recent;",
                            'private static final String FLOORS = "Floors";')
        text = method(text, "static void register(", "")
        text = method(text, "private static void persist(", "")
        text = text.replace("player.getAttachedOrElse(recent, List.of())", "TravelerNotes.read(player, FLOORS, CODEC.listOf()).orElse(List.of())")
        text = text.replace("player.setAttached(recent, List.copyOf(choices))", "TravelerNotes.write(player, FLOORS, CODEC.listOf(), choices)")
    if name == "ResonanceLift":
        text = text.replace("        LiftChoice.register();\n", "")
    if name == "AmethystPassage":
        text = text.replace("        Passage.registerOrigin();\n", "")
    return text


def foundation(text):
    """只有地形生成线程能写入初始编号，手动放置或召唤不会建立记录"""
    text = add_import(text, "java.util.UUID")
    text = add_import(text, "net.minecraft.core.BlockPos")
    text = add_import(text, "net.minecraft.world.level.chunk.ChunkAccess")
    text = text.replace("    private final int floor;", """    private static final String OWNER = "sapphirelogic_guardian";
    private UUID original;
    private final int floor;""")
    text = text.replace('        floor = tag.getInt("floor");', """        if (tag.hasUUID(OWNER)) {
            original = tag.getUUID(OWNER);
        }
        floor = tag.getInt("floor");""")
    text = text.replace('        tag.putInt("floor", floor);', """        if (original != null) {
            tag.putUUID(OWNER, original);
        }
        tag.putInt("floor", floor);""")
    text = text.rstrip()[:-1] + """
    /** 只从当前区块的真实建筑起点中找地基，不在玩家搭建的仿制建筑中认领守卫 */
    public static Foundation at(ChunkAccess chunk, BlockPos point) {
        for (var start : chunk.getAllStarts().values()) {
            for (var piece : start.getPieces()) {
                if (piece instanceof Foundation base && base.getBoundingBox().isInside(point)) {
                    return base;
                }
            }
        }
        return null;
    }

    /** 原生守卫只登记一次 */
    public void stamp(UUID guardian) {
        if (original == null) {
            original = guardian;
        }
    }

    /** 正式名额要与结构保存的 UUID 一致 */
    public UUID original() {
        return original;
    }
}
"""
    return text


def hud(name, text):
    """旧版 HUD 直接使用原版的姿态矩阵"""
    text = text.replace("import net.minecraft.client.gui.GuiGraphics;", "import com.mojang.blaze3d.vertex.PoseStack;")
    text = text.replace("GuiGraphics graphics", "PoseStack graphics")
    text = text.replace("Lnet/minecraft/client/gui/GuiGraphics;", "Lcom/mojang/blaze3d/vertex/PoseStack;")
    text = text.replace("graphics.guiWidth()", "game.getWindow().getGuiScaledWidth()")
    text = text.replace("graphics.guiHeight()", "game.getWindow().getGuiScaledHeight()")
    text = text.replace("graphics.fill(", "net.minecraft.client.gui.GuiComponent.fill(graphics, ")
    return text.replace("graphics.drawCenteredString(", "net.minecraft.client.gui.GuiComponent.drawCenteredString(graphics, ")
