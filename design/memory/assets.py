"""生成蓝晶存储单元的底板、可拼接触点和装配台原理图"""
import json
from pathlib import Path
import sys

DESIGN = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile
from schematic import draw_schematic

ASSETS = DESIGN.parent / "src/main/resources/assets/sapphirelogic"
BLOCK = ASSETS / "textures/block"
MODELS = ASSETS / "models/block"
MODEL_ID = "sapphirelogic:block/memory_cell"
SIDES = ("north", "east", "south", "west", "up", "down")
ANGLES = {"north": 0, "east": 90, "south": 180, "west": 270}
COPPER = "bd6735"
GOLD = "ffca63"
BLUE = "5dd8ff"
RESET = "f27667"


def surface():
    """从上往下看，蓝色三角指向输出，时钟和复位在左右两侧"""
    board = Tile("10182d", 32)
    board.ridge(0, 0, 32, 32, "213144", "758da0", "0e1524")
    board.ridge(2, 2, 28, 28, "123840", "276772", "0b2429")
    for left in (3, 26):
        for top in (3, 26):
            board.ridge(left, top, 3, 3, COPPER, GOLD, "693626")
    # 两条控制线穿过晶体底座，数据只在前后方向进出
    board.rect(3, 13, 26, 2, GOLD)
    board.rect(3, 17, 26, 2, RESET)
    board.rect(14, 4, 4, 24, "245fbc")
    board.rect(15, 5, 2, 23, BLUE)
    board.ridge(8, 8, 16, 16, "0c1831", COPPER, "50291d")
    board.ridge(10, 10, 12, 12, "142046", "e79840", GOLD)
    for row in range(4):
        board.rect(15 - row, row + 2, 2 + row * 2, 1, BLUE)
    board.ridge(12, 25, 8, 5, "296dcc", BLUE, "153575")
    board.ridge(2, 12, 6, 8, COPPER, GOLD, "582a1f")
    board.ridge(24, 12, 6, 8, "ad413c", RESET, "612128")
    return board


def gem(active):
    """晶体熄灭时呈深蓝色，写入一后亮起浅蓝切面"""
    tones = ("0b1655", "1237a2", "235ccb", "4681dc")
    if active:
        tones = ("1259bb", "1794fc", "62e6ff", "edffff")
    tile = Tile(tones[0], 16)
    tile.ridge(1, 1, 14, 14, tones[1], tones[2], tones[0])
    tile.ridge(3, 3, 10, 10, tones[2], tones[3], tones[1])
    tile.rect(4, 5, 3, 3, tones[3])
    tile.rect(7, 4, 3, 2, tones[3])
    tile.rect(10, 10, 3, 2, tones[1])
    return tile


def write_json(path, value):
    """按资源名称写入标准模型文件，保留可读的缩进"""
    content = json.dumps(value, indent=2, ensure_ascii=False)
    path.write_text(content + "\n", encoding="utf-8")


def part(start, end, texture):
    """给一个零件的六个面指定同一张贴图"""
    faces = {}
    for face in SIDES:
        faces[face] = {"texture": "#" + texture, "uv": [0, 0, 16, 16]}
    return {"from": start, "to": end, "faces": faces}


def board_model():
    """底板、晶体和左右触点构成背包与世界共用的基础模型"""
    base = part([0, 0, 0], [16, 2, 16], "edge")
    base["faces"]["up"]["texture"] = "#panel"
    return [
        base,
        part([5, 2, 5], [11, 3, 11], "rim"),
        part([5.5, 3, 5.5], [10.5, 5, 10.5], "gem"),
        part([6.5, 5, 6.5], [9.5, 6, 9.5], "gem"),
        part([6, 2, 1], [10, 2.7, 4], "gem"),
        part([6, 2, 12], [10, 2.7, 15], "data"),
        part([1, 2, 6], [4, 2.7, 10], "clock"),
        part([12, 2, 6], [15, 2.7, 10], "reset")
    ]


def model(suffix, pieces, textures):
    """单独的接缝和时钟指示灯由方块状态按需叠加"""
    data = {"parent": "minecraft:block/block", "textures": textures, "elements": pieces}
    write_json(MODELS / ("memory_cell" + suffix + ".json"), data)


def models():
    """高低电平只替换晶体颜色，接缝的两条铜线一直伸到相邻底板"""
    textures = {
        "particle": MODEL_ID, "panel": MODEL_ID, "edge": "sapphirelogic:block/gate_edge",
        "clock": MODEL_ID + "_amber", "reset": MODEL_ID + "_red",
        "data": MODEL_ID + "_off", "rim": "minecraft:block/copper_block", "gem": MODEL_ID + "_off"
    }
    model("", board_model(), textures)
    write_json(MODELS / "memory_cell_on.json", {"parent": MODEL_ID, "textures": {"gem": MODEL_ID + "_lit"}})
    for suffix, left, right in (("_left", 0, 5), ("_right", 11, 16)):
        bridge = [
            part([left, 2.7, 6], [right, 3, 10], "edge"),
            part([left, 3, 6.25], [right, 3.3, 7.5], "clock"),
            part([left, 3, 8.5], [right, 3.3, 9.75], "reset")
        ]
        model(suffix, bridge, textures)
    indicator = part([4, 2.05, 4], [5.5, 2.45, 5.5], "light")
    model("_clock", [indicator], {"light": "minecraft:block/glowstone", "particle": MODEL_ID})
    rules = []
    pieces = (("powered", "false", ""), ("powered", "true", "_on"),
              ("joined_left", "true", "_left"), ("joined_right", "true", "_right"),
              ("clocked", "true", "_clock"))
    for facing, angle in ANGLES.items():
        for field, value, suffix in pieces:
            condition = {"facing": facing, field: value}
            view = {"model": MODEL_ID + suffix, "y": angle}
            rules.append({"when": condition, "apply": view})
    write_json(ASSETS / "blockstates/memory_cell.json", {"multipart": rules})


def contact(color, light):
    """在接点的上缘留一条高光，远看时也能区分颜色"""
    tile = Tile(color, 16)
    tile.ridge(0, 0, 16, 16, color, light, "58292a")
    tile.rect(2, 2, 12, 2, light)
    return tile


def generate():
    """重新生成资源后即可沿用六个版本的常规模型与物品构建任务"""
    (BLOCK / "memory_cell.png").write_bytes(surface().encode(4))
    (BLOCK / "memory_cell_off.png").write_bytes(gem(False).encode(3))
    (BLOCK / "memory_cell_lit.png").write_bytes(gem(True).encode(3))
    (BLOCK / "memory_cell_amber.png").write_bytes(contact(COPPER, GOLD).encode(4))
    (BLOCK / "memory_cell_red.png").write_bytes(contact("bf403a", RESET).encode(4))
    models()
    draw_schematic(ASSETS / "textures/gui/workbench/memory_cell.png")


if __name__ == "__main__":
    generate()
