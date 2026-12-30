"""把已生成的接线柱逐格走一遍，验证机柜三路接头的朝向、独立性以及地下定时板用料"""
from collections import Counter

from buildings import forge_timer, foundry_wires
from buildings.masonry import DUST

OFFSETS = {}
for step, direction in forge_timer.DIRECTIONS.items():
    OFFSETS[direction] = step

REQUIRED = {
    "memory_cell": 12,
    "not_gate": 54,
    "and_gate": 6,
    "nand_gate": 3,
    "sapphire_block": 3
}


def check_timers(site, side):
    """蓝钮、橙钮和输出各占一条独立柱路，不能跳过中间某格或串到旁边的柜子"""
    posts = {}
    parts = Counter()
    for point, block in site.blocks.items():
        if block.startswith(forge_timer.POST + "["):
            posts[point] = read_post(block)
        if point[1] < 0 and block.startswith("sapphirelogic:"):
            name = block.partition(":")[2].partition("[")[0]
            parts[name] = parts[name] + 1
            if name == "memory_cell" and "powered=false" not in block:
                raise ValueError("主输出或计数器没有从零开始 " + str(point))
            if name == "nand_gate" and "powered=true" not in block:
                raise ValueError("与非门没有处于待机状态 " + str(point))
            if name == "and_gate" and "powered=false" not in block:
                raise ValueError("计数未开始，复位线却已接通 " + str(point))
    for name, required in REQUIRED.items():
        if parts[name] != required:
            raise ValueError("地下定时板元件数量不符 " + name)
    visited = set()
    row = foundry_wires.BOARD_ROW
    height = forge_timer.DECK
    for index, column in enumerate(foundry_wires.TRACKS):
        seat = column + 2 * side
        x, z = forge_timer.LOCATIONS[index]
        for direction, face in ((1, "west"), (-1, "east")):
            start = (seat + direction * 2, 2, row)
            end = (x + direction * 3, height, z)
            follow(posts, visited, start, face, end, "south")
            check_dust(site, end, "south")
        start = (x + 6, height, z + 5)
        end = (seat, 2, row)
        follow(posts, visited, start, "west", end, "south")
        check_dust(site, start, "west")
        check_dust(site, end, "south")
    if set(posts) != visited:
        raise ValueError("机房内留下了没有接通的接线柱")


def read_post(block):
    """从最终方块状态解析两个物理接头，避免只核对绘图前的路径"""
    properties = {}
    for part in block.partition("[")[2].rstrip("]").split(","):
        key, value = part.split("=")
        properties[key] = value
    first, second = properties["route"].split("_")
    if properties["first"] == "true":
        return first, second, properties["mode"]
    return second, first, properties["mode"]


def adjacent(point, direction):
    """从一个接头走到它正对的相邻方块"""
    east, height, south = OFFSETS[direction]
    return point[0] + east, point[1] + height, point[2] + south


def check_dust(site, point, face):
    """接头朝向的第一格必须真的铺有蓝晶粉"""
    target = adjacent(point, face)
    if not site.blocks.get(target, "").startswith(DUST + "["):
        raise ValueError("计时板没有接到粉线 " + str(target))


def follow(posts, visited, start, source, end, target):
    """以外部输入面为起点，沿着每根柱子的另一端前进，直到指定的输出面"""
    previous = adjacent(start, source)
    point = start
    while point not in visited and point in posts:
        visited.add(point)
        first, second, mode = posts[point]
        if point == end:
            if mode != "blue_out" or first != target or adjacent(point, second) != previous:
                raise ValueError("计时器输出端接反 " + str(point))
            return
        if point == start:
            if mode != "blue_in" or first != source:
                raise ValueError("计时器输入端接反 " + str(point))
        elif mode != "bus":
            raise ValueError("接线柱中段不能接粉 " + str(point))
        if adjacent(point, first) == previous:
            forward = second
        elif adjacent(point, second) == previous:
            forward = first
        else:
            raise ValueError("接线柱没有对齐 " + str(point))
        previous = point
        point = adjacent(point, forward)
    raise ValueError("定时器接线出现断路或重叠 " + str(point))
