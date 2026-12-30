"""门芯的铜质包边、蓝晶切面和从遗迹带回的半枚碎片"""
from machine.finish import icon
from pipeline.manifest import NAMESPACE
from pipeline.pixels import Tile

ROOT = "assets/" + NAMESPACE + "/"
FRAME = "152732"
COPPER = "C87947"
GLINT = "F8BE7B"
PATINA = "33726F"
SEAL = "resonance_core"
FRAGMENT = "core_fragment"


def shard():
    """带铜扣的断裂晶片，保留与蓝宝石不同的斜边和缺口"""
    palette = {
        "#": "181624", "c": COPPER, "g": GLINT, "s": "6A372B", "o": "30807D",
        "b": "1146C2", "d": "10286E", "w": "DEFBFF", "a": "50CBFF", "v": "8764CC"
    }
    return icon([
        ".........##.....",
        ".......##gg#....",
        "......#wacg#....",
        ".....#wwabc#....",
        "....#waabbd#....",
        "...#caabbdd#....",
        "..#ggaabbd#.....",
        "..#cgcbdd#......",
        "...#scgbb##.....",
        "...#occvddv#....",
        "....#soc##d#....",
        ".....#s#..#.....",
        "......#........."
    ], palette)


def housing():
    """四角的铆钉和内圈的铜线与祭坛的四个铜角相呼应"""
    tile = Tile(FRAME, 16)
    tile.ridge(0, 0, 16, 16, "354652", "647689", "111B27")
    tile.ridge(1, 1, 14, 14, PATINA, "65AAA1", "194945")
    tile.ridge(2, 2, 12, 12, FRAME, "16363E", "4B9288")
    for left in (1, 12):
        for top in (1, 12):
            tile.ridge(left, top, 3, 3, COPPER, GLINT, "7F422D")
    return tile


def face():
    """中心菱形的四个切面共用一张顶面贴图，四向均可安装"""
    tile = housing()
    for row in range(16):
        for column in range(16):
            horizontal = 2 * column - 15
            vertical = 2 * row - 15
            distance = abs(horizontal) + abs(vertical)
            if distance > 14:
                continue
            color = COPPER
            if distance == 14 and vertical < 0:
                color = GLINT
            if distance == 12:
                color = "162957"
            if distance <= 10:
                color = "1235AB"
                if vertical < 0:
                    color = "1679E3"
                if horizontal < 0:
                    color = "224FC2"
                    if vertical < 0:
                        color = "50C5FF"
            if distance <= 6:
                color = "74E5FF"
            if distance <= 2:
                color = "ECFFFF"
            tile.rect(column, row, 1, 1, color)
    return tile


def side():
    """侧面的晶窗让玩家从台阶上也能辨认门芯"""
    tile = housing()
    tile.ridge(3, 4, 10, 8, "274E59", GLINT, "84442E")
    tile.rect(5, 5, 6, 6, "122F66")
    tile.rect(6, 5, 4, 6, "1968CE")
    tile.rect(7, 5, 2, 6, "6EE7FF")
    tile.rect(6, 7, 4, 2, "D9FAFF")
    return tile


def register(pack):
    """在背包和世界中显示同一个方块模型，镐采后保留门芯本体"""
    folder = ROOT + "textures/"
    pack.files[folder + "item/" + FRAGMENT + ".png"] = shard().encode(2)
    fragment = NAMESPACE + ":item/" + FRAGMENT
    pack.write_json(ROOT + "models/item/" + FRAGMENT + ".json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": fragment}
    })
    pack.write_json(ROOT + "items/" + FRAGMENT + ".json", {"model": {"type": "minecraft:model", "model": fragment}})
    model = NAMESPACE + ":block/" + SEAL
    surfaces = {"top": face(), "bottom": housing(), "side": side()}
    textures = {}
    for name, tile in surfaces.items():
        path = SEAL + "_" + name
        pack.files[folder + "block/" + path + ".png"] = tile.encode(3)
        textures[name] = NAMESPACE + ":block/" + path
    pack.write_json(ROOT + "models/block/" + SEAL + ".json", {"parent": "minecraft:block/cube_bottom_top", "textures": textures})
    pack.write_json(ROOT + "items/" + SEAL + ".json", {"model": {"type": "minecraft:model", "model": model}})
    pack.write_json(ROOT + "blockstates/" + SEAL + ".json", {"variants": {"": {"model": model}}})
    pack.addon.client.append("dev.sapphirelogic.resonance.tools.travel.AltarView::register")
