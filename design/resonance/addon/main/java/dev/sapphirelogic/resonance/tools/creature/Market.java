package dev.sapphirelogic.resonance.tools.creature;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 用本模组的蓝宝石结算，收购和出售分开填写，避免把价格写反 */
public final class Market {
    private static final String CURRENCY = "sapphirelogic:sapphire";
    private final MerchantOffers offers;
    private final Item sapphire;

    /** 接收当前村民自己的货单，等模组物品全部注册后再查找 */
    public Market(MerchantOffers offers) {
        this.offers = offers;
        sapphire = item(CURRENCY);
    }

    /** 玩家交原料换一颗蓝宝石，原料限于表中指定的原版物品 */
    public void buy(Item material, int amount, int stock) {
        exchange(material, amount, sapphire, 1, stock);
    }

    /** 玩家交蓝宝石，拿走指定数量的商品 */
    public void sell(int price, String goods, int amount, int stock) {
        exchange(sapphire, price, item(goods), amount, stock);
    }

    /** 让原版交易菜单处理材料消耗、剩余次数和取走商品 */
    private void exchange(Item cost, int quantity, Item goods, int amount, int stock) {
        ItemCost payment = new ItemCost(cost, quantity);
        ItemStack result = new ItemStack(goods, amount);
        offers.add(new MerchantOffer(payment, result, stock, 0, 0.0F));
    }

    /** 商品 ID 有误时直接报出名称，避免登记空物品 */
    private Item item(String name) {
        Item result = BuiltInRegistries.ITEM.getValue(Identifier.parse(name));
        if (result == null || result == Items.AIR) {
            throw new IllegalArgumentException("商品不存在 " + name);
        }
        return result;
    }
}
