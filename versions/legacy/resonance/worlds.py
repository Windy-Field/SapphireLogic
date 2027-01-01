"""旧版的传送、结构注册和场地存档"""
import re
from changes import add_import, drop_import, method, section

# 这些升级只针对曾生成过旧式教学牌、梯子或栅栏的 26.4 存档
MODERN_UPGRADES = {"MillLoftUpgrade", "StationRailUpgrade", "OldGuides", "OldTemplateMixin",
                   "OldFunctionMixin", "StructureNames"}


def prepare(target, name, text):
    """所有世界共用真实的模板和场地判断，区块接口按游戏版本选择"""
    text = text.replace("ChunkPos.pack(", "ChunkPos.asLong(")
    text = text.replace(".lookupOrThrow(Registries.STRUCTURE)", ".registryOrThrow(Registries.STRUCTURE)")
    text = text.replace("structures.getValue(", "structures.get(")
    text = text.replace("getStructureTemplateManager()", "getStructureManager()")
    text = text.replace("PayloadTypeRegistry.clientboundPlay()", "PayloadTypeRegistry.playS2C()")
    if name == "ArenaSite":
        text = text.replace("startsForStructure(x, z, type)", "startsForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), type)")
    if name == "ExpeditionSites":
        text = drop_import(text, "StructureNames")
        for entry in ("ValleyAxis", "Terrace", "GroveFeature"):
            text = add_import(text, "dev.sapphirelogic.resonance.tools.worldgen." + entry)
        text = text.replace("        StructureNames.register();", """        ValleyAxis.register();
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, id("terrace"), Terrace.CODEC.codec());
        Registry.register(BuiltInRegistries.FEATURE, id("grove"), new GroveFeature());""")
        text = drop_import(text, "MillLoftUpgrade")
        text = text.replace("        MillLoftUpgrade.register();\n", "")
        text = text.replace('id("outside_buildings"), OutsideBuildings.CODEC', 'id("outside_buildings"), OutsideBuildings.TYPE')
    if name == "StationGuard":
        text = text.replace("        StationRailUpgrade.register();\n", "")
    if name in ("ForgeArea", "ForgeDrawing"):
        text = add_import(text, "dev.sapphirelogic.resonance.tools.worldgen.mixin.TemplateAccess")
        text = text.replace("element.getTemplateLocation()", "((TemplateAccess) element).sapphirelogicTemplate().left().orElse(null)")
    if name == "Plot":
        text = section(text, "                int bed = context.chunkGenerator()", "                if (bed <",
                       "                int bed = ValleySurface.height(context, x, z);\n")
    if name in ("ValleyClock", "ValleySky") and target.java17:
        text = drop_import(text, "HolderLookup")
        text = text.replace(", HolderLookup.Provider registries", "")
        check = r"        if \(level\.tickRateManager\(\)\.runsNormally\(\)\) \{\n            (level\.setDayTime\(.*\);)\n        \}"
        text = re.sub(check, r"        \1", text)
        if name == "ValleyClock":
            text = section(text, "        var factory = new SavedData.Factory", "        settings.sapphirelogicBind",
                           """        var storage = level.getDataStorage();
        ValleyClock clock = storage.computeIfAbsent(ValleyClock::restore, ValleyClock::new, FILE);
""")
    if name == "Landmark":
        text = method(text, "public StructureStart generate(", "")
        text = text.replace("        int east = context.chunkPos()", """        // 原版先按结构配置中的群系筛选，能取得实际世界时再核对维度
        if (dimension.isPresent() && context.heightAccessor() instanceof Level level && level.dimension() != dimension.get()) {
            return Optional.empty();
        }
        int east = context.chunkPos()""")
    if name == "OutsideBuildings":
        text = add_import(text, "net.minecraft.world.level.levelgen.placement.PlacementModifierType")
        text = text.replace("implements PlacementFilter", "extends PlacementFilter")
        text = text.replace("context.level()", "context.getLevel()")
        text = text.replace("    public static final MapCodec", "    private static final MapCodec")
        text = text.replace("new OutsideBuildings());",
                            "new OutsideBuildings());\n"
                            "    public static final PlacementModifierType<OutsideBuildings> TYPE = OutsideBuildings::codec;")
        text = method(text, "public MapCodec<OutsideBuildings> codec()", """    /** 旧版放置修饰器按类型登记编解码器 */
    private static MapCodec<OutsideBuildings> codec() {
        return CODEC;
    }

    /** 保存森林和野草的配置时使用同一个登记项 */
    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }""")
    if name == "ArenaRegistry":
        text = registry(target, text)
    if name == "PreviewLoading":
        text = text.replace("仅处理执行过创造入口命令的玩家，同一批访客只申请一次同一地点的票",
                            "为正在操作演算庭的访客保留整块主板，入口处的多名访客共用一次加载")
        text = text.replace("        if (level.dimension() != Passage.VALLEY || !player.isCreative()) {",
                            """        if (CourtLoading.operating(level, player)) {
            load(level, Site.COMPUTER);
        }
        if (level.dimension() != Passage.VALLEY || !player.isCreative()) {""")
        text = text.replace("level.getServer().getScheduledEvents()", "level.getServer().getWorldData().overworldData().getScheduledEvents()")
        text = text.replace("addTicketWithRadius(TicketType.PORTAL, center, site.radius + TICKING_MARGIN)",
                            "addRegionTicket(TicketType.PORTAL, center, site.radius + TICKING_MARGIN, center.getWorldPosition())")
    if name == "Foundation":
        text = text.replace('tag.getIntOr("floor", 0)', 'tag.getInt("floor")')
        text = text.replace('tag.getIntOr("margin", 0)', 'tag.getInt("margin")')
    if name == "Passage":
        text = passage(target, text)
    if name == "GuardianSpawnMixin":
        spawn = "Ljava/util/function/Consumer;"
        if target.early:
            spawn = "Lnet/minecraft/network/chat/Component;Lnet/minecraft/world/entity/player/Player;"
        if target.java17:
            spawn = "Lnet/minecraft/nbt/CompoundTag;" + spawn
        text = text.replace("Lnet/minecraft/world/entity/PostSpawnProcessor;", spawn)
    return text


