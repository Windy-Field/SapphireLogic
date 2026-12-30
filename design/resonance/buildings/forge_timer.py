"""把三块定时板装进锻场地板下，井内的三根接线柱分别负责启动、复位和输出"""
from buildings import foundry_wires
from buildings.masonry import BRICK, COPPER, GREEN, LIGHT
from buildings.timer_board import INPUT_ROW, LATCH, TimerBoard

BOTTOM = -9
DECK = -7
# 从入口看，左右两台在远排，中柜的计时板在近排。每一台的接线井都避开其他板的走线
LOCATIONS = ((-10, -22), (2, 3), (15, -22))
POST = "sapphirelogic:signal_post"
DIRECTIONS = {
    (0, 0, -1): "north", (0, 0, 1): "south",
    (1, 0, 0): "east", (-1, 0, 0): "west",
    (0, 1, 0): "up", (0, -1, 0): "down"
}
# 顺序与接线柱方块的 PostRoute 一致，外接端必须跟着路径拐弯
ROUTES = ("north_south", "east_west", "up_down", "north_east", "north_west", "south_east", "south_west",
          "north_up", "south_up", "east_up", "west_up", "north_down", "south_down", "east_down", "west_down")


def install(site, vault):
    """三座机柜不共用复位线，换柜后另一套计数器可以立即从零开始"""
    chamber(site)
    board = TimerBoard()
    side = 1
    if vault:
        side = -1
    for index, column in enumerate(foundry_wires.TRACKS):
        panel = column + 2 * side
        rack = Rack(LOCATIONS[index], panel)
        board.place(site, rack.position)
        rack.connect(site, board)
    windows(site, side)


def chamber(site):
    """封闭的检修层挡住地下水，横梁与照明留在计时板以外"""
    site.box((-26, BOTTOM, -26), (26, -1, 25), BRICK)
    site.box((-25, BOTTOM + 1, -25), (25, -2, 24), "air")
    for west, east, north, south in ((-24, -1, -23, -3), (1, 24, -23, -3), (-12, 11, 2, 22)):
        site.box((west, DECK - 1, north), (east, DECK - 1, south), GREEN)
        site.box((west + 1, DECK - 1, north + 1), (east - 1, DECK - 1, south - 1), "polished_tuff")
        for column in range(west + 2, east, 5):
            for row in (north, south):
                site.put(column, DECK - 1, row, LIGHT)
    for x in (-25, 25):
        for z in range(-23, 25, 6):
            site.pillar(x, z, BOTTOM + 1, -2, COPPER)
            site.put(x, -4, z, LIGHT)


def windows(site, side):
    """从两侧回纹和近处菱形能看见下方的实际门阵，不占用粉线位置"""
    for sign in (-1, 1):
        for offset in range(3):
            for row in range(-11, -8):
                window(site, sign * (14 + side * offset), row)
    for x in range(-1, 2):
        for z in range(8, 11):
            window(site, x, z)


def window(site, x, z):
    """观察窗与地板齐平，避开贴顶的输出柱"""
    if site.blocks.get((x, 2, z)) != "air":
        raise ValueError("观察窗盖住了地面线路 " + str((x, z)))
    site.put(x, 1, z, "light_blue_stained_glass")
    site.put(x, 0, z, "air")
    if not site.blocks[(x, -1, z)].startswith(POST):
        site.put(x, -1, z, "air")


class Rack:
    """一台机柜与它下方的独立计时板，接线位置随两种屋架镜像"""

    def __init__(self, origin, panel):
        """给出板上电源的位置和地面机柜中心的横坐标"""
        self.x, self.z = origin
        self.panel = panel

    def position(self, local):
        """计时板水平转半圈，蓝色启动端朝机柜右侧"""
        x, height, z = local
        return self.x + LATCH[0] - x, DECK + height, self.z + INPUT_ROW - z

    def connect(self, site, board):
        """地面两只按钮仍朝内，中央接线柱把主存储单元的 Q 输出送往与门"""
        self.button(site, board, "start", 1, -2)
        self.button(site, board, "cancel", -1, -3)
        row = foundry_wires.BOARD_ROW
        terminal = self.position(board.contacts["indicator"])
        line = PostLine(terminal)
        line.extend((terminal[0], -1, terminal[2]))
        line.extend((self.panel, -1, terminal[2]))
        line.extend((self.panel, -1, row))
        line.extend((self.panel, 2, row))
        line.place(site, "west", "south")
        # 恒定电源跟着主存储单元移到了地下，柜背留下铜质护板
        site.put(self.panel, 2, row - 1, COPPER)

    def button(self, site, board, name, side, height):
        """一根柱子只接一只按钮，错层绕开另一根柱子和中央输出井"""
        x = self.panel + side * 2
        z = foundry_wires.BOARD_ROW
        terminal = self.position(board.contacts[name])
        line = PostLine((x, 2, z))
        line.extend((x, height, z))
        if x != terminal[0]:
            line.extend((x, height, z - 1))
            line.extend((terminal[0], height, z - 1))
        line.extend((terminal[0], height, terminal[2]))
        line.extend(terminal)
        face = "east"
        if side > 0:
            face = "west"
        line.place(site, face, "south")


class PostLine:
    """只铺相邻的实体接线柱，两端之间不能跳过任何一格"""

    def __init__(self, start):
        """从实际输入接头开始"""
        self.points = [start]

    def extend(self, end):
        """按轴走到下一个拐点，重合的拐点只放一根柱子"""
        start = self.points[-1]
        axes = 0
        for axis in range(3):
            if start[axis] != end[axis]:
                axes = axes + 1
        if axes > 1:
            raise ValueError("接线柱不能斜着走")
        point = list(start)
        for axis in range(3):
            while point[axis] != end[axis]:
                if point[axis] < end[axis]:
                    point[axis] = point[axis] + 1
                else:
                    point[axis] = point[axis] - 1
                self.points.append(tuple(point))

    def place(self, site, source, target):
        """输入头读蓝晶电平，输出头只朝指定的粉线供电"""
        for index, point in enumerate(self.points):
            x, y, z = point
            original = site.blocks.get(point, "air")
            if original.startswith(POST) or y <= DECK + 3 and original != "air":
                raise ValueError("接线井碰到现有电路 " + str(point) + " " + original)
            first = source
            second = target
            mode = "bus"
            if index > 0:
                first = direction(point, self.points[index - 1])
            else:
                mode = "blue_in"
            if index + 1 < len(self.points):
                second = direction(point, self.points[index + 1])
            else:
                mode = "blue_out"
            site.put(x, y, z, post(first, second, mode))


def direction(start, end):
    """两根相邻柱子的坐标差就是接头朝向"""
    step = (end[0] - start[0], end[1] - start[1], end[2] - start[2])
    return DIRECTIONS[step]


def post(first, second, mode):
    """路线名由两端的朝向组成，first 属性指出蓝晶接头在哪一端"""
    route = first + "_" + second
    if route not in ROUTES:
        route = second + "_" + first
    if route not in ROUTES:
        raise ValueError("接线柱的两个接头不能重叠")
    external = "false"
    if mode == "blue_in" and route.startswith(first) or mode == "blue_out" and route.startswith(second):
        external = "true"
    return POST + "[route=" + route + ",mode=" + mode + ",first=" + external + ",power=0]"
