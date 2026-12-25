package dev.sapphirelogic.tools.compat.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** 只读的展示接口。客户端可以接收合格配方，服务端不依赖任何查看器 */
public interface RecipePreview {
    /** 标记原来就能使用蓝晶的配方，保持原配方优先 */
    boolean hasBlueInput(List<Ingredient> inputs);

    /** 判断是否要展示原版配方对应的蓝晶做法 */
    boolean hasVanillaAlternative(String id);

    /** 有序配方给出真实行宽，无序配方用零表示自由摆放 */
    void accept(String id, ItemStack result, int width, List<Ingredient> inputs);
}
