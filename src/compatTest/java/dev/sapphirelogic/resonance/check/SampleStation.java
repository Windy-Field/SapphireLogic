package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.viewer.ViewerExtension;
import dev.sapphirelogic.tools.viewer.ViewerGroup;
import dev.sapphirelogic.tools.viewer.ViewerRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** 在独立测试模组里接入原版切石机，只使用公开的分类接口 */
public final class SampleStation implements ViewerExtension {
    static final String NAME = "test_stonecutting";
    static final String MISSING = "test_absent";
    private final ViewerGroup station = new ViewerGroup(NAME, "minecraft:stonecutter", this::pages);

    /** 模拟两个配置错误，确认它们不能挤掉本体和随后注册的正常分类 */
    @Override
    public List<ViewerGroup> groups() {
        if (!enabled()) {
            return List.of();
        }
        var conflict = new ViewerGroup("assembly", "minecraft:stonecutter", List::of);
        var absent = new ViewerGroup(MISSING, "sapphirelogic_court_trial:absent", List::of);
        return List.of(conflict, absent, station);
    }

    /** 常规验收保持原始分类，只有扩展用例才会出现测试分类 */
    static boolean enabled() {
        return System.getProperty("vale.life", "").startsWith("ViewerExtension");
    }

    /** 同一页故意提交两次，查看器里只应收录一份 */
    private List<ViewerRecipe> pages() {
        var output = new ItemStack(Items.STONE_SLAB, 2);
        var label = Component.translatable("block.minecraft.stonecutter");
        var page = new ViewerRecipe(station, "stone_slab", output, label);
        page.add(1, 1, List.of(new ItemStack(Items.STONE)));
        return List.of(page, page);
    }
}
