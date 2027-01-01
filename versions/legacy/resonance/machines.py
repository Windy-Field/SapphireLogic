"""统一旧版方块交互、机器拆除、物品分组和植物生长的接口"""
from changes import add_import, drop_import, method, section


def prepare(target, name, text):
    """按模块处理方块工厂和右键回调，配方、速度、物品上限仍由原模块决定"""
    if name in ("ValleyBlocks", "SpawnEggs"):
        text = groups(target, name, text)
    if name == "MachineModule":
        text = text.replace("new BlockEntityType<MachineEntity>(this::createUnit, Set.of(block))",
                            "BlockEntityType.Builder.of(this::createUnit, block).build(null)")
        text = drop_import(text, "Set")
    if name == "MachineBlock":
        text = machine(target, text)
    if name == "AxleBlock":
        text = method(text, "void affectNeighborsAfterRemoval(", """    /** 轴真正拆下后通知同轴机器，不因转速变化中断正在进行的加工 */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server) {
            Transmission.changed(server, pos, axis(state));
        }
    }""")
        text = add_import(text, "net.minecraft.world.level.Level")
    if name == "PowerHousing":
        text = text.replace("getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side)",
                            "getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)")
    if name in ("MachineBlock", "PowerHousing"):
        text = use_item(target, text)
    if name == "BatchMachine":
        text = drop_import(text, "Prediction")
        text = text.replace("placeItemBackInInventory(taken, Prediction.SERVER_ONLY)", "placeItemBackInInventory(taken)")
    if name == "ProcessTable":
        text = text.replace("BuiltInRegistries.ITEM.get(step.input())", "BuiltInRegistries.ITEM.getTag(step.input())")
    if name == "GatePanel":
        text = text.replace("net.minecraft.world.level.block.sounds.BlockSoundSets", "net.minecraft.world.level.block.SoundType")
        text = text.replace("BlockSoundSets.WOOD", "SoundType.WOOD")
        text = text.replace(".of().setId(key)", ".of()")
        text = text.replace("PushReaction.IMMOVEABLE", "PushReaction.BLOCK")
    if name == "GateUnit":
        text = text.replace("net.minecraft.world.entity.vehicle.boat.AbstractBoat", "net.minecraft.world.entity.vehicle.Boat")
        text = text.replace("instanceof AbstractBoat", "instanceof Boat")
        text = text.replace("    @Override\n    public void preRemoveSideEffects(BlockPos pos, BlockState state)", "    public void openPanels()")
        text = text.replace("        super.preRemoveSideEffects(pos, state);\n", "")
    if name == "WheelChannel":
        text = text.replace("water.isFalling()", "water.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING)")
    if name == "LiftCar":
        text = drop_import(text, "InterpolationHandler")
        text = drop_import(text, "LinearInterpolationHandler")
        text = method(text, "protected InterpolationHandler createInterpolationHandler(", "")
    if name == "WildCrop":
        text = crop(target, text)
    if name == "AmberReed":
        text = text.replace("FluidTags.SUPPORTS_SUGAR_CANE_ADJACENTLY", "FluidTags.WATER")
    if name == "Bellfinch":
        text = text.replace("level.gamerules.GameRules", "level.GameRules")
        text = text.replace("getGameRules().get(GameRules.MOB_GRIEFING)", "getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)")
    if name == "IndigoWeaver":
        text = text.replace("Items.WHITE_WOOL.pick(net.minecraft.world.item.DyeColor.WHITE)", "Items.WHITE_WOOL")
    return text


def groups(target, name, text):
    """按原有栏目添加额外物品，刷怪蛋仍遵守守卫是否允许手动生成的规则"""
    text = text.replace("net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents",
                        "net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents")
    text = text.replace("net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput",
                        "net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries")
    text = text.replace("FabricCreativeModeTabOutput", "FabricItemGroupEntries")
    text = text.replace("CreativeModeTabEvents.modifyOutputEvent", "ItemGroupEvents.modifyEntriesEvent")
    if name == "SpawnEggs":
        text = drop_import(text, "DispenseBehaviorIds")
        text = text.replace("EntityType<?> type", "EntityType<? extends net.minecraft.world.entity.Mob> type")
        text = section(text, "        properties.spawns(type);", "        Item egg =", "")
        text = text.replace("new SpawnEggItem(properties)", "new SpawnEggItem(type, 0x247F86, 0xE09D53, properties)")
    return text


def machine(target, text):
    """拆除时先退还两格库存并打开闸门，方块状态更新不触发拆机"""
    text = drop_import(text, "Orientation")
    text = text.replace("Orientation orientation, boolean moved", "BlockPos changed, boolean moved")
    text = add_import(text, "net.minecraft.world.level.block.RenderShape")
    text = add_import(text, "net.minecraft.world.Containers")
    text = add_import(text, "dev.sapphirelogic.resonance.content.engineering.GateUnit")
    extra = """
    /** 旧版的带容器方块默认隐藏，机壳需要按方块模型显示 */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** 只在方块被替换时处理库存或闸板，维持机器与其方块实体的对应关系 */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockEntity unit = level.getBlockEntity(pos);
            if (unit instanceof BatchMachine contents) {
                Containers.dropContents(level, pos, contents);
            }
            if (unit instanceof GateUnit gate) {
                gate.openPanels();
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
"""
    if not target.java17:
        text = add_import(text, "com.mojang.serialization.MapCodec")
        extra = extra + """
    /** 机壳由已登记的机械模块提供，加载时沿用原来的实例 */
    @Override
    protected MapCodec<? extends MachineBlock> codec() {
        return MapCodec.unit(this);
    }
"""
    return text.rstrip()[:-1] + extra + "}\n"


def use_item(target, text):
    """1.21.1 分开处理空手和持物的返回值，早期版本共用一个右键入口"""
    if not target.java17:
        text = add_import(text, "net.minecraft.world.ItemInteractionResult")
        start = text.index("    protected InteractionResult useItemOn")
        end = text.index("\n    }", start)
        part = text[start:end].replace("InteractionResult", "ItemInteractionResult")
        part = part.replace("ItemInteractionResult.PASS", "ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION")
        part = part.replace("ItemInteractionResult.TRY_WITH_EMPTY_HAND", "ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION")
        return text[:start] + part + text[end:]
    return text


def crop(target, text):
    """保持植株每个年龄的轮廓，以及骨粉只推进一个生长阶段的规则"""
    text = drop_import(text, "BonemealSource")
    text = text.replace("VegetationBlock", "BushBlock")
    if not target.java17:
        text = add_import(text, "com.mojang.serialization.MapCodec")
        text = text.rstrip()[:-1] + """
    /** 方块类型由植物模块注册，加载时复用其生长条件 */
    @Override
    protected MapCodec<WildCrop> codec() {
        return MapCodec.unit(this);
    }
}
"""
    text = text.replace(", BonemealSource source", "")
    text = text.replace("Block.column(8, 0, 6)", "Block.box(4, 0, 4, 12, 6, 12)")
    text = text.replace("Block.column(11, 0, 11)", "Block.box(2.5, 0, 2.5, 13.5, 11, 13.5)")
    text = text.replace("Block.column(13, 0, 16)", "Block.box(1.5, 0, 1.5, 14.5, 16, 14.5)")
    return text
