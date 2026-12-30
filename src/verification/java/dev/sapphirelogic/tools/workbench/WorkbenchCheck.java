package dev.sapphirelogic.tools.workbench;

import dev.sapphirelogic.content.logic.AndGate;
import dev.sapphirelogic.content.recipe.AndGateRecipes;
import dev.sapphirelogic.tools.logic.BinaryGate;
import dev.sapphirelogic.tools.converter.SignalBits;
import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.logic.GatePrograms;
import dev.sapphirelogic.tools.signal.DelayCheck;

import java.util.List;

/** 不启动游戏也能检查二值逻辑和工作台的配方配置 */
public final class WorkbenchCheck {
    /** 逐项执行工作台和逻辑门检查 */
    public static void main(String[] args) {
        checkTruthTable();
        checkAssembly();
        checkPrograms();
        checkConverters();
        checkMemory();
        DelayCheck.run();
        checkOtherBench();
    }

    /** 两个输入中只要有一个为零，与门就不应点亮 */
    private static void checkTruthTable() {
        BinaryGate gate = new AndGate();
        require(!gate.evaluate(false, false), "00 应当输出 0");
        require(!gate.evaluate(true, false), "10 应当输出 0");
        require(!gate.evaluate(false, true), "01 应当输出 0");
        require(gate.evaluate(true, true), "11 应当输出 1");
    }

    /** 对照界面的三个原料槽检查与门配方 */
    private static void checkAssembly() {
        WorkbenchPlan plan = AndGateRecipes.assembly();
        List<WorkbenchPlan.Material> inputs = plan.materials();
        require(plan.result.equals("and_gate"), "产物不是与门");
        require(inputs.size() == 3, "与门需要三个材料槽");
        checkMaterial(inputs.get(0), "sapphire_dust", 2);
        checkMaterial(inputs.get(1), "copper_wire", 1);
        checkMaterial(inputs.get(2), "sapphire_contact", 3);
        expectRejection(plan, "extra", 1);
    }

    /** 逐个检查 A、B、Y 的八种拨法，编码与实际门电路的运算分开验证 */
    private static void checkPrograms() {
        List<GatePlan> plans = GatePrograms.load();
        require(plans.size() == 9, "应有八个双输入编码和一个非门位置");
        checkGate(plans, "000", "and_gate", "0001");
        checkGate(plans, "001", "nand_gate", "1110");
        checkGate(plans, "010", "or_gate", "0111");
        checkGate(plans, "011", "nor_gate", "1000");
        checkGate(plans, "100", "xor_gate", "0110");
        checkGate(plans, "101", "xnor_gate", "1001");
        checkGate(plans, "110", "and_gate", "0001");
        checkGate(plans, "111", "nand_gate", "1110");
        GatePlan inverter = plans.get(GatePrograms.INVERTER);
        require(inverter.result.equals("not_gate"), "单输入底板应当制作非门");
        require(inverter.logic.evaluate(new boolean[]{false}), "非门输入 0 时应亮");
        require(!inverter.logic.evaluate(new boolean[]{true}), "非门输入 1 时应灭");
        require(inverter.table.columns.equals(List.of("A", "Y")), "非门不应显示 B 列");
        require(inverter.table.rowCount() == 2, "非门应当有两行");
        require(inverter.table.row(0).equals(List.of("0", "1")), "非门第一行错误");
        require(inverter.table.row(1).equals(List.of("1", "0")), "非门第二行错误");
        checkMaterial(inverter.materials().get(2), "sapphire_contact", 2);

    }

    /** 检查单个编码、材料和拨动任意一个拉杆的结果 */
    private static void checkGate(List<GatePlan> plans, String switches, String name, String outputs) {
        int code = Integer.parseInt(switches, 2);
        GatePlan plan = plans.get(code);
        require(name.equals(plan.result), "选门错误 " + switches);
        require(plan.table.columns.equals(List.of("A", "B", "Y")), "双输入门表头错误");
        require(plan.table.rowCount() == 4, "双输入门需要四行");
        // 依次验证 00、01、10 和 11，选门编号与实际运算分开检查
        for (int row = 0; row < outputs.length(); row = row + 1) {
            boolean[] inputs = {row >= 2, row % 2 == 1};
            boolean expected = outputs.charAt(row) == '1';
            require(plan.logic.evaluate(inputs) == expected, "运算错误 " + name);
            List<String> cells = plan.table.row(row);
            require(cells.get(0).equals(Integer.toString(row / 2)), "输入 A 错误");
            require(cells.get(1).equals(Integer.toString(row % 2)), "输入 B 错误");
            require(cells.get(2).equals(SignalTable.bit(expected)), "真值表输出错误 " + name);
        }
        checkMaterial(plan.materials().get(0), "sapphire_dust", 2);
        checkMaterial(plan.materials().get(1), "copper_wire", 1);
        checkMaterial(plan.materials().get(2), "sapphire_contact", 3);

        boolean[] positions = GatePrograms.positions(code);
        for (int index = 0; index < positions.length; index = index + 1) {
            boolean on = switches.charAt(index) == '1';
            require(positions[index] == on, "拉杆位置不正确");
            int next = GatePrograms.toggle(code, index);
            require(!name.equals(plans.get(next).result), "拨动拉杆未更换成品");
            require(GatePrograms.toggle(next, index) == code, "重新拨回后位置不一致");
        }
    }

