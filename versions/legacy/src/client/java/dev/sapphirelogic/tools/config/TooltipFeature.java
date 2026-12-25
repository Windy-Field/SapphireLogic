package dev.sapphirelogic.tools.config;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 每个实现类提供一个可选提示，配置页根据发现的实现自动生成开关 */
public interface TooltipFeature {
    /** 返回稳定的配置键，改显示名时保留这个键 */
    String key();

    /** 决定玩家第一次打开菜单时开关是否开启 */
    boolean defaultEnabled();

    /** 在原有提示后追加信息，保留其他模组已经写入的内容 */
    void append(ItemStack stack, ResourceLocation id, List<Component> lines);
}
