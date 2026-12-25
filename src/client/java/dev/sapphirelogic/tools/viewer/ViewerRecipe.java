package dev.sapphirelogic.tools.viewer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 一页配方只保存展示数据，不修改游戏的合成或装配逻辑 */
public final class ViewerRecipe {
    public final ViewerGroup group;
    public final String path;
    public final String name;
    public final ItemStack output;
    public final Component instruction;
    public final List<Input> inputs = new ArrayList<>();

    /** 用注册名标识页面，用本地化文字说明选门或摆放方式 */
    ViewerRecipe(ViewerGroup group, String name, ItemStack output, Component instruction) {
        this.group = group;
        this.name = name;
        this.path = "viewer/" + group.path + "/" + name.replace(':', '/');
        this.output = output;
        this.instruction = instruction;
    }

    /** 位置按行列记录，便于三个查看器使用不同的绘制接口 */
    void add(int column, int row, List<ItemStack> choices) {
        inputs.add(new Input(column, row, choices));
    }

    /** 同一个槽的多种材料轮流显示，查询任意一种都能找到用途 */
    public static final class Input {
        public final int column;
        public final int row;
        public final List<ItemStack> choices;

        /** 只复制列表，查看器适配时再按需复制物品 */
        private Input(int column, int row, List<ItemStack> choices) {
            this.column = column;
            this.row = row;
            this.choices = List.copyOf(choices);
        }
    }
}
