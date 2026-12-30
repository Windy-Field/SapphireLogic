package dev.sapphirelogic.tools.workbench;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** 工作台的装配清单，按从上到下的顺序填写原料，每次产出一个成品 */
public class WorkbenchPlan {
    public static final int MAX_INPUTS = 3;
    public final String result;
    public final SignalTable table;
    public final String diagram;
    private final Map<String, String> blockProperties = new LinkedHashMap<>();
    private final List<Material> inputs = new ArrayList<>();

    /** 记录成品的注册名，构建资源时无需启动游戏 */
    public WorkbenchPlan(String result) {
        this(result, null);
    }

    /** 有信号关系的产物可以附带一张表，普通配方保留原来的预览 */
    public WorkbenchPlan(String result, SignalTable table) {
        this(result, table, null);
    }

    /** 带有内部接线图的设备在装配页显示专用图，其他设备仍显示物品预览 */
    public WorkbenchPlan(String result, SignalTable table, String diagram) {
        this.result = result;
        this.table = table;
        this.diagram = diagram;
    }

    /** 添加一个原料槽，数量表示装配一次需要消耗的物品数 */
    public void require(String item, int count) {
        if (inputs.size() >= MAX_INPUTS || count < 1) {
            throw new IllegalArgumentException(result + " 的材料槽数量或消耗数量不合适");
        }
        for (Material material : inputs) {
            if (material.item.equals(item)) {
                throw new IllegalArgumentException(item + " 应放进同一个材料槽");
            }
        }
        inputs.add(new Material(item, count));
    }

    /** 让成品携带放置时使用的方块属性，普通成品无需填写 */
    public void setBlockProperty(String name, String value) {
        blockProperties.put(name, value);
    }

    /** 返回本次装配需要保存的属性 */
    public Map<String, String> blockProperties() {
        return Map.copyOf(blockProperties);
    }

    /** 返回独立的槽位列表，避免菜单开启后更改原料顺序 */
    public List<Material> materials() {
        if (inputs.isEmpty()) {
            throw new IllegalArgumentException(result + " 需要至少一种材料");
        }
        return List.copyOf(inputs);
    }

    /** 单个槽位的材料和需求量 */
    public static final class Material {
        public final String item;
        public final int count;

        /** 将物品名和数量配对保存 */
        private Material(String item, int count) {
            this.item = item;
            this.count = count;
        }
    }
}
