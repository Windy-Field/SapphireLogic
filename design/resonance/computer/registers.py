"""四组双层寄存器。每个模块内，采样和存储各用一对交叉或非门"""
REGISTERS = (
    ("pc2", "next_pc2"), ("pc1", "inv_pc1"), ("done", "next_done"), ("flag", "next_flag"),
    ("acc8", "next_acc8"), ("acc4", "next_acc4"), ("acc2", "next_acc2"), ("acc1", "next_acc1")
)
FIRST_RACK = -24
RACK_GAP = 16
UPPER = 6


def registers(board):
    """每个区块横向占一个机架，低层与上层各存一位"""
    for index in range(len(REGISTERS)):
        name, source = REGISTERS[index]
        x = FIRST_RACK + (index // 2) * RACK_GAP
        height = (index % 2) * UPPER
        register_bit(board, x, height, name, source)


def register_bit(board, x, height, name, source):
    """前级采集，后级保持。所有寄存器共用采样信号的反相，省去逐位反相门"""
    build = board.gate
    # 保持信号和数据都为零时清空前级
    set_pin = build("and", "set_" + name, x + 4, -15, "west", "sample", source, height)
    clear_pin = build("nor", "clear_" + name, x - 4, -10, "east", "hold", source, height)
    saved = "master_" + name
    opposite = "other_" + name
    pair(board, x, height, -10, -15, saved, opposite, clear_pin, set_pin)
    write = build("and", "write_" + name, x + 4, -25, "west", "commit", saved, height)
    erase = build("and", "erase_" + name, x - 4, -23, "north", opposite, "commit", height)
    clear = build("or", "reset_" + name, x - 4, -30, "east", "reset", erase, height)
    pair(board, x, height, -30, -25, name, "inv_" + name, clear, write)


def pair(board, x, height, first, last, stored, opposite, clear, write):
    """两条反馈线各走一个直角，在区块内部闭合。朝向由两个纵坐标的先后决定"""
    left = "south"
    right = "north"
    step = 1
    if first > last:
        left = "north"
        right = "south"
        step = -1
    if step == 1:
        board.gate("nor", stored, x - 2, first, left, opposite, clear, height)
        board.gate("nor", opposite, x + 2, last, right, stored, write, height)
    else:
        board.gate("nor", stored, x - 2, first, left, clear, opposite, height)
        board.gate("nor", opposite, x + 2, last, right, write, stored, height)
    feedback(board, stored, x - 2, height, first, step, 1)
    feedback(board, opposite, x + 2, height, last, -step, -1)


def feedback(board, signal, x, height, z, step, turn):
    """从一只门正面走五格再转三格，抵达另一只门朝向机架中心的输入"""
    points = []
    for distance in range(1, 6):
        points.append((x, height, z + distance * step))
    for distance in range(1, 4):
        points.append((x + distance * turn, height, z + 5 * step))
    board.track(signal, points)
