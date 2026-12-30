package dev.sapphirelogic.tools.viewer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 一页配方只保存展示数据，不修改游戏的合成或装配逻辑 */
public final class ViewerRecipe {
    private static final String PAGE_NAME = "([a-z0-9_.-]+:)?[a-z0-9_./-]+";
    public final ViewerGroup group;
    public final String path;
    public final String name;
    public final ItemStack output;
    public final Component instruction;
    private final List<Input> slots = new ArrayList<>();
    public final List<Input> inputs = Collections.unmodifiableList(slots);

    /** 用注册名标识页面，用本地化文字说明选门或摆放方式 */
    public ViewerRecipe(ViewerGroup group, String name, ItemStack output, Component instruction) {
        if (!name.matches(PAGE_NAME)) {
            throw new IllegalArgumentException("无效的配方展示编号 " + name);
        }
        if (output.isEmpty() || instruction == null) {
            throw new IllegalArgumentException("配方展示页缺少成品或说明 " + name);
        }
        this.group = group;
        this.name = name;
        this.path = "viewer/" + group.path + "/" + name.replace(':', '/');
        this.output = output.copy();
        this.instruction = instruction;
    }

    /** 位置按行列记录，便于三个查看器使用不同的绘制接口 */
    public void add(int column, int row, List<ItemStack> choices) {
        if (column < 0 || column >= ViewerLayout.GRID_SIZE || row < 0 || row >= ViewerLayout.GRID_SIZE) {
            throw new IllegalArgumentException("配方槽位超出展示范围 " + path);
        }
        if (choices.isEmpty()) {
            throw new IllegalArgumentException("配方槽位没有原料 " + path);
        }
        for (Input slot : slots) {
            if (slot.column == column && slot.row == row) {
                throw new IllegalArgumentException("配方槽位重复 " + path);
            }
        }
        slots.add(new Input(column, row, choices));
    }

    /** 同一个槽的多种材料轮流显示，查询任意一种都能找到用途 */
    public static final class Input {
        public final int column;
        public final int row;
        public final List<ItemStack> choices;

        /** 只保留本页的物品副本，不让查看器改动机器的配方 */
        private Input(int column, int row, List<ItemStack> choices) {
            this.column = column;
            this.row = row;
            List<ItemStack> copies = new ArrayList<>();
            for (ItemStack choice : choices) {
                if (choice.isEmpty()) {
                    throw new IllegalArgumentException("配方展示原料不能为空");
                }
                copies.add(choice.copy());
            }
            this.choices = List.copyOf(copies);
        }
    }
}
