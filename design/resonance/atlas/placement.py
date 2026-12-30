"""把本地施工图对齐到真实存档中的拼图方向"""
import re
from computer.continuity import rotated
from pipeline.structure import Structure

TURNS = {"NONE": 0, "CLOCKWISE_90": 1, "CLOCKWISE_180": 2, "COUNTERCLOCKWISE_90": 3}
SIDES = ("north", "east", "south", "west")
LOCATION = r"COURT NATURAL .*?BlockPos\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\} ([A-Z0-9_]+)"


def first_court(log):
    """实机检查最终把玩家送回第一座建筑，取同一份记录里的首个原点"""
    text = log.read_text(encoding="utf-8", errors="replace")
    match = re.search(LOCATION, text)
    finished = re.search(r"COURT FINISHED sites=(\d+) failures=0", text)
    if match is None or finished is None or int(finished.group(1)) < 3:
        raise ValueError("请先完成多座演算庭的实机检查")
    x, y, z, facing = match.groups()
    return Placement((int(x), int(y), int(z)), TURNS[facing])


class Placement:
    """旋转方块时一并处理朝向、粉线的四个边、木纹和告示牌角度"""

    def __init__(self, origin, turns=0):
        """原点是操作层中心，圈数按顺时针四分之一圈计算"""
        self.origin = origin
        self.turns = turns

    def project(self, site):
        """施工图只读取材料和方块状态，不修改原模板"""
        if self.turns == 0:
            return site
        drawing = Structure(site.name)
        palette = {}
        for point, block in site.blocks.items():
            x, y, z = rotated(point, self.turns)
            if block not in palette:
                palette[block] = self.block_state(block)
            drawing.put(x, y, z, palette[block])
        return drawing

    def address(self, part):
        """信号的起点和终点采用同一套世界坐标"""
        return self.location(part.name, (part.x, part.y, part.z))

    def location(self, name, point):
        """同样换算由布线器排布的门、按钮和灯位"""
        x, y, z = rotated(point, self.turns)
        east, height, south = self.origin
        return f"{name} ({x + east}, {y + height}, {z + south})"

    def local(self, cell):
        """根据图纸格子反查未旋转时的器件和粉线"""
        east, height, south = self.origin
        point = (cell[0] - east, cell[1] - height, cell[2] - south)
        return rotated(point, (4 - self.turns) % 4)

    def block_state(self, block):
        """只改变与朝向有关的方块属性，保留电平和材质"""
        name, opening, states = block.partition("[")
        if not opening:
            return block
        items = []
        for setting in states.removesuffix("]").split(","):
            key, value = setting.split("=")
            if key in SIDES:
                key = self.direction(key)
            if value in SIDES:
                value = self.direction(value)
            if key == "lower" and name.endswith(":wire_crossing"):
                first, second = value.split("_")
                sides = {self.direction(first), self.direction(second)}
                value = ordered_pair(sides)
            if key == "axis" and self.turns % 2 == 1:
                if value == "x":
                    value = "z"
                elif value == "z":
                    value = "x"
            if key == "rotation":
                value = str((int(value) + 4 * self.turns) % 16)
            items.append(key + "=" + value)
        return name + "[" + ",".join(items) + "]"

    def direction(self, side):
        """按东南西北循环得到旋转后的水平面方向"""
        index = SIDES.index(side)
        return SIDES[(index + self.turns) % 4]


def ordered_pair(sides):
    """按方块注册的六种走向排列两个侧面，避免旋转后得到不存在的属性值"""
    for pair in ("north_south", "east_west", "north_east", "south_east", "south_west", "north_west"):
        if set(pair.split("_")) == sides:
            return pair
    raise ValueError("无效的交叉线路方向")
