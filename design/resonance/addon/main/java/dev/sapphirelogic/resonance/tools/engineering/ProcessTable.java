package dev.sapphirelogic.resonance.tools.engineering;

import dev.sapphirelogic.resonance.tools.content.ValleyBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** 机器各有一张加工表，新增原料只需扩展物品标签 */
public final class ProcessTable {
    public static final int PULSE_CYCLES = 3;
    private final List<Step> steps = new ArrayList<>();

    /** 每次加工消耗一个输入，完成后一次交付全部产物 */
    public static final class Step {
        private final TagKey<Item> input;
        private final Identifier output;
        private final int count;
        private final int ticks;
        private final int highTicks;

        /** 将原料、单次产量、加工时长和脉冲要求合为一条配方 */
        public Step(TagKey<Item> input, Identifier output, int count, int ticks, int highTicks) {
            this.input = input;
            this.output = output;
            this.count = count;
            this.ticks = ticks;
            this.highTicks = highTicks;
        }

        /** 返回这种原料允许使用的物品标签 */
        public TagKey<Item> input() {
            return input;
        }

        /** 返回成品编号，便于在注册完成后查找实物 */
        public Identifier output() {
            return output;
        }

        /** 返回一次完成时应交付的件数 */
        public int count() {
            return count;
        }

        /** 返回加工总时长，脉冲配方则是一个完整周期的游戏刻数 */
        public int ticks() {
            return ticks;
        }

        /** 返回一个周期内要求通电的刻数，普通加工为零 */
        public int highTicks() {
            return highTicks;
        }

        /** 模组初始化的先后顺序不固定，真正查看或加工时才解析物品 */
        public Item result() {
            return BuiltInRegistries.ITEM.getValue(output);
        }

        /** 找不到产物时不接收原料，避免扣料后只得到空气 */
        public boolean available() {
            Item item = result();
            return item != null && item != Items.AIR && count <= item.getDefaultMaxStackSize();
        }
    }

    /** 注册时组件尚未绑定，先检查原版上限，实际出料前再核对物品的堆叠限制 */
    public void add(String tag, String result, int count, int ticks) {
        register(tag, result, count, ticks, 0);
    }

    /** 一个周期先亮后灭，亮灭时长都用游戏刻表示 */
    public void addPulse(String tag, String result, int highTicks, int lowTicks) {
        if (highTicks < 1 || lowTicks < 1) {
            throw new IllegalArgumentException("亮灭时长必须为正数 " + tag);
        }
        register(tag, result, 1, highTicks + lowTicks, highTicks);
    }

    /** 磨坊只用总时长，按信号加工的设备还会检查亮灯时长 */
    private void register(String tag, String result, int count, int ticks, int highTicks) {
        if (ticks < 1 || count < 1 || count > Item.ABSOLUTE_MAX_STACK_SIZE) {
            throw new IllegalArgumentException("加工时间或产量无效 " + tag);
        }
        var inputs = TagKey.create(Registries.ITEM, ValleyBlocks.id(tag));
        for (Step step : steps) {
            if (step.input().equals(inputs)) {
                throw new IllegalArgumentException("同一台机器重复登记了加工原料 " + tag);
            }
        }
        Identifier output;
        if (result.contains(":")) {
            output = Identifier.parse(result);
        } else {
            output = ValleyBlocks.id(result);
        }
        steps.add(new Step(inputs, output, count, ticks, highTicks));
    }

    /** 物品同时属于两张配方时停止处理，避免整合包意外把材料磨成别的东西 */
    public Step find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Step match = null;
        for (Step step : steps) {
            if (stack.is(step.input())) {
                if (match != null) {
                    return null;
                }
                match = step;
            }
        }
        if (match == null || !match.available()) {
            return null;
        }
        return match;
    }

    /** 对外只提供步骤清单的副本，不能通过配方页添加或删除机器配方 */
    List<Step> steps() {
        return List.copyOf(steps);
    }

    /** 每次按当前标签查询，空标签和有冲突的原料都不能作为示例 */
    List<ItemStack> inputs(Step step) {
        List<ItemStack> choices = new ArrayList<>();
        var tag = BuiltInRegistries.ITEM.get(step.input());
        if (tag.isEmpty()) {
            return List.of();
        }
        for (var entry : tag.get()) {
            ItemStack stack = new ItemStack(entry.value());
            if (find(stack) == step) {
                choices.add(stack);
            }
        }
        return List.copyOf(choices);
    }
}