def registry(target, text):
    """保存每个场地的原生守卫编号和战斗进度，编码仍使用 ArenaSession"""
    text = drop_import(text, "SavedDataType")
    text = add_import(text, "net.minecraft.nbt.CompoundTag")
    text = add_import(text, "dev.sapphirelogic.resonance.tools.storage.SavedTags")
    text = text.replace("!chunk.contains(pos)", "!chunk.equals(new net.minecraft.world.level.ChunkPos(pos))")
    text = text.replace("chunk.x(), chunk.z()", "chunk.x, chunk.z")
    text = text.replace("END_LEVEL_TICK", "END_WORLD_TICK")
    text = text.replace('ResourceLocation ID = ResourceLocation.parse("sapphirelogic_resonance:arenas")',
                        'String ID = "sapphirelogic_resonance_arenas"')
    field = "    private static final SavedDataType<ArenaRegistry> TYPE = "
    text = text.replace(field + "new SavedDataType<>(ID, ArenaRegistry::new, CODEC, null);\n", "")
    load = "ArenaRegistry::load"
    create = "ArenaRegistry::load, ArenaRegistry::new"
    provider = ""
    if not target.java17:
        text = add_import(text, "net.minecraft.core.HolderLookup")
        provider = ", HolderLookup.Provider registries"
        text = text.replace("    private static AttachmentType<UUID>",
                            """    private static final SavedData.Factory<ArenaRegistry> TYPE = new SavedData.Factory<>(
            ArenaRegistry::new, ArenaRegistry::load, null);
    private static AttachmentType<UUID>""")
        load = "TYPE"
        create = "TYPE"
    text = text.replace("getDataStorage().get(TYPE)", "getDataStorage().get(" + load + ", ID)")
    text = text.replace("getDataStorage().computeIfAbsent(TYPE)", "getDataStorage().computeIfAbsent(" + create + ", ID)")
    extra = """
    /** 每个维度从自己的数据文件里读取上一场的战斗记录 */
    private static ArenaRegistry load(CompoundTag dataPROVIDER) {
        return SavedTags.read(data, "Arenas", CODEC).orElseGet(ArenaRegistry::new);
    }

    /** 原版保存世界时同时写入三种守卫的战果 */
    @Override
    public CompoundTag save(CompoundTag dataPROVIDER) {
        SavedTags.write(data, "Arenas", CODEC, this);
        return data;
    }
"""
    return text.rstrip()[:-1] + extra.replace("PROVIDER", provider) + "}\n"


