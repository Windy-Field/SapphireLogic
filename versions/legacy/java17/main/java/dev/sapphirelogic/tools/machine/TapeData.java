package dev.sapphirelogic.tools.machine;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 把纸带打孔结果和可读说明保存到物品，旧存档仍用同一个数据键 */
final class TapeData {
    private static final String PATTERN = "sapphirelogic_pattern";
    private static final TagKey<Item> BLANKS = TagKey.create(Registries.ITEM,
            ResourceLocation.tryParse("sapphirelogic_resonance:blank_tape"));

    /** 空白材料必须是普通物品，避免误用改过名的信件或附带内容的纸张 */
    static boolean isBlank(ItemStack stack) {
        return stack.is(BLANKS) && !stack.hasTag();
    }

    /** 空槽和未打孔的物品都没有程序 */
    static int pattern(ItemStack tape) {
        CompoundTag tag = tape.getTag();
        if (tag == null) {
            return 0;
        }
        return tag.getInt(PATTERN);
    }

    /** 旧版将程序存在物品标签中，用原版 Lore 显示八个孔 */
    static void save(ItemStack result, int code, String label) {
        result.getOrCreateTag().putInt(PATTERN, code);
        Style style = Style.EMPTY.withColor(0x64CEF5).withItalic(false);
        Component line = Component.literal(label).withStyle(style);
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        result.getOrCreateTagElement("display").put("Lore", lore);
    }
}
