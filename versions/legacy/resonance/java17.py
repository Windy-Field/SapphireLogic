"""Java 17 的四版共用的实体同步、机械和物品接口"""
import re
from changes import add_import, drop_import, method
import java17_client

NAMES = {
    "ResourceLocation.fromNamespaceAndPath(": "new ResourceLocation(",
    "ResourceLocation.withDefaultNamespace(": "new ResourceLocation(",
    "ResourceLocation.parse(": "new ResourceLocation(",
    "SoundEvents.COPPER_BULB_TURN_ON": "SoundEvents.COPPER_HIT",
    "SoundEvents.COPPER_BULB_TURN_OFF": "SoundEvents.COPPER_STEP",
    "ParticleTypes.SMALL_GUST": "ParticleTypes.CLOUD",
    "Blocks.POLISHED_TUFF": "Blocks.POLISHED_ANDESITE",
    "minecraft:waxed_copper_bulb": "minecraft:redstone_lamp",
    "Math.ceilDiv(stored * 13, CAPACITY)": "((stored * 13 + CAPACITY - 1) / CAPACITY)",
    "Math.ceilDiv(remaining, slots)": "(remaining + slots - 1) / slots",
    "Math.ceilDiv(display.charge, MARKS)": "(display.charge + MARKS - 1) / MARKS",
    "net.minecraft.util.Mth.clamp(ticks, 0, Integer.MAX_VALUE)": "(int) Math.max(0, Math.min(ticks, Integer.MAX_VALUE))",
    "net.minecraft.util.Mth.clamp(elapsed, 0, 100)": "(int) Math.max(0, Math.min(elapsed, 100))",
    "net.minecraft.util.Mth.clamp(amount, 0L, CAPACITY)": "Math.max(0L, Math.min(amount, CAPACITY))",
    "net.minecraft.util.Mth.clamp(getStoredEnergy(stack), 0L, CAPACITY)": "Math.max(0L, Math.min(getStoredEnergy(stack), CAPACITY))",
    ".getDefaultMaxStackSize()": ".getMaxStackSize()",
    "Item.ABSOLUTE_MAX_STACK_SIZE": "64",
    "ItemStack.isSameItemSameComponents": "ItemStack.isSameItemSameTags",
    "button.press(state, level, release, null)": "button.press(state, level, release)",
    "MobSpawnType.ignoresLightRequirements(reason)": "(reason == MobSpawnType.SPAWNER)",
    "effect.is(MobEffects.MOVEMENT_SLOWDOWN)": "effect.getEffect() == MobEffects.MOVEMENT_SLOWDOWN",
    "effect.is(MobEffects.LEVITATION)": "effect.getEffect() == MobEffects.LEVITATION"
}


def convert(target, name, text):
    """先按原版接口名称转换，再处理有实际行为差异的方法"""
    for current, old in NAMES.items():
        text = text.replace(current, old)
    for sound in ("TRIDENT_THROW", "GENERIC_EXPLODE", "ARMOR_EQUIP_CHAIN"):
        text = text.replace("SoundEvents." + sound + ".value()", "SoundEvents." + sound)
    text = re.sub(r"^( +)(food|stack)[.]consume[(]1, player[)];",
                  r"\1if (!player.isCreative()) {\n\1    \2.shrink(1);\n\1}", text, flags=re.MULTILINE)
    text = sync(name, text)
    text = creatures(name, text)
    text = blocks(name, text)
    text = world(target, name, text)
    return java17_client.adapt(name, text)


def sync(name, text):
    """父类登记通用字段后再加入本模组的同步项"""
    if "void defineSynchedData(" in text:
        for variable in ("data", "builder"):
            header = "void defineSynchedData(SynchedEntityData.Builder " + variable + ") {"
            if header in text:
                text = text.replace(header, "void defineSynchedData() {\n        SynchedEntityData " + variable + " = entityData;")
                text = text.replace("super.defineSynchedData(" + variable + ")", "super.defineSynchedData()")
    text = text.replace("void define(SynchedEntityData.Builder data)", "void define(SynchedEntityData data)")
    if name == "LiftCar":
        text = method(text, "public Vec3 getPassengerRidingPosition(", """    /** 让乘客的脚落在吊篮地板上 */
    @Override
    public double getPassengersRidingOffset() {
        return 0.25;
    }""")
    return text


