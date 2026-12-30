package dev.sapphirelogic.tools.workbench;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 当前游戏版本的配方物品读写，槽位、扣料和装配规则均由公共菜单处理 */
final class WorkbenchItems {
    /** 按完整注册名查找物品 */
    static Item find(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(name));
    }

    /** 只合并相同物品和相同附加数据，保护改名或带特殊属性的材料 */
    static boolean canStack(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameTags(first, second);
    }

    /** 写入配方自带的方块状态，普通物品由调用处跳过 */
    static void applyProperties(ItemStack product, WorkbenchPlan plan) {
        CompoundTag properties = product.getOrCreateTagElement("BlockStateTag");
        for (String key : plan.blockProperties().keySet()) {
            properties.putString(key, plan.blockProperties().get(key));
        }
    }
}
