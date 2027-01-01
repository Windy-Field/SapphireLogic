"""旧版生物注册、攻击间隔、守卫传送和村民作息"""
import re
from changes import add_import, drop_import, method, section


def builder(target, text):
    """使用 Fabric 的注册入口，不要求原版为新生物提供旧存档的转换规则"""
    if not target.java17:
        # 1.21.1 继续沿用可调眼高的原版构造器，空转换编号由 Fabric 的对象构建接口支持
        return text.replace("builder.build(key.location().toString())", "builder.build(null)")
    text = add_import(text, "net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder")
    text = add_import(text, "net.minecraft.world.entity.EntityDimensions")
    text = text.replace("EntityType.Builder<", "FabricEntityTypeBuilder<")
    text = text.replace("EntityType.Builder.of(factory, category)", "FabricEntityTypeBuilder.create(category, factory)")
    for name in ("LiftCar", "ClockHand"):
        old = "EntityType.Builder.of(" + name + "::new, MobCategory.MISC)"
        new = "FabricEntityTypeBuilder.create(MobCategory.MISC, " + name + "::new)"
        text = text.replace(old, new)
    text = text.replace("var builder = FabricEntityTypeBuilder.create(MobCategory.MISC, LiftCar::new);",
                        "FabricEntityTypeBuilder<LiftCar> builder = FabricEntityTypeBuilder.create(MobCategory.MISC, LiftCar::new);")
    text = re.sub(r"builder\.sized\(([^;]+)\);", r"builder.dimensions(EntityDimensions.scalable(\1));", text)
    text = text.replace("builder.clientTrackingRange(", "builder.trackRangeChunks(")
    text = text.replace("builder.updateInterval(", "builder.trackedUpdateRate(")
    text = text.replace("builder.noSummon()", "builder.disableSummon()")
    text = text.replace("builder.build(ID.toString())", "builder.build()")
    return text.replace("builder.build(key.location().toString())", "builder.build()")


