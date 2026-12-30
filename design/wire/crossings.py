"""交叉点沿用地面粉线的材质，模型只抬高上层并保留两个独立的染色通道"""
import json
import sys
from pathlib import Path

DESIGN = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile

ROOT = DESIGN.parent
ASSETS = ROOT / "src/main/resources/assets/sapphirelogic"
LEGACY = ROOT / "versions/legacy/src/main/resources/assets/sapphirelogic"
PREFIX = "sapphirelogic:block/"
# 模型按十六分之一格计量，粉末只比盖板高一点，避免两层贴图闪烁
COVER_HEIGHT = 2
TOP = COVER_HEIGHT + 1 / 16
FLOOR = 0.25
LIP = 0.02
DIRECTIONS = ("north", "east", "south", "west")
# 表中方向指下层，东西向上层和普通地面粉线一样，把第二张纹理旋转 270 度
LOWER = {
    "north_south": ("crossing_across", 270),
    "east_west": ("crossing_straight", 0),
    "south_west": ("crossing_bend", 0),
    "north_west": ("crossing_bend", 90),
    "north_east": ("crossing_bend", 180),
    "south_east": ("crossing_bend", 270)
}


def save(path, content):
    """新旧版共用坐标，只在纹理引用和掉落格式上有区别"""
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def grains():
    """只补东北角内侧的几粒粉，两段直线直接接到地面粉线的纹理上"""
    tile = Tile(None, 16)
    light = "FFFFFF"
    dim = "C7C7C7"
    tile.rect(7, 4, 2, 1, light)
    tile.rect(9, 4, 1, 1, dim)
    tile.rect(9, 5, 1, 1, light)
    tile.rect(10, 5, 1, 1, dim)
    tile.rect(10, 6, 1, 1, light)
    tile.rect(11, 6, 1, 1, dim)
    tile.rect(11, 7, 1, 2, light)
    return tile


def part(model, angle):
    """保留几何方向，由游戏在加载时选择玩家安装的资源包"""
    return {"model": PREFIX + model, "y": angle}


def arm(prefix, direction):
    """东、西两段和普通粉线共用横向纹理及其旋转方向"""
    angle = 0
    if direction in ("east", "west"):
        angle = 270
    return part(prefix + direction, angle)


def states():
    """下层保留原来的直角，顶部沿剩余两边接入，中间的转折单独旋转"""
    layers = [{"apply": part("insulating_cover", 0)}]
    for direction in DIRECTIONS:
        routes = []
        for route in LOWER:
            if direction in route:
                routes.append(route)
        model = arm("sapphire_wire_", direction)
        layers.append({"when": {"lower": "|".join(routes)}, "apply": model})
    for route, style in LOWER.items():
        model, angle = style
        middle = part("sapphire_wire_dot", 0)
        if route == "north_south":
            middle = part("sapphire_wire_middle", 0)
        elif route == "east_west":
            middle = part("sapphire_wire_across", 270)
        layers.append({"when": {"lower": route}, "apply": middle})
        when = {"lower": route, "top": "sapphire|redstone"}
        layers.append({"when": when, "apply": part(model, angle)})
        if model == "crossing_bend":
            for direction in DIRECTIONS:
                if direction not in route:
                    layers.append({"when": when, "apply": arm("crossing_", direction)})
    save(ASSETS / "blockstates/wire_crossing.json", {"multipart": layers})


def face(side, start, end, uv):
    """上层表面和侧边只使用上层自己的信号颜色"""
    surface = {"uv": uv, "texture": "#line", "tintindex": 1}
    return {"from": start, "to": end, "faces": {side: surface}}


def write_model(name, sprite, elements, legacy, channel="line"):
    """新版的贴图标记透明，旧版交给客户端指定渲染层"""
    folder = ASSETS
    texture = {"sprite": sprite, "force_translucent": True}
    if legacy:
        folder = LEGACY
        texture = sprite
    record = {"ambientocclusion": False, "textures": {"particle": sprite, channel: texture}, "elements": elements}
    save(folder / ("models/block/" + name + ".json"), record)


