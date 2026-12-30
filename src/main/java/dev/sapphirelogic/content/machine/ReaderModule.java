package dev.sapphirelogic.content.machine;

import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.CreativeTabOrder;
import dev.sapphirelogic.tools.item.ItemDefinition;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 电路包负责读带机和纸带，沿用谐振界早期的注册名以便读取原有世界 */
public final class ReaderModule {
    public static final String MOD_ID = "sapphirelogic_resonance";
    public static final Identifier READER = Identifier.tryParse(MOD_ID + ":tape_reader");
    public static final Identifier TAPE = Identifier.tryParse(MOD_ID + ":punched_tape");
    private static final ItemDefinition MACHINE = ItemDefinition.forBlock("tape_reader.png", "蓝晶读带机", "Tape Reader");
    private static final ItemDefinition PAPER = new ItemDefinition("punched_tape.png", "打孔纸带", "Punched Tape");

    public static final ReaderBlock BLOCK = ReaderPlatform.createReader(READER);
    public static final Item STRIP = createTape();
    public static final BlockEntityType<ReaderEntity> ENTITY = ReaderPlatform.createEntity(BLOCK);
    public static final MenuType<ReaderMenu> MENU = new MenuType<>(ReaderMenu::new, FeatureFlags.VANILLA_SET);

    /** 每张纸带只存一个程序，防止打孔时误修改一整叠物品 */
    private static Item createTape() {
        PAPER.inSection(CreativeSection.TIMING, 40);
        PAPER.stacksTo(1);
        return new Item(ReaderPlatform.properties(PAPER, TAPE));
    }

    /** 读带机和纸带一起放在节拍元件后面，保留原有存档里的物品名 */
    public static void register(CreativeTabOrder tabs) {
        MACHINE.inSection(CreativeSection.TIMING, 30);
        Registry.register(BuiltInRegistries.BLOCK, READER, BLOCK);
        Item.Properties properties = ReaderPlatform.properties(MACHINE, READER);
        BlockItem reader = new BlockItem(BLOCK, properties);
        Registry.register(BuiltInRegistries.ITEM, READER, reader);
        Registry.register(BuiltInRegistries.ITEM, TAPE, STRIP);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, READER, ENTITY);
        Registry.register(BuiltInRegistries.MENU, READER, MENU);
        tabs.add(MACHINE, reader);
        tabs.add(PAPER, STRIP);
    }
}
