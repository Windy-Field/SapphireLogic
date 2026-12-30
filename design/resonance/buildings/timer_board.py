"""引电锻场的十秒定时器。这里只画实体电路，运行中由现有的门和存储单元逐刻传信号"""
from computer.compact import CompactRouter, shared_tracks
from computer.netlist import Board, Component
from computer.routing import Router
from computer.traces import crossing_state, wire_state

# 独立样机的两排非门各七只，与非门也有一刻延迟，反馈一圈共十五刻
ROW_LENGTH = 7
BITS = 3
FIRST_BIT = -5
PITCH = 6
LATCH = (-2, 6)
INPUT_ROW = 9
OUTPUT_TAP = (-8, 4)
OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}


class Cell(Component):
    """四个端口独立的存储单元。画图时输出朝北，装进锻场时整块板转半圈"""

    def __init__(self, name, x, z, source, clock, reset):
        """依次接数据、时钟和优先复位端"""
        super().__init__("cell", name, x, z, "north", [source, clock, reset])

    def pins(self):
        """北侧读出，南侧送入，西侧接时钟，东侧清零"""
        return [
            (self.name, (self.x, 0, self.z - 1)),
            (self.inputs[0], (self.x, 0, self.z + 1)),
            (self.inputs[1], (self.x - 1, 0, self.z)),
            (self.inputs[2], (self.x + 1, 0, self.z))
        ]


def feedback(board):
    """总输出为零时与非门保持高电平，按蓝钮后每三十刻产生一次上升沿"""
    board.gate("nand", "clock", -8, 3, "north", "return", "live")
    source = "clock"
    for index in range(ROW_LENGTH):
        source = board.gate("not", "up" + str(index), -8, -1 - index, "north", source)
    for index in range(ROW_LENGTH):
        name = "down" + str(index)
        if index == ROW_LENGTH - 1:
            name = "return"
        source = board.gate("not", name, -10, index - ROW_LENGTH, "south", source)


def counter(board):
    """每位把反相输出送回自己的数据端，低位从一变到零时触发下一位"""
    previous = "clock"
    for index in range(BITS):
        column = FIRST_BIT + PITCH * index
        name = "bit" + str(index)
        inverse = "reverse" + str(index)
        board.add(Cell(name, column, 0, inverse, previous, "reset"))
        board.gate("not", inverse, column + 2, -3, "south", name)
        previous = inverse
    # 第 196 刻到达第七个上升沿，经过一次写入、两级与门和一次复位，Q 在第 200 刻清零
    board.gate("and", "pair", -2, -5, "north", "bit0", "bit1")
    board.gate("and", "timeout", 4, -7, "north", "pair", "bit2")
    board.bus("stop", ["cancel", "timeout"])


def circuit():
    """保留样机的三个接点，装进厂房时分别接到蓝钮、橙钮和地面的与门"""
    board = Board()
    board.switch("button", "start", LATCH[0] - 3, INPUT_ROW, "north")
    board.switch("button", "cancel", LATCH[0] + 3, INPUT_ROW, "north")
    board.switch("block", "supply", LATCH[0], INPUT_ROW, "north", True)
    board.add(Cell("live", LATCH[0], LATCH[1], "supply", "start", "stop"))
    board.lamp("indicator", OUTPUT_TAP[0], OUTPUT_TAP[1], "east", "live")
    board.gate("not", "reset", LATCH[0], 3, "north", "live")
    feedback(board)
    counter(board)
    board.connect()
    # 两列非门的输出端直接贴着下一只门，不在器件内部再铺粉
    for name in list(board.terminals):
        pins = board.terminals[name]
        if len(pins) == 2 and pins[0] in board.components and pins[1] in board.components:
            del board.terminals[name]
    return board


def resting(board):
    """把未按键时的稳态写入模板，防止首次加载时从全零开始误发脉冲"""
    values = {}
    for name in board.sources:
        values[name] = False
    for name in ("clock", "reset", "supply"):
        values[name] = True
    for index in range(BITS):
        values["reverse" + str(index)] = True
    for index in range(ROW_LENGTH):
        values["up" + str(index)] = index % 2 == 1
        if index < ROW_LENGTH - 1:
            values["down" + str(index)] = index % 2 == 0
    values["return"] = True
    values["stop"] = False
    return values


class TimerBoard:
    """三柜共用同一张走线图，放入结构后每套都有自己的时钟、计数和复位线"""

    def __init__(self):
        """复用演算庭的寻路和绝缘交叉，生成期间只求一次线路"""
        self.board = circuit()
        paths = Router(self.board).route()
        router = CompactRouter(self.board, paths)
        router.simplify()
        self.paths = router.paths
        shared_tracks(self.board, self.paths)
        self.values = resting(self.board)
        self.contacts = {}
        for point, device in self.board.components.items():
            if device.name in ("start", "cancel", "indicator"):
                self.contacts[device.name] = point

    def component(self, device):
        """输出、复位和时钟三个朝向随整板旋转，接线柱占用的端口留给机柜安装"""
        if device.name in ("start", "cancel", "indicator"):
            return None
        if device.kind == "block":
            return "sapphirelogic:sapphire_block"
        if device.kind == "cell":
            clock = str(self.values[device.inputs[1]]).lower()
            return "sapphirelogic:memory_cell[facing=south,clocked=" + clock + ",powered=false]"
        powered = str(self.values[device.name]).lower()
        front = OPPOSITE[device.facing]
        return "sapphirelogic:" + device.kind + "_gate[facing=" + front + ",powered=" + powered + "]"

    def devices(self, site, position):
        """接线柱的三个端口也保留一格，粉线就能朝端口伸出"""
        components = set()
        for local, device in self.board.components.items():
            point = position(local)
            components.add(point)
            state = self.component(device)
            if state is not None:
                x, y, z = point
                site.put(x, y - 1, z, "waxed_cut_copper")
                site.put(x, y, z, state)
        return components

    def place(self, site, position):
        """把局部接线图转到世界朝向，再补齐每一格粉线的接头、盖板和支撑"""
        components = self.devices(site, position)
        for name, path in self.paths.items():
            network = set()
            for point in path:
                network.add(position(point))
            for local in sorted(path):
                point = position(local)
                x, y, z = point
                if local in self.board.crossings:
                    state = crossing_state(self.board.crossings[local], self.values)
                else:
                    state = wire_state(point, network, components, self.values[name], True)
                tile = "smooth_quartz"
                if local[1] > 0:
                    tile = "waxed_cut_copper"
                if local[2] == -1 and local[1] == 0 and local[0] in (-5, 1, 7):
                    tile = "sapphirelogic:sapphire_lamp[lit=false]"
                site.put(x, y - 1, z, tile)
                site.put(x, y, z, state)
