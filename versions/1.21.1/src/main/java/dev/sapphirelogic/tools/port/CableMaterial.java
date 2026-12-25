package dev.sapphirelogic.tools.port;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 接线、预览和拆线共用同一份材料规则，创造模式不记录消耗 */
public enum CableMaterial {
    SAPPHIRE("need_sapphire"),
    REDSTONE("need_redstone"),
    NONE("");

    private static final ResourceLocation DUST = ResourceLocation.fromNamespaceAndPath(SapphireLogic.MOD_ID, "sapphire_dust");
    public final String hint;

    /** 保存材料不匹配时的提示键 */
    CableMaterial(String hint) {
        this.hint = hint;
    }

    /** 单比特端口接蓝晶粉，四位端口接红石粉 */
    public static CableMaterial required(Socket socket) {
        if (socket.width == Socket.BUS) {
            return REDSTONE;
        }
        return SAPPHIRE;
    }

    /** 判断手上的物品能否用于接线 */
    public static CableMaterial held(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) {
            return REDSTONE;
        }
        if (stack.is(SAPPHIRE.item())) {
            return SAPPHIRE;
        }
        return NONE;
    }

    /** 旧存档的 true 表示当时扣过一份蓝晶粉，包括旧版四位线 */
    static CableMaterial load(String value) {
        if (value.equals("true") || value.equals(SAPPHIRE.name())) {
            return SAPPHIRE;
        }
        if (value.equals(REDSTONE.name())) {
            return REDSTONE;
        }
        return NONE;
    }

    /** 按实际消耗返还物品，端子改过模式也不影响掉落 */
    Item item() {
        if (this == REDSTONE) {
            return Items.REDSTONE;
        }
        if (this == SAPPHIRE) {
            return BuiltInRegistries.ITEM.get(DUST);
        }
        return Items.AIR;
    }
}
