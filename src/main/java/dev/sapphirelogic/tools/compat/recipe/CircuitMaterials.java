package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Map;

/** 只在标准合成配方的指定原料格允许单向替换，不向全局材料标签写入物品 */
public final class CircuitMaterials {
    private static final Map<Item, String> ALTERNATIVES = Map.of(
            Items.REDSTONE, "sapphirelogic:sapphire_dust",
            Items.REDSTONE_TORCH, "sapphirelogic:sapphire_torch"
    );

    /** 快速跳过与蓝晶材料无关的合成请求 */
    public static boolean isAlternative(ItemStack stack) {
        return !stack.isEmpty() && ALTERNATIVES.containsValue(id(stack));
    }

    /** 取出物品的完整注册名，避免不同模组的同名物品互相替代 */
    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** 只接受明确指定的原料和单一材料标签，通用粉末标签不扩大范围 */
    public static String alternative(Ingredient ingredient) {
        Item required = RecipePlatform.onlyItem(ingredient);
        if (required == null || !ALTERNATIVES.containsKey(required)) {
            return null;
        }
        if (!ingredient.test(new ItemStack(required))) {
            return null;
        }
        return ALTERNATIVES.get(required);
    }
}
