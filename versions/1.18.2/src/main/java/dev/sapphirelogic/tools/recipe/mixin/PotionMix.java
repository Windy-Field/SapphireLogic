package dev.sapphirelogic.tools.recipe.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 1.18.2 的 Fabric API 缺少酿造注册入口，只开放原版的单条登记方法 */
@Mixin(PotionBrewing.class)
public interface PotionMix {
    /** 添加一种药水和试剂的组合，实际方法由 Mixin 提供 */
    @Invoker("addMix")
    static void sapphirelogicAdd(Potion input, Item reagent, Potion output) {
        throw new AssertionError("酿造配方注册入口未加载");
    }
}
