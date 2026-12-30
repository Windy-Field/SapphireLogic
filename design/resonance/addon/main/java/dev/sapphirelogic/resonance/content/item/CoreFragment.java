package dev.sapphirelogic.resonance.content.item;

import dev.sapphirelogic.resonance.tools.content.ValleyMaterials;
import dev.sapphirelogic.tools.item.CreativeSection;
import dev.sapphirelogic.tools.item.ItemCatalog;

/** 主世界的共鸣遗迹每座保留一枚碎片，来源由遗迹战利品表决定 */
public final class CoreFragment implements ValleyMaterials {
    public static final String ID = "core_fragment";

    /** 碎片和完整的门芯放在一起，便于找到遗迹的两件物品 */
    @Override
    public void define(ItemCatalog items) {
        var fragment = items.add(ID + ".png", "门芯碎片", "Resonance Core Fragment");
        fragment.inSection(CreativeSection.RELICS, 10);
    }
}
