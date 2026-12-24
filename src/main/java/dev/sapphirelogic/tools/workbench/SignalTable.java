package dev.sapphirelogic.tools.workbench;

import java.util.ArrayList;
import java.util.List;

/** 装配配方提供列名和行数据，界面只负责排版和翻页 */
public final class SignalTable {
    public final List<String> columns;
    private final List<List<String>> rows = new ArrayList<>();

    /** 列名按游戏内的阅读顺序排列 */
    public SignalTable(List<String> columns) {
        this.columns = List.copyOf(columns);
    }

    /** 添加一行完整的输入与输出，防止缺少某个引脚 */
    public void addRow(List<String> values) {
        if (values.size() != columns.size()) {
            throw new IllegalArgumentException("真值表每一行的数值数量必须与列数一致");
        }
        rows.add(List.copyOf(values));
    }

    /** 表头不计入数据行 */
    public int rowCount() {
        return rows.size();
    }

    /** 读取指定行，界面不能修改配方中的数据 */
    public List<String> row(int index) {
        return rows.get(index);
    }

    /** 用数字显示信号，关闭颜色提示后也可以辨认 */
    public static String bit(boolean powered) {
        if (powered) {
            return "1";
        }
        return "0";
    }
}
