"""演算庭的控制面板与程序标牌，只负责说明和照明"""
from pipeline.inscriptions import sign, lettering
from pipeline.world_text import SIGNS
from computer.inputs import ROWS, COLUMNS, OUTPUTS, LAMP_ROW, CONTROL_ROW, SWITCHES
from computer.inputs import ROW_LAMP, AISLE, SOUTH_EDGE, KEY_LABEL_ROW

LABELS = ["8", "4", "2", "1", SIGNS.line("carry", "进 / 借位", "Carry / Borrow"),
          SIGNS.line("halt", "停机", "Halt")]
KEYS = {
    "reset": SIGNS.line("reset", "复位", "Reset"),
    "step": SIGNS.line("step", "单步", "Step"),
    "run": SIGNS.line("run", "自动", "Auto")
}
STEPS = SIGNS.lines("steps", [
    ("先关自动", "Turn off Auto"),
    ("按一次走一步", "Press Step once"),
    ("四步后停机", "Halt at step 4"),
    ("复位后可重来", "Reset to restart")
])
PROGRAM = SIGNS.lines("program", [
    ("左侧改程序", "Program on left"),
    ("每行六个开关", "6 levers per row"),
    ("灯亮为 1", "Light on = 1"),
    ("前两位选动作", "First 2 bits = op")
])
INSTRUCTIONS = SIGNS.lines("operations", [
    ("00 装入", "00 Load"), ("01 加法", "01 Add"), ("10 异或", "10 XOR"), ("11 减法", "11 Subtract")
])
COLUMNS_TEXT = [
    SIGNS.line("op_high", "← 指令高位", "← Op high bit"),
    SIGNS.line("op_low", "← 指令低位", "← Op low bit"),
    "← 8", "← 4", "← 2", "← 1"
]
NEXT_STEP = SIGNS.line("next_step", "下一步执行", "Next step")
FORMAT = SIGNS.line("format", "动作   数字", "Op   Number")
ORDER = SIGNS.line("order", "← 高位在左", "← High bit")
FRAME = "polished_blackstone"
PATINA = "waxed_oxidized_cut_copper"
TRIM = "waxed_exposed_cut_copper"
FLOOR = "dark_prismarine"


def controls(site):
    """把输出灯放在视野中央，左边和右边分别保留复位键和自动杆的说明"""
    display(site)
    for name, x in SWITCHES.items():
        sign(site, x, 0, KEY_LABEL_ROW, ["", KEYS[name], "↓", ""], "yellow")
    sign(site, -6, 0, CONTROL_ROW, STEPS, "white")
    sign(site, 6, 0, CONTROL_ROW, PROGRAM, "white")
    walkways(site)
    viewing_step(site)
    program_labels(site)


def display(site):
    """用不导通蓝晶的饰面隔开灯位，六个灯位关于单步键对称"""
    for x in range(-7, 8):
        if x not in OUTPUTS:
            site.pillar(x, LAMP_ROW, 0, 1, FRAME)
        site.put(x, 2, LAMP_ROW, PATINA)
        site.put(x, 2, LAMP_ROW + 1, "dark_prismarine_slab[type=top]")
    for x in (-7, 0, 7):
        site.put(x, 0, LAMP_ROW, TRIM)
        site.put(x, 2, LAMP_ROW, TRIM)
    for x in (-8, 8):
        site.pillar(x, LAMP_ROW, 0, 2, "polished_tuff")
        site.put(x, 1, LAMP_ROW, "ochre_froglight")
        site.put(x, 3, LAMP_ROW, "dark_prismarine_slab")
    for index in range(len(OUTPUTS)):
        x = OUTPUTS[index]
        site.put(x, 1, LAMP_ROW, FRAME)
        site.put(x, 1, LAMP_ROW + 1, "dark_oak_wall_sign[facing=south]")
        lettering(site, (x, 1, LAMP_ROW + 1), ["", LABELS[index], "", ""], "yellow")


def viewing_step(site):
    """按钮前垫高一格，两侧和前后用半砖收边，让站立的玩家看清整排灯"""
    for x in range(-7, 8):
        for z in range(SOUTH_EDGE - 2, SOUTH_EDGE + 1):
            edge = abs(x) == 7 or z != SOUTH_EDGE - 1
            block = FLOOR
            if edge:
                block = "dark_prismarine_slab"
            elif abs(x) == 6:
                block = PATINA
            if (x, 0, z) in site.blocks:
                raise ValueError("看台遮挡线路 " + str((x, z)))
            site.put(x, 0, z, block)


def walkways(site):
    """只重铺预留走道，不改变线路和按钮的底座"""
    for x in range(AISLE - 1, 10):
        for z in range(CONTROL_ROW + 2, SOUTH_EDGE + 1):
            if AISLE + 1 < x < -9:
                continue
            if (x, 0, z) in site.blocks:
                continue
            block = FLOOR
            if x in (AISLE - 1, AISLE + 1, -9, 9) or z == SOUTH_EDGE:
                block = PATINA
            if (x == AISLE or x == 0) and z % 4 == 2:
                block = "sea_lantern"
            site.put(x, -1, z, block)
    for row in ROWS:
        for x in range(ROW_LAMP, AISLE):
            for z in (row + 4, row + 5):
                if (x, 0, z) in site.blocks:
                    continue
                block = FLOOR
                if x in COLUMNS:
                    block = PATINA
                site.put(x, -1, z, block)


def program_labels(site):
    """每行灯只标取指位置，指令速查表不随程序更改"""
    for row in range(len(ROWS)):
        z = ROWS[row]
        number = str(row + 1)
        label = SIGNS.line("row_" + number, "第 " + number + " 行", "Row " + number)
        sign(site, ROW_LAMP, 1, z, [label, NEXT_STEP], "yellow")
        for bit in range(len(COLUMNS)):
            x = COLUMNS[bit]
            sign(site, x + 1, 0, z + 2, ["", COLUMNS_TEXT[bit]])
        sign(site, ROW_LAMP + 1, 0, z + 2, INSTRUCTIONS, "yellow")
        sign(site, AISLE - 2, 0, z + 2, [label, FORMAT, "□□  □□□□", ORDER], "yellow")