def creatures(target, name, text):
    """战斗节拍和伤害值继续由内容类决定，旧版只改变进入原版的方式"""
    text = text.replace("protected boolean shouldDropLoot(ServerLevel level)", "protected boolean shouldDropLoot()")
    text = text.replace("super.shouldDropLoot(level)", "super.shouldDropLoot()")
    text = text.replace("public void kill(ServerLevel level)", "public void kill()")
    text = text.replace("hasHome()", "hasRestriction()")
    text = text.replace("MobEffects.SLOWNESS", "MobEffects.MOVEMENT_SLOWDOWN")
    text = text.replace(" || effect.is(MobEffects.FREEZING)", "")
    text = text.replace("player.syncVelocity", "player.hurtMarked")
    text = text.replace("type.create(level, MobSpawnType.MOB_SUMMONED)", "type.create(level)")
    text = text.replace("type.create(level, MobSpawnType.COMMAND)", "type.create(level)")
    text = text.replace(".entityTags()", ".getTags()")
    text = text.replace("Vector3fc", "Vector3f")
    if text.count("import org.joml.Vector3f;") > 1:
        text = text.replace("import org.joml.Vector3f;\n", "", 1)
    for sound in ("SHIELD_BLOCK", "SHIELD_BREAK", "GENERIC_EAT"):
        text = text.replace("SoundEvents." + sound + ".value()", "SoundEvents." + sound)
    if name != "DustColor" and "new DustParticleOptions(" in text:
        text = add_import(text, "dev.sapphirelogic.resonance.tools.combat.DustColor")
        text = text.replace("new DustParticleOptions(", "DustColor.make(")
    if name == "Family":
        text = text.replace("        attributes.add(Attributes.TEMPT_RANGE, 12.0);\n", "")
        text = text.replace("        if (!drops) {\n        }\n", "")
    if name == "ArenaGuardian":
        text = guardian(target, text)
    if name == "ArenaBinding":
        text = text.replace("ArenaSite.at(player.level()", "ArenaSite.at(player.serverLevel()")
    if name == "ArenaCommands":
        text = drop_import(text, "CommandPermissionLevels")
        text = text.replace("Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS)", "ArenaCommands::administrator")
        text = text.replace("    /**", """    /** 修改旧场地登记需要原版管理员权限 */
    private static boolean administrator(net.minecraft.commands.CommandSourceStack source) {
        return source.hasPermission(3);
    }

    /**""", 1)
    if name == "ArenaAudience":
        text = text.replace("new ServerBossEvent(guardian.getUUID(), guardian.getDisplayName(),", "new GuardianBar(guardian,")
    if name == "Listener":
        text = text.replace(" && !source.is(DamageTypes.MACE_SMASH)", "")
        text = text.replace("isWithinEntityInteractionRange", "canInteractWithEntity")
    if name == "EchoProwler":
        text = text.replace("detects(LivingEntity target, ServerLevel level)", "detects(LivingEntity target)")
        text = text.replace("detects(target, getServerLevel(mob))", "detects(target)")
    if name == "GaleKite":
        text = text.replace("doHurtTarget(level, target)", "doHurtTarget(target)")
        text = section(text, "                float force =", "                level.sendParticles(ParticleTypes.SMALL_GUST",
                       "                target.knockback(0.48, getX() - target.getX(), getZ() - target.getZ());\n")
        text = drop_import(text, "Attributes")
    if name == "ClockworkSoldier":
        text = text.replace("public boolean doHurtTarget(ServerLevel level, Entity target) {",
                            "public boolean doHurtTarget(Entity target) {\n        ServerLevel level = (ServerLevel) level();")
    if name == "Reedback":
        text = text.replace("spawnAtLocation(server, reed)", "spawnAtLocation(reed)")
        if not target.java17:
            text = text.replace("brush.hurtAndBreak(1, player, hand)", "brush.hurtAndBreak(1, player, getSlotForHand(hand))")
    if name == "ValeAnimal":
        text = text.replace("lure, false, 1.65", "lure, false")
    if name == "ValeMonster":
        text = text.replace("private final int windup;", "private final int windup;\n        private final int interval;")
        text = text.replace("super(ValeMonster.this, 1.0, true, cooldown);",
                            "super(ValeMonster.this, 1.0, true);\n            interval = cooldown;")
        text = text.replace("        /**", """        /** 原版在攻击后读取间隔，沿用该种生物的冷却配置 */
        @Override
        protected int getAttackInterval() {
            return adjustedTickDelay(interval);
        }

        /**""", 1)
    if name == "ValeMerchant":
        text = text.replace("ResourceKey<VillagerProfession>", "VillagerProfession")
        text = text.replace("withProfession(level.registryAccess(), job)", "setProfession(job)")
        text = text.replace("protected void updateTrades(ServerLevel level)", "protected void updateTrades()")
        text = section(text, "    public boolean shouldRestock(ServerLevel level)", "        if (workday != today)",
                       """    public boolean shouldRestock() {
        ServerLevel level = (ServerLevel) level();
        long today = level.getDayTime() / CLOCK_DAY;
""")
        text = drop_import(text, "ResourceKey")
    if name == "IndigoWeaver":
        text = text.replace("Items.WOOL", "Items.WHITE_WOOL")
    if name == "KnightDetour":
        text = text.replace(".horizontal()", ".multiply(1, 0, 1)")
        text = text.replace("side.getUnitVec3()", "Vec3.atLowerCornerOf(side.getNormal())")
        text = text.replace("body.move(here).collidedAlongVector(step, obstacles)", "BlockedPath.hits(body.move(here), step, obstacles)")
        text = text.replace("shoulders.collidedAlongVector(line, obstacles)", "BlockedPath.hits(shoulders, line, obstacles)")
    return text


def guardian(target, text):
    """锁定原生场地，指令传送也不能把已登记的守卫带出场外"""
    text = drop_import(text, "TeleportTransition")
    text = drop_import(text, "PositionMoveRotation")
    text = text.replace("canTeleport(", "canChangeDimensions(")
    text = text.replace("PushReaction.IGNORE_ENTITY", "PushReaction.IGNORE")
    text = text.replace("void onRemoval(", "void remove(")
    text = text.replace("super.onRemoval(reason)", "super.remove(reason)")
    text = method(text, "public Entity teleport(", """    /** 旧版传送指令传入最终坐标和相对转向，先核对落点所属的挑战区 */
    @Override
    public boolean teleportTo(ServerLevel target, double x, double y, double z,
                              java.util.Set<net.minecraft.world.entity.RelativeMovement> relative, float yaw, float pitch) {
        if (target != level() || !binding.allowsMove(target, new Vec3(x, y, z))) {
            return false;
        }
        return super.teleportTo(target, x, y, z, relative, yaw, pitch);
    }""")
    return text
