"""交叉面植物的原始像素画和三种生长期，背包与世界共用成熟图案"""
from pipeline.pixels import Tile
from pipeline.manifest import NAMESPACE

STAGES = 3
SPROUT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "...........l....",
    ".....lh...lh....",
    ".....hm..lhm....",
    "......mhmmd.....",
    ".......hm.......",
    ".......md.......",
    ".......dd......."
]

# 绘制时每行对应游戏原始贴图的一行像素，点表示透明
BELL = [
    "................",
    "........mhh.....",
    ".......mh..h....",
    "......hm..lll...",
    ".....lmm.pjkkp..",
    "...mmh.m.pkkqp..",
    "..l.m..m.qfqqq..",
    ".lllh..m..fwf...",
    ".pjkp..m..w.w...",
    ".pkkqp.hm....lh.",
    ".qfqqq.hm..lhhm.",
    "..w.w..hm.lhmm..",
    "..lhm..hmlhmmd..",
    "...hmhmhhmmd....",
    ".....mhmmd......",
    "......ddd......."
]
REED = [
    "................",
    ".....j..........",
    "....fkp...j.....",
    "....jkp..fkp....",
    "....kkq..jkp....",
    "....ppq..kkq....",
    ".....h...ppq.l..",
    "..l..h....h.lm..",
    "..hl.m.l..h.hm..",
    ".lmh.h.hm.hmh..l",
    "..hmhh.mm.hm..lm",
    "...mhh.mmhmmlhm.",
    "....mhmmhhmhm...",
    "....dmhmhmmd....",
    "......dhmmd.....",
    "......dddd......"
]
PLUME = [
    "................",
    "...........wff..",
    "..........wfj...",
    ".........wfjjq..",
    ".........fjjq...",
    "....wwf..jkq....",
    "...wfj...kq..wf.",
    "...fjjp.hp.wfj..",
    "....kkp.h.fjkqp.",
    "..l..phmh.jkp...",
    "...hm.hmhmp...l.",
    "....lh.hhmm.lhm.",
    "..lm.hmhmmhmh...",
    "...dmmhhhmmd....",
    ".....dmhmmd.....",
    "......dddd......"
]
STEM = [
    "................",
    "................",
    "................",
    "................",
    "................",
    ".........lh.....",
    "........lhm.....",
    "........hm..l...",
    "...lh..hm..hm...",
    "...hmh.hm.lhm...",
    "....mmhmmhmd....",
    "..l..mmhhmd.....",
    "...hm.hmh..lh...",
    "....hmhmmhm.....",
    ".....dmhmmd.....",
    "......dddd......"
]
DRAWINGS = {
    "dusk_bell": (BELL, ["16414f", "247561", "40aa86", "8bd58d", "462577", "7546c6", "b26aff", "e0baff", "fff0c1", "fff9dc"]),
    "amber_reed": (REED, ["45482b", "817739", "b5a84f", "ddcc6a", "713523", "ac4e1b", "df7c25", "ffb837", "ffe09a", "fff6c9"]),
    "windplume": (PLUME, ["254866", "387886", "68b7b4", "b5edc7", "514985", "797fbd", "aab6df", "d0e8eb", "eff7ef", "fffadb"])
}
KEY = "dmhlqpkjfw"


def picture(rows, colors):
    """把色号按顺序映射到叶影、叶面、花冠和高光"""
    image = Tile("", 16)
    if len(rows) != 16:
        raise ValueError("植物图案高度错误")
    for y in range(16):
        if len(rows[y]) != 16:
            raise ValueError("植物图案宽度错误 " + rows[y])
        for x in range(16):
            mark = rows[y][x]
            if mark != ".":
                image.rect(x, y, 1, 1, colors[KEY.index(mark)])
    return image.encode(0)


def write(pack):
    """世界模型按年龄切换，物品模型只引用成熟图，资源包可以独立替换任意阶段"""
    assets = "assets/" + NAMESPACE + "/"
    for name, style in DRAWINGS.items():
        rows, colors = style
        variants = {}
        stages = [SPROUT, STEM, rows]
        for age in range(STAGES):
            path = "block/" + name + "_" + str(age)
            texture = NAMESPACE + ":" + path
            pack.files[assets + "textures/" + path + ".png"] = picture(stages[age], colors)
            pack.write_json(assets + "models/" + path + ".json", {
                "parent": "minecraft:block/cross", "textures": {"cross": texture}
            })
            variants["age=" + str(age)] = {"model": texture}
        pack.write_json(assets + "blockstates/" + name + ".json", {"variants": variants})
        pack.write_json(assets + "models/item/" + name + ".json", {
            "parent": "minecraft:item/generated", "textures": {"layer0": f"{NAMESPACE}:block/{name}_2"}
        })
        pack.write_json(assets + "items/" + name + ".json", {
            "model": {"type": "minecraft:model", "model": NAMESPACE + ":item/" + name}
        })
        loot(pack, name)
    for kind in ("block", "item"):
        key = "data/minecraft/tags/" + kind + "/small_flowers.json"
        pack.write_json(key, {"replace": False, "values": [NAMESPACE + ":dusk_bell"]})


def loot(pack, name):
    """拆除取回一株，采收留根时由方块自己负责掉落"""
    entry = {"type": "minecraft:item", "name": NAMESPACE + ":" + name}
    pack.write_json(f"data/{NAMESPACE}/loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [entry], "condition": {"type": "minecraft:survives_explosion"}}]
    })