    /** 对照真实服务索引校验扩展配方和四位数值的往返转换 */
    private static void checkConverters() {
        List<WorkbenchPlan> plans = AssemblyRecipe.load();
        boolean bridge = false;
        boolean codec = false;
        for (WorkbenchPlan plan : plans) {
            List<WorkbenchPlan.Material> costs = plan.materials();
            if (plan.result.equals("signal_bridge")) {
                bridge = true;
                require(plan.table.rowCount() == 4, "红蓝转换器应显示两个方向");
                require(plan.table.row(1).equals(List.of("1–15", "→", "1")), "红石转蓝晶错误");
                require(plan.table.row(3).equals(List.of("15", "←", "1")), "蓝晶转红石错误");
                checkMaterial(costs.get(0), "sapphire_dust", 2);
                checkMaterial(costs.get(1), "copper_wire", 2);
                checkMaterial(costs.get(2), "sapphire_contact", 2);
            }
            if (plan.result.equals("sapphire_codec")) {
                codec = true;
                require(plan.table.rowCount() == 16, "编译码器应显示所有强度");
                for (int value = 0; value <= 15; value = value + 1) {
                    List<String> cells = plan.table.row(value);
                    int decoded = 0;
                    for (int column = 1; column <= 4; column = column + 1) {
                        int weight = Integer.parseInt(plan.table.columns.get(column));
                        decoded = decoded + weight * Integer.parseInt(cells.get(column));
                    }
                    require(decoded == value && value == Integer.parseInt(cells.get(0)), "编译码表错误");
                }
                checkMaterial(costs.get(0), "sapphire_dust", 4);
                checkMaterial(costs.get(1), "copper_wire", 4);
                checkMaterial(costs.get(2), "sapphire_contact", 5);
            }
        }
        require(bridge && codec, "装配索引缺少转换器");
        int[] expected = {8, 1, 2, 4};
        for (int value = 0; value <= 15; value = value + 1) {
            int combined = 0;
            for (int index = 0; index < expected.length; index = index + 1) {
                int weight = SignalBits.weight(index);
                require(weight == expected[index], "端口位权错误");
                if (SignalBits.active(value, weight)) {
                    combined = combined + weight;
                }
            }
            require(combined == value, "编译码结果不一致 " + value);
        }
    }

    /** 存储单元必须出现在实际装配索引中，材料、原理图和状态表缺一不可 */
    private static void checkMemory() {
        for (WorkbenchPlan plan : AssemblyRecipe.load()) {
            if (!plan.result.equals("memory_cell")) {
                continue;
            }
            require("memory_cell".equals(plan.diagram), "没有装配台原理图");
            require(plan.table.columns.equals(List.of("D", "CLK", "RST", "Q′")), "存储表列顺序不对");
            require(plan.table.rowCount() == 4, "写入与保持条件不完整");
            require(plan.table.row(0).equals(List.of("*", "*", "1", "0")), "复位条件不对");
            require(plan.table.row(1).equals(List.of("0", "↑", "0", "0")), "写零条件不对");
            require(plan.table.row(2).equals(List.of("1", "↑", "0", "1")), "写一条件不对");
            require(plan.table.row(3).equals(List.of("*", "0/1/↓", "0", "Q")), "保持条件不对");
            var costs = plan.materials();
            checkMaterial(costs.get(0), "sapphire_dust", 2);
            checkMaterial(costs.get(1), "copper_wire", 3);
            checkMaterial(costs.get(2), "sapphire_contact", 4);
            return;
        }
        throw new IllegalStateException("装配索引缺少蓝晶存储单元");
    }

    /** 用另一张单槽清单检查居中布局、数量校验和不同工作台的隔离 */
    private static void checkOtherBench() {
        WorkbenchPlan other = new WorkbenchPlan("sample");
        require(other.diagram == null, "普通工作台不应显示其他设备的接线图");
        require(other.table == null, "普通工作台不应自动附加真值表");
        expectRejection(other, "wire", 0);
        other.require("wire", 2);
        expectRejection(other, "wire", 1);
        require(other.materials().size() == 1, "单槽清单错误");
        require(BenchLayout.inputY(0, 1) == BenchLayout.inputY(1, 3), "单槽应当居中");
        checkMaterial(other.materials().get(0), "wire", 2);
    }

    /** 对照预期的 ID 和数量检查一项原料 */
    private static void checkMaterial(WorkbenchPlan.Material material, String item, int count) {
        require(material.item.equals(item) && material.count == count, "材料不匹配 " + item);
    }

    /** 不合法的清单应当在添加原料时被拦截 */
    private static void expectRejection(WorkbenchPlan plan, String item, int count) {
        try {
            plan.require(item, count);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("不应允许添加 " + item);
    }

    /** 失败时指出具体问题 */
    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
