"""四位接线柱的铜套、瓷环和位权数字，方块与背包物品共用一套零件"""
import json
import sys
from pathlib import Path

DESIGN = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile

ASSETS = DESIGN.parent / "src/main/resources/assets/sapphirelogic"
PREFIX = "sapphirelogic:block/signal_post"
# 接头朝北建模，沿两个轴转到另外五个方向
TURNS = {
    "north": (0, 0), "south": (0, 180), "east": (0, 90),
    "west": (0, 270), "up": (270, 0), "down": (90, 0)
}
# 从正面看，四个窗口由左上到右下分别显示 8、4、2、1
WINDOWS = {8: (4, 4), 4: (8, 4), 2: (4, 8), 1: (8, 8)}
DIGITS = {
    8: ("111", "101", "111", "101", "111"),
    4: ("101", "101", "111", "001", "001"),
    2: ("111", "001", "111", "100", "111"),
    1: ("010", "110", "010", "010", "111")
}
MODES = ("blue_in", "blue_out", "red_in", "red_out")
COPPER = ("BC6B47", "F8B977", "6D362B")
CERAMIC = ("E4D6AB", "FFFBDE", "97816A")
BRONZE = ("71402D", "C87F4E", "3D2530")
SOCKET = ("385067", "6E9093", "192334")


def finish(tile, start, width, colors):
    """用一圈亮边和暗边区分铜件、瓷环和凹入的蓝晶座"""
    tile.ridge(start, start, width, width, colors[0], colors[1], colors[2])


def dial(lit):
    """四个数字始终可见。通电时换亮蓝色笔画和深蓝底，读数位置保持不动"""
    tile = Tile("60372C", 32)
    finish(tile, 6, 20, COPPER)
    finish(tile, 7, 18, SOCKET)
    for left in (6, 24):
        for top in (6, 24):
            tile.rect(left, top, 2, 2, "F1D08C")
    for weight, point in WINDOWS.items():
        left = point[0] * 2
        top = point[1] * 2
        background = "142237"
        ink = "526E83"
        if lit:
            background = "152C46"
            ink = "95F9FF"
        tile.rect(left, top, 8, 8, background)
        # 每个窗口留出边框，上下两行之间也要留出深色底边
        if left == 8:
            left = left + 3
        else:
            left = left + 2
        if top == 8:
            top = top + 1
        else:
            top = top + 2
        for row, bits in enumerate(DIGITS[weight]):
            for column, bit in enumerate(bits):
                if bit == "1":
                    tile.rect(left + column, top + row, 1, 1, ink)
    for row, metals in enumerate((BRONZE, CERAMIC, COPPER)):
        tile.rect(8, row * 2, 16, 2, metals[0])
        tile.rect(8, row * 2, 2, 2, metals[1])
        tile.rect(20, row * 2, 4, 2, metals[2])
    return tile


def texture():
    """柱身、数字和端面分开取材，物品栏也保留完整的位权"""
    folder = ASSETS / "textures/block"
    (folder / "signal_post.png").write_bytes(dial(False).encode(3))
    (folder / "signal_post_lit.png").write_bytes(dial(True).encode(2))
    cap = Tile("4A2A28", 16)
    finish(cap, 4, 8, COPPER)
    finish(cap, 5, 6, CERAMIC)
    finish(cap, 6, 4, BRONZE)
    cap.rect(7, 7, 2, 2, "28529F")
    (folder / "signal_post_cap.png").write_bytes(cap.encode(4))


