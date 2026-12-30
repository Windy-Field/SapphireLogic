package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 只有可加工材料的设备才开放手动投料口 */
public interface FeedPort {
    /** 判断指定材料可否交给机身 */
    boolean accepts(ItemStack stack);

    /** 仅服务端消耗成功放入的材料 */
    void insert(Player player, ItemStack stack);
}