def cover_model(legacy, name, start, end, wide_faces):
    """板面用完整玻璃纹理，窄边只取材质里的两行包边，防止侧面露出空洞"""
    faces = {}
    for side in DIRECTIONS + ("up", "down"):
        height = 2
        if side in wide_faces:
            height = 16
        faces[side] = {"uv": [0, 0, 16, height], "texture": "#panel"}
    element = {"from": start, "to": end, "faces": faces}
    write_model(name, PREFIX + "insulating_cover", [element], legacy, "panel")


def powder(name, source, start, end, legacy):
    """直接读取地面模型引用的粉线材质，水平部分保持原尺寸，两端折到铜边外侧"""
    path = ASSETS / ("models/block/sapphire_wire_" + source + ".json")
    reference = json.loads(path.read_text(encoding="utf-8"))
    sprite = reference["textures"]["line"]["sprite"]
    elements = [face("up", [5, TOP, start], [11, TOP, end], [5, start, 11, end])]
    if start == 0:
        elements.append(face("north", [5, FLOOR, -LIP], [11, TOP, -LIP], [5, 0, 11, COVER_HEIGHT]))
    if end == 16:
        edge = 16 + LIP
        elements.append(face("south", [5, FLOOR, edge], [11, TOP, edge], [5, 16 - COVER_HEIGHT, 11, 16]))
    write_model("crossing_" + name, sprite, elements, legacy)


def models(legacy):
    """整条直线与四个短接头都使用原有粉线，转角的透明部分露出盖板下的接头"""
    cover_model(legacy, "insulating_cover", [0, 0, 0], [16, COVER_HEIGHT, 16], ("up", "down"))
    cover_model(legacy, "insulating_riser", [3, COVER_HEIGHT, 0], [13, 16, 1], ("north", "south"))
    powder("straight", "middle", 0, 16, legacy)
    powder("across", "across", 0, 16, legacy)
    powder("north", "middle", 0, 4, legacy)
    powder("south", "middle", 12, 16, legacy)
    powder("east", "across", 12, 16, legacy)
    powder("west", "across", 0, 4, legacy)
    corner = face("up", [7, TOP, 4], [12, TOP, 9], [7, 4, 12, 9])
    write_model("crossing_bend", PREFIX + "crossing_bend", [corner], legacy)


def loot(folder, modern):
    """支撑块消失时返还全部实际材料，空盖板不会额外产出一份粉"""
    pools = []
    for item, upper in (("sapphirelogic:sapphire_dust", ""), ("sapphirelogic:insulating_cover", ""),
                        ("sapphirelogic:sapphire_dust", "sapphire"), ("minecraft:redstone", "redstone")):
        entry = {"type": "minecraft:item", "name": item}
        pool = {"rolls": 1, "entries": [entry]}
        if modern:
            entry["condition"] = {"type": "minecraft:survives_explosion"}
            if upper:
                pool["condition"] = {"type": "minecraft:match_block", "blocks": "sapphirelogic:wire_crossing",
                                     "state": {"top": upper}}
        else:
            conditions = [{"condition": "minecraft:survives_explosion"}]
            if upper:
                conditions.append({"condition": "minecraft:block_state_property",
                                   "block": "sapphirelogic:wire_crossing", "properties": {"top": upper}})
            pool["conditions"] = conditions
        pools.append(pool)
    save(ROOT / folder / "blocks/wire_crossing.json", {"type": "minecraft:block", "pools": pools})


def main():
    """绝缘盖板与交叉线共用高度，保留地面粉线和原版红石的材质"""
    states()
    models(True)
    models(False)
    (ASSETS / "textures/block/crossing_bend.png").write_bytes(grains().encode(0))
    loot("src/main/resources/data/sapphirelogic/loot_table", True)
    loot("versions/1.21.1/src/main/resources/data/sapphirelogic/loot_table", False)
    loot("versions/legacy/java17/main/resources/data/sapphirelogic/loot_tables", False)


if __name__ == "__main__":
    main()