def collar(mode):
    """蓝色或红色表示粉末材质。上半张是接头正面，下半张的箭头表示收发方向"""
    colors = ("2366D8", "7BDAFE", "142966")
    if mode.startswith("red"):
        colors = ("CE351F", "FFA367", "66192B")
    plate = Tile(colors[0], 16)
    plate.ridge(0, 0, 8, 8, colors[0], colors[1], colors[2])
    plate.ridge(2, 2, 4, 4, BRONZE[0], COPPER[1], BRONZE[2])
    plate.rect(3, 3, 2, 2, colors[1])
    for row in range(8):
        plate.rect(8, row, 8, 1, colors[0])
        plate.rect(8, row, 1, 1, colors[1])
        plate.rect(14, row, 2, 1, colors[2])
    arrow = (0, 2, 4, 6, 2, 2, 2, 0)
    for row, width in enumerate(arrow):
        height = row
        if mode.endswith("in"):
            height = 7 - row
        plate.rect(4 - width // 2, 8 + height, width, 1, "FFF5D0")
    texture_name = "signal_post_" + mode + ".png"
    (ASSETS / "textures/block" / texture_name).write_bytes(plate.encode(3))


def save(name, content):
    """每个模型只写一份，六个方向由方块状态旋转得到"""
    path = ASSETS / (name + ".json")
    path.write_text(json.dumps(content, indent=2) + "\n", encoding="utf-8")


def model(name, elements):
    """柱身与接头引用同一张金属贴图，破坏时也能显示正确的铜色碎屑"""
    textures = {"particle": PREFIX, "plate": PREFIX, "cap": PREFIX + "_cap"}
    if name[1:].isdigit():
        textures["lit"] = PREFIX + "_lit"
    save("models/block/signal_post" + name, {"textures": textures, "elements": elements})


def body():
    """外壳的每个面都有四个暗色窗口，接头会遮住它所在的那一面"""
    faces = {}
    for side in TURNS:
        faces[side] = {"texture": "#plate", "uv": [3, 3, 13, 13]}
    return {"from": [3, 3, 3], "to": [13, 13, 13], "faces": faces}


def sleeve(depth, margin, row, end):
    """从接头端面往柱心叠放三圈不同粗细的零件"""
    faces = {}
    for side in ("up", "down", "east", "west"):
        faces[side] = {"texture": "#plate", "uv": [4, row, 12, row + 1]}
    if end:
        faces["north"] = {"texture": "#cap", "uv": [4, 4, 12, 12]}
    else:
        faces["north"] = {"texture": "#plate", "uv": [4, row, 12, row + 1]}
    faces["south"] = {"texture": "#plate", "uv": [4, row, 12, row + 1]}
    start = [margin, margin, depth]
    stop = [16 - margin, 16 - margin, depth + 1]
    return {"from": start, "to": stop, "faces": faces}


def lamp(left, top):
    """小窗比外壳稍高一点，防止同一平面的两张贴图闪烁"""
    face = {"texture": "#lit", "uv": [left, top, left + 4, top + 4]}
    start = [16 - left - 4, 16 - top - 4, 2.97]
    stop = [16 - left, 16 - top, 2.97]
    return {"from": start, "to": stop, "faces": {"north": face}}


def item_arm(parts, up):
    """物品栏使用竖直的完整接线柱，让玩家能看见上下两个铜套"""
    elements = []
    for part in parts:
        start = part["from"]
        stop = part["to"]
        bottom = start[2]
        end = "down"
        if up:
            bottom = 16 - stop[2]
            end = "up"
        faces = {}
        for side in ("north", "east", "south", "west"):
            faces[side] = part["faces"]["east"]
        faces[end] = part["faces"]["north"]
        elements.append({"from": [start[0], bottom, start[1]], "to": [stop[0], bottom + 1, stop[1]], "faces": faces})
    return elements


def terminal(mode, foot):
    """有色套环包住铜套，水平接头从柱身落到地面粉线所在的高度"""
    name = "_" + mode
    textures = {"particle": PREFIX, "tip": PREFIX + name}
    band = {"texture": "#tip", "uv": [8, 0, 16, 8]}
    faces = {"east": band, "west": band, "down": band}
    faces["north"] = {"texture": "#tip", "uv": [0, 0, 8, 8]}
    faces["up"] = {"texture": "#tip", "uv": [0, 8, 8, 16]}
    parts = [{"from": [3.94, 3.94, 0], "to": [12.06, 12.06, 3], "faces": faces}]
    if foot:
        name = name + "_foot"
        contacts = {}
        for side in TURNS:
            contacts[side] = band
        parts.append({"from": [6, 0, 0.1], "to": [10, 4, 2.85], "faces": contacts})
    save("models/block/signal_post" + name, {"textures": textures, "elements": parts})


def add_tip(layers, directions, side, angles):
    """只有指定的外端能换成粉线接头，另一头始终画普通铜套"""
    for first in (True, False):
        selected = []
        for route in directions:
            ends = route.split("_")
            if first and ends[0] == side:
                selected.append(route)
            if not first and ends[1] == side:
                selected.append(route)
        if not selected:
            continue
        flag = "false"
        if first:
            flag = "true"
        for mode in MODES:
            name = PREFIX + "_" + mode
            if side not in ("up", "down"):
                name = name + "_foot"
            condition = {"route": "|".join(selected), "first": flag, "mode": mode}
            part = {"model": name, "x": angles[0], "y": angles[1]}
            layers.append({"when": condition, "apply": part})


def draw():
    """每格只显示一对接头，四个数字按各自的电平点亮"""
    texture()
    for mode in MODES:
        collar(mode)
        terminal(mode, False)
        terminal(mode, True)
    core = body()
    parts = [sleeve(0, 4, 2, True), sleeve(1, 5, 1, False), sleeve(2, 4, 0, False)]
    model("_body", [core])
    model("_arm", parts)
    item = [core]
    item.extend(item_arm(parts, False))
    item.extend(item_arm(parts, True))
    model("", item)
    layers = [{"apply": {"model": PREFIX + "_body"}}]
    routes = []
    directions = list(TURNS)
    for index, side in enumerate(directions):
        for other in directions[index + 1:]:
            routes.append(side + "_" + other)
    for weight, point in WINDOWS.items():
        model("_" + str(weight), [lamp(point[0], point[1])])
    feet = []
    for route in routes:
        if "down" not in route:
            feet.append(route)
    model("_base", item_arm(parts, False))
    layers.append({"when": {"route": "|".join(feet)}, "apply": {"model": PREFIX + "_base"}})
    for side, angles in TURNS.items():
        connected = []
        for route in routes:
            if side in route.split("_"):
                connected.append(route)
        arm = {"model": PREFIX + "_arm", "x": angles[0], "y": angles[1]}
        # 已改成粉线口的端面不再绘制原铜套，避免同一位置出现两张贴图
        plain = [{"mode": "bus", "route": "|".join(connected)}]
        for first, flag in ((0, "false"), (1, "true")):
            matches = []
            for route in connected:
                if route.split("_")[first] == side:
                    matches.append(route)
            if matches:
                plain.append({"route": "|".join(matches), "first": flag})
        condition = {"OR": plain}
        layers.append({"when": condition, "apply": arm})
        add_tip(layers, connected, side, angles)
        for weight in WINDOWS:
            values = []
            for signal in range(16):
                if signal & weight:
                    values.append(str(signal))
            # 从北侧翻到顶面和底面后还差半圈，让亮字恰好盖在原来的暗字上
            turn = angles[1]
            if side in ("up", "down"):
                turn = 180
            lit = {"model": PREFIX + "_" + str(weight), "x": angles[0], "y": turn}
            layers.append({"when": {"power": "|".join(values)}, "apply": lit})
    save("blockstates/signal_post", {"multipart": layers})


if __name__ == "__main__":
    draw()
