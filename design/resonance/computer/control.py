"""东南角的自动时钟和双相控制，启动时钟线或按单步时共用同一路输入"""
CLOCK_ROWS = 4
ROW_WIDTH = 8
PHASE_STAGES = 6


def clock(board):
    """环路仍有 32 个非门，反馈或非门再延迟一刻，自动周期保持 66 游戏刻"""
    board.gate("or", "blocked", 13, 14, "east", "reset", "done")
    board.gate("not", "allowed", 18, 14, "south", "blocked")
    board.gate("nand", "disable", 24, 14, "east", "run", "allowed")
    board.gate("nor", "osc", 30, 14, "east", "disable", "return")
    delay_line(board)
    request = board.gate("or", "request", 17, 19, "west", "osc", "step")
    cycle = board.gate("and", "cycle", 12, 21, "south", request, "allowed")
    delayed = cycle
    for stage in range(PHASE_STAGES):
        delayed = board.gate("not", "phase" + str(stage), 14, 25 + stage * 2, "south", delayed)
    board.gate("nor", "sample", 18, 28, "north", cycle, delayed)
    board.gate("or", "hold", 18, 34, "north", cycle, delayed)
    board.gate("and", "commit", 18, 40, "south", cycle, delayed)


def delay_line(board):
    """相邻两只非门共用一格粉线，折返排列缩短走线距离"""
    previous = "osc"
    for row in range(CLOCK_ROWS):
        direction = "west"
        start = 35
        step = -2
        if row % 2 == 1:
            direction = "east"
            start = 21
            step = 2
        for position in range(ROW_WIDTH):
            number = row * ROW_WIDTH + position
            name = "delay" + str(number)
            if number == CLOCK_ROWS * ROW_WIDTH - 1:
                name = "return"
            previous = board.gate("not", name, start + step * position, 20 + row * 6, direction, previous)