def creatures(name, text):
    """没有原生体型属性的游戏版本，碰撞箱和模型从同一份比例计算"""
    if name == "Family":
        text = drop_import(text, "SpawnPlacementTypes")
        text = text.replace("SpawnPlacementTypes.ON_GROUND", "SpawnPlacements.Type.ON_GROUND")
        text = re.sub(r" *attributes.add\(Attributes[.](SCALE|EXPLOSION_KNOCKBACK_RESISTANCE|STEP_HEIGHT),.*?;\n", "", text)
        text = text.replace("attributes, health, 0, true);", "attributes, health, 0, scale);")
        text = text.replace("attributes, health, speed, category == MobCategory.MONSTER);", "attributes, health, speed, 1);")
        text = text.replace("boolean drops) {", "double scale) {")
        text = text.replace("builder.sized(width, height);", "builder.sized(width * (float) scale, height * (float) scale);")
        text = text.replace("        builder.eyeHeight(eyeLevel);\n", "")
    if name == "ArenaGuardian":
        text = text.replace("MobSpawnType reason, SpawnGroupData group)", "MobSpawnType reason, SpawnGroupData group, CompoundTag details)")
        text = text.replace("super.finalizeSpawn(level, difficulty, reason, group)",
                            "super.finalizeSpawn(level, difficulty, reason, group, details)")
        text = text.replace("canChangeDimensions(Level from, Level to)", "canChangeDimensions()")
        text = text.replace("return from == to && super.canChangeDimensions(from, to);", "return false;")
        text = text.replace("canBeLeashed()", "canBeLeashed(Player player)")
    if name in ("Listener", "PendulumColossus", "CopperKnight"):
        text = text.rstrip()[:-1] + """
    /** 旧版没有体型属性，渲染器直接读取本守卫的固定比例 */
    public float modelScale() {
        return SCALE;
    }
}
"""
    if name == "Listener":
        text = drop_import(text, "DataComponents")
        text = text.replace("tag.set(DataComponents.CUSTOM_NAME, ", "tag.setHoverName(")
        text = text.replace("!player.canInteractWithEntity(this, 0.5)", "getBoundingBox().distanceToSqr(player.getEyePosition()) > 12.25")
    if name == "ValeMonster":
        text = text.replace("checkAndPerformAttack(LivingEntity target)", "checkAndPerformAttack(LivingEntity target, double distance)")
        text = text.replace("super.checkAndPerformAttack(target)", "super.checkAndPerformAttack(target, distance)")
        text = text.replace("canPerformAttack(target)", "inReach(target, distance)")
        text = text.replace("        /** 起手和命中各检查一次", """        /** 冷却、距离和视线都满足要求才可以蓄力 */
        private boolean inReach(LivingEntity target, double distance) {
            return isTimeToAttack() && distance <= getAttackReachSqr(target) && hasLineOfSight(target);
        }

        /** 起手和命中各检查一次""")
    if name == "ValeAnimal":
        text = add_import(text, "net.minecraft.world.item.crafting.Ingredient")
        text = text.replace("Predicate<ItemStack> lure", "Ingredient lure")
        text = drop_import(text, "Predicate")
    if name == "WatchfulAnimal":
        text = add_import(text, "net.minecraft.world.item.crafting.Ingredient")
        text = text.replace("Predicate<ItemStack> lure", "Ingredient lure")
    if name in ("ChimeRam", "ReedOtter", "GlimmerHart", "Copperback", "Reedback"):
        food = {"ChimeRam": "Items.WHEAT", "ReedOtter": "Items.COD, Items.SALMON",
                "GlimmerHart": "Items.AMETHYST_SHARD", "Copperback": "Items.COPPER_INGOT",
                "Reedback": "BuiltInRegistries.ITEM.get(ValleyBlocks.id(AmberReed.ID))"}
        text = add_import(text, "net.minecraft.world.item.crafting.Ingredient")
        text = text.replace(name + "::likes", "Ingredient.of(" + food[name] + ")")
        if name != "ReedOtter" and "likes(" in text and text.count("likes(") == 1:
            text = method(text, "boolean likes(", "")
    if name == "Market":
        text = drop_import(text, "ItemCost")
        text = text.replace("ItemCost payment = new ItemCost(", "ItemStack payment = new ItemStack(")
    if name == "Reedback":
        text = text.replace("brush.hurtAndBreak(1, player, hand);", "brush.hurtAndBreak(1, player, new BrushBreak(hand));")
        text = text.rstrip()[:-1] + """
    /** 工具破损时要在正确的一只手播放动画 */
    private static final class BrushBreak implements java.util.function.Consumer<Player> {
        private final InteractionHand hand;

        /** 记住采收时使用的手 */
        BrushBreak(InteractionHand hand) {
            this.hand = hand;
        }

        /** 只有原版判定耐久耗尽时才会调用 */
        @Override
        public void accept(Player player) {
            player.broadcastBreakEvent(hand);
        }
    }
}
"""
    return text


