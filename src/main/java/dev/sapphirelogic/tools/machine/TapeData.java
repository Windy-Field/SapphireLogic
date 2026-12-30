package dev.sapphirelogic.tools.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/** 把纸带打孔结果和可读说明保存到物品，旧存档仍用同一个数据键 */
final class TapeData {
    private static final String PATTERN = "sapphirelogic_pattern";
    private static final TagKey<Item> BLANKS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath("sapphirelogic_resonance", "blank_tape"));

    /** 空白材料必须是普通物品，避免误用改过名的信件或附带内容的纸张 */
    static boolean isBlank(ItemStack stack) {
        return stack.is(BLANKS) && ItemStack.isSameItemSameComponents(stack, stack.getItem().getDefaultInstance());
    }

    /** 将纸带的数据限制在八位内，无数据时默认全部闭合 */
    static int pattern(ItemStack tape) {
        CustomData data = tape.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getIntOr(PATTERN, 0);
    }

    /** 写入新孔位时保留玩家的其他自定义数据 */
    static void save(ItemStack result, int code, String label) {
        CompoundTag tag = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(PATTERN, code);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        Style text = Style.EMPTY.withColor(0x64CEF5).withItalic(false);
        Component description = Component.literal(label).withStyle(text);
        result.set(DataComponents.LORE, new ItemLore(List.of(description)));
    }
}
