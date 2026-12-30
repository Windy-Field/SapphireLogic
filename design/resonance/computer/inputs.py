"""操作台、四行可改程序和行选译码"""
# 从左向右是动作高位、动作低位、操作数的 8、4、2、1 四位
PROGRAM = ("000101", "010110", "100100", "110010")
BITS = (8, 4, 2, 1)
COLUMNS = (-36, -32, -28, -24, -20, -16)
ROWS = (14, 22, 30, 38)
ROW_LAMP = -40
AISLE = -12
OUTPUTS = (-5, -3, -1, 1, 3, 5)
SWITCHES = {"reset": -3, "step": 0, "run": 3}
LAMP_ROW = 33
CONTROL_ROW = 39
KEY_LABEL_ROW = CONTROL_ROW - 2
SOUTH_EDGE = 44
COUNTER_HEIGHT = 6


def operator_panel(board):
    """按钮提供单次脉冲，拉杆控制自动运行。显示灯从左向右按权值递减"""
    readings = ["acc8", "acc4", "acc2", "acc1", "flag", "done"]
    for index in range(len(OUTPUTS)):
        signal = readings[index]
        board.lamp("show_" + signal, OUTPUTS[index], LAMP_ROW, "north", signal)
    for name, x in SWITCHES.items():
        kind = "button"
        if name == "run":
            kind = "lever"
        board.switch(kind, name, x, CONTROL_ROW, "north")
        # 操作文字在开关背后对齐，粉线从旁边转弯
        board.reserved_space.add((x, 0, KEY_LABEL_ROW))
    board.aisle(-9, LAMP_ROW, 9, SOUTH_EDGE)
    board.aisle(AISLE - 1, ROWS[0] + 2, AISLE + 1, SOUTH_EDGE)


def program_memory(board):
    """行选灯旁是六列开关，每列用四只与门和一根共用的粉线选出一位"""
    signals = ["op_hi", "op_lo", "data8", "data4", "data2", "data1"]
    for row in range(len(ROWS)):
        z = ROWS[row]
        board.lamp("row" + str(row), ROW_LAMP, z, "north", "select" + str(row))
        board.aisle(ROW_LAMP, z + 2, AISLE - 2, z + 3)
        row_track(board, row, z)
    for column in range(len(COLUMNS)):
        x = COLUMNS[column]
        selected = []
        for row in range(len(ROWS)):
            z = ROWS[row]
            suffix = str(row) + "_" + str(column)
            enabled = PROGRAM[row][column] == "1"
            board.switch("lever", "bit" + suffix, x, z + 2, "north", enabled)
            board.gate("and", "cell" + suffix, x, z, "west", "bit" + suffix, "select" + str(row))
            selected.append("cell" + suffix)
        board.bus(signals[column], selected)
        column_track(board, signals[column], x)
        for row in range(len(ROWS)):
            point = (x - 2, 0, ROWS[row] - 2)
            # 六条数据列从盖板下穿过，四条行选线沿上层水平贯通
            board.crossings[point] = (signals[column], "select" + str(row))


def column_track(board, signal, x):
    """每列四只选通门共用地上的直线。其余三行始终关闭，不会互相干扰"""
    points = []
    for z in range(ROWS[0] - 4, ROWS[-1] + 1):
        points.append((x - 2, 0, z))
    for z in ROWS:
        points.append((x - 1, 0, z))
    board.track(signal, points)


def row_track(board, row, z):
    """行选线在地面横向穿过六列，七条短支线接到与门和行选灯"""
    points = []
    for x in range(ROW_LAMP, COLUMNS[-1] + 1):
        points.append((x, 0, z - 2))
    for x in (ROW_LAMP,) + COLUMNS:
        points.append((x, 0, z - 1))
    board.track("select" + str(row), points)


def counter(board):
    """四个地址单元在程序区北侧的架上，最后一条写回时置位停机灯"""
    height = COUNTER_HEIGHT
    board.gate("xor", "next_pc2", -35, -7, "north", "pc1", "pc2", height)
    board.gate("and", "next_done", -16, -7, "north", "pc2", "pc1", height)
    for address in range(len(ROWS)):
        high = "inv_pc2"
        low = "inv_pc1"
        if address >= 2:
            high = "pc2"
        if address % 2 == 1:
            low = "pc1"
        x = -35 + 6 * address
        row = board.gate("and", "address" + str(address), x, 0, "south", high, low, height)
        board.gate("and", "select" + str(address), x, 7, "south", row, "inv_done", height)