def passage(target, text):
    """短期区块票覆盖入口所在区域，主线程只轮询就绪状态，不循环等待"""
    text = drop_import(text, "TeleportTransition")
    text = drop_import(text, "CompletableFuture")
    text = drop_import(text, "ServerFunctionManager")
    text = text.replace("TeleportTransition", "ArrivalPoint")
    text = text.replace("source = player.level();", "source = player.serverLevel();")
    text = text.replace("    private CompletableFuture<?> chunks;", "    private ChunkPos center;\n    private int radius;")
    text = text.replace("if (!chunks.isDone() && source.getGameTime() < expires)", "if (!ready() && source.getGameTime() < expires)")
    text = text.replace("chunks.isDone() && !chunks.isCompletedExceptionally() && target.isLoaded(destination)", "ready()")
    text = text.replace("player.teleport(transition) != null", "transition.move(player, target)")
    text = text.replace("ServerPlayer.RespawnConfig config = player.getRespawnConfig();", "BlockPos bed = player.getRespawnPosition();")
    text = text.replace("config.respawnData().dimension()", "player.getRespawnDimension()")
    text = text.replace("config != null", "bed != null")
    text = text.replace("            BlockPos bed = config.respawnData().pos();\n", "")
    text = text.replace("target.getRespawnData().pos()", "target.getSharedSpawnPos()")
    text = text.replace("target.getRespawnData().yaw()", "target.getSharedSpawnAngle()")
    text = text.replace("        chunks = target.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL, center, radius);",
                        """        this.center = center;
        this.radius = radius;
        target.getChunkSource().addRegionTicket(TicketType.PORTAL, center, radius + 2, point);
    }

    /** 等待整座入口可用后再放置建筑，任何一角尚未载入时留到下一刻继续 */
    private boolean ready() {
        for (int x = center.x - radius; x <= center.x + radius; x = x + 1) {
            for (int z = center.z - radius; z <= center.z + radius; z = z + 1) {
                if (target.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return target.isLoaded(destination);""")
    text = text.replace("new ArrivalPoint(target, spawn, Vec3.ZERO, yaw, 0.0F, ArrivalPoint.PLACE_PORTAL_TICKET)",
                        "new ArrivalPoint(spawn, yaw)")
    landing = "new ArrivalPoint(target, Vec3.atBottomCenterOf(feet), Vec3.ZERO,\n"
    text = text.replace(landing + "                yaw, 0.0F, ArrivalPoint.PLACE_PORTAL_TICKET)",
                        "new ArrivalPoint(Vec3.atBottomCenterOf(feet), yaw)")
    text = method(text, "private ArrivalPoint personalSpawn(", """    /** 睡床消失时再回到世界出生点，床边已有人时改选附近的安全位置 */
    private ArrivalPoint personalSpawn(ServerPlayer player) {
        if (player.getRespawnDimension() != Level.OVERWORLD || !destination.equals(player.getRespawnPosition())) {
            return null;
        }
        Vec3 point = ArrivalPoint.bed(player, target, destination);
        if (point == null) {
            return null;
        }
        Vec3 exact = SafeLanding.spawn(target, BlockPos.containing(point));
        if (exact != null) {
            return new ArrivalPoint(exact, player.getRespawnAngle());
        }
        return onGround(SafeLanding.near(target, destination), player.getRespawnAngle());
    }""")
    text = text.replace("ServerFunctionManager.execute(", "functions.execute(")
    for field in ("ready", "sanctum_checked"):
        text = text.replace('getBooleanOr("' + field + '", false)', 'getBoolean("' + field + '")')
    return text
