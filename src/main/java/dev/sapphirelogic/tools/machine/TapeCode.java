package dev.sapphirelogic.tools.machine;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 纸带左端是第一拍，八个孔用一个整数保存，取出和重装都沿用相同顺序 */
public final class TapeCode {
    public static final int LENGTH = 8;
    private static final int ALL_HOLES = 255;

    /** 空白材料与带有附加数据的纸张需要区分 */
    public static boolean isBlank(ItemStack stack) {
        return TapeData.isBlank(stack);
    }

    /** 只读取八个孔，避免非法的高位影响程序 */
    public static int read(ItemStack tape) {
        return TapeData.pattern(tape) & ALL_HOLES;
    }

    /** 至少有一个孔和一处空白，循环播放时才会出现亮灭变化 */
    public static boolean changes(int code) {
        return code != 0 && code != ALL_HOLES;
    }

    /** 计算某拍对应的数值，例如最左边是 128，最右边是 1 */
    public static int weight(int position) {
        if (position < 0 || position >= LENGTH) {
            throw new IllegalArgumentException("读头超出纸带");
        }
        return 1 << (LENGTH - 1 - position);
    }

    /** 指定位置有孔时输出一 */
    public static boolean high(int code, int position) {
        return (code & weight(position)) != 0;
    }

    /** 以四拍为组标注在物品上，便于区分背包里的纸带 */
    public static String label(int code) {
        StringBuilder text = new StringBuilder();
        for (int position = 0; position < LENGTH; position = position + 1) {
            if (position == LENGTH / 2) {
                text.append(" ");
            }
            if (high(code, position)) {
                text.append("1");
            } else {
                text.append("0");
            }
        }
        return text.toString();
    }

    /** 首次打孔用一张纸替换成纸带，重写已用过的纸带时保留其他自定义数据 */
    public static ItemStack punch(ItemStack source, Item tape, int position) {
        ItemStack result;
        if (source.is(tape)) {
            result = source.copy();
            result.setCount(1);
        } else if (isBlank(source)) {
            result = new ItemStack(tape);
        } else {
            throw new IllegalArgumentException("只能给空白纸和纸带打孔");
        }
        int code = read(result) ^ weight(position);
        TapeData.save(result, code, label(code));
        return result;
    }
}
