package dev.sapphirelogic.tools.port.mixin;

import dev.sapphirelogic.tools.item.CreativeTabOrder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 只有 1.18.2 和 1.19.2 需要补充多栏展示 */
@Mixin(Item.class)
abstract class CreativeTabMixin {
    /** 对没有原版分组的模组物品按清单追加一次 */
    @Inject(method = "fillItemCategory", at = @At("TAIL"))
    private void sapphirelogicAddItem(CreativeModeTab tab, NonNullList<ItemStack> entries, CallbackInfo info) {
        Item item = (Item) (Object) this;
        if (CreativeTabOrder.includes(item, tab)) {
            entries.add(new ItemStack(item));
        }
    }
}