def blocks(name, text):
    """旧版的空手和持物共用一个入口，喂料和电池交换仍由对应机型决定"""
    if name == "BatchMachine":
        text = text.replace("getMaxStackSize(stack)", "Math.min(getMaxStackSize(), stack.getMaxStackSize())")
        text = text.replace("stack.limitSize(Math.min(getMaxStackSize(), stack.getMaxStackSize()));",
                            "stack.setCount(Math.min(stack.getCount(), Math.min(getMaxStackSize(), stack.getMaxStackSize())));")
    if name in ("MachineBlock", "PowerHousing"):
        text = text.replace("    @Override\n    protected InteractionResult useItemOn", "    protected InteractionResult useItemOn")
        text = text.replace("InteractionResult.TRY_WITH_EMPTY_HAND", "InteractionResult.PASS")
    if name in ("MachineBlock", "ResonanceCore", "WildCrop", "GatePanel"):
        text = add_import(text, "net.minecraft.world.InteractionHand")
        text = text.replace("protected InteractionResult useWithoutItem(", "public InteractionResult use(")
        text = text.replace("Player player, BlockHitResult hit)", "Player player, InteractionHand hand, BlockHitResult hit)")
    if name == "MachineBlock":
        text = text.replace("        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof MachineEntity unit) {",
                            """        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            return useItemOn(held, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof MachineEntity unit) {""", 1)
    if name in ("PowerHousing", "GatePanel", "MachineBlock", "WildCrop", "AxleBlock"):
        for action in ("getShape", "getRenderShape", "onPlace", "tick", "neighborChanged", "rotate", "mirror", "hasAnalogOutputSignal",
                       "getAnalogOutputSignal", "isRandomlyTicking", "randomTick"):
            text = re.sub(r"protected (\w+ " + action + r"\()", r"public \1", text)
    if name == "WildCrop":
        text = text.replace("isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state)",
                            "isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client)")
    return text


def world(target, name, text):
    """把创世、传送和守卫的存档协议转换到 Java 17 时期的注册表"""
    if name == "Landmark":
        text = drop_import(text, "LiquidSettings")
        text = text.replace("turn, bounds, LiquidSettings.IGNORE_WATERLOGGING", "turn, bounds")
    if name in ("Landmark", "OutsideBuildings"):
        text = text.replace("private static MapCodec<" + name + "> codec()", "private static Codec<" + name + "> codec()")
        text = text.replace("        return CODEC;", "        return CODEC.codec();")
        text = add_import(text, "com.mojang.serialization.Codec")
    if name == "Foundation":
        text = text.replace("building.inflatedBy(margin, margin, margin)", "building.inflatedBy(margin)")
    if name == "ClockDisplay" and not target.early:
        text = add_import(text, "dev.sapphirelogic.resonance.tools.worldgen.mixin.ClockHandAccess")
        text = text.replace("part.setBlockState(", "((ClockHandAccess) (Object) part).sapphirelogicBlock(")
    if name == "ArrivalPoint":
        text = drop_import(text, "DimensionTransition")
        text = method(text, "static Vec3 bed(", """    /** 使用旧版睡床检查，床不存在时允许回退到世界出生点 */
    static Vec3 bed(ServerPlayer player, ServerLevel target, BlockPos bed) {
        var point = net.minecraft.world.entity.player.Player.findRespawnPositionAndUseSpawnBlock(
                target, bed, player.getRespawnAngle(), player.isRespawnForced(), false);
        return point.orElse(null);
    }""")
    if target.version == "1.20.1":
        text = attachment(name, text)
    return text


def attachment(name, text):
    """1.20.1 先建立存档数据的构造器，再绑定对应的持久编号"""
    if name == "LiftChoice":
        text = text.replace('recent = AttachmentRegistry.create(ValleyBlocks.id("lift_choices"), LiftChoice::persist);',
                            """var builder = AttachmentRegistry.<List<LiftChoice>>builder();
        persist(builder);
        recent = builder.buildAndRegister(ValleyBlocks.id("lift_choices"));""")
    if name == "Passage":
        text = text.replace("origin = AttachmentRegistry.create(key, Passage::saveOrigin);",
                            """var builder = AttachmentRegistry.<BlockPos>builder();
        saveOrigin(builder);
        origin = builder.buildAndRegister(key);""")
    if name == "ArenaRegistry":
        text = text.replace("original = AttachmentRegistry.create(STAMP, ArenaRegistry::persist);",
                            """var builder = AttachmentRegistry.<UUID>builder();
        persist(builder);
        original = builder.buildAndRegister(STAMP);""")
    return text
