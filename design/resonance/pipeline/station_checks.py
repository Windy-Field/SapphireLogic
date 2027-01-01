"""检查末班站的自然生成、站台左右对称、三组电路与唯一守卫"""
import json

from buildings import last_station
from buildings.station_hall import CENTER_ROW, DECK, DESK, FLOOR, LIFT, LIFT_ROW, UPPER
from pipeline.manifest import Addon, NAMESPACE
from pipeline.validation import ROOT, check_member, check_resident, check_template
from worldgen.distribution import ROADS

NAME = "last_station"
CODES = {"D": "11110101", "R": "10111101", "U": "10101111"}


def check_station(pack, archive, combined):
    """仅组合版应含有自然模板、名册和唯一的报务员"""
    files = set(archive.namelist())
    rule = ROOT + "worldgen/structure/last_station.json"
    template = ROOT + "structure/last_station.nbt"
    loot = ROOT + "loot_table/chests/resonance/last_station.json"
    for path in (rule, template, loot):
        if (path in files) != combined:
            raise ValueError("末班站和安装版本不符 " + path)
    if not combined:
        return
    pack.addon = Addon()
    site = last_station.build(pack)
    check_member(archive, ROADS, NAME)
    check_template(archive, site, 64)
    check_resident(site, "listener")
    if site.occupants[0].point != (0.5, DECK, 0.5):
        raise ValueError("原生报务员偏离场地登记中心")
    if json.loads(archive.read(rule))["biomes"] != last_station.BIOMES:
        raise ValueError("末班站的自然群系不符")
    if site.bounds() != ([-31, -1, -26], [31, 39, 28]):
        raise ValueError("站台超出四座索塔和入口围成的边界")
    symmetry(site)
    terminals(site)
    supplies(archive, loot)
    for skin in ("listener", "listener_open", "listener_lights"):
        pixels = archive.read("assets/" + NAMESPACE + "/textures/entity/" + skin + ".png")
        if pixels[16:24] != bytes.fromhex("0000020000000200"):
            raise ValueError("报务员材质不是 512 像素 " + skin)
    print("Last Station verified: one guardian, mirrored hall, three radios, two working lift shafts")


def symmetry(site):
    """除字母灯、名册箱和读带机外，检验中轴两侧每块建材是否相同"""
    for point, state in site.blocks.items():
        x, y, z = point
        if x <= 0:
            continue
        if 11 <= y <= 17:
            if z == -7 and 20 <= x <= 24:
                continue
            if z == -18 and x <= 2:
                continue
        if x == 2 and y == DECK and -21 <= z <= -19:
            continue
        opposite = site.blocks.get((-x, y, z), "air")
        if state.partition("[")[0] != opposite.partition("[")[0]:
            raise ValueError(f"末班站未对称 {point} {state} 对侧 {opposite}")


def terminals(site):
    """核对三个金座、两层升降台、吊篮净空与上层近战位置"""
    if last_station.CODES != CODES:
        raise ValueError("报台需要四拍长划，长划依次排在第一、二、三位")
    buttons = set()
    for point, state in site.blocks.items():
        material = state.partition("[")[0]
        if material.endswith("_fence") or material.endswith("_fence_gate"):
            raise ValueError("末班站的钩索通路不能被栅栏挡住 " + str(point))
        if state == last_station.BUTTON:
            buttons.add(point)
    expected = {(-DESK, UPPER + 1, 2), (0, UPPER + 1, CENTER_ROW + 2), (DESK, UPPER + 1, 2)}
    if buttons != expected:
        raise ValueError("收报按钮移位或残留求救开关 " + str(buttons))
    for x, y, z in buttons:
        if site.blocks[(x, y - 1, z)] != "gold_block":
            raise ValueError("报台按钮缺少金座")
    for side in (-1, 1):
        east = LIFT * side
        for y in (FLOOR, UPPER):
            machine = site.blocks[(east, y, LIFT_ROW)]
            if machine != NAMESPACE + ":resonance_lift[facing=north,stage=1]":
                raise ValueError("升降井机头偏转 " + str(east))
            if site.blocks[(east, y - 1, LIFT_ROW + 2)] != "amethyst_block":
                raise ValueError("升降台缺少紫水晶底座")
        for x in range(east - 1, east + 2):
            for z in (LIFT_ROW - 2, LIFT_ROW - 1):
                for y in range(FLOOR, UPPER + 4):
                    if site.blocks[(x, y, z)] != "air":
                        raise ValueError(f"吊篮井堵塞 {x} {y} {z}")
    for x, z in ((-16, 3), (0, -8), (16, 3)):
        for y in (UPPER + 1, UPPER + 2):
            if site.blocks[(x, y, z)] != "air":
                raise ValueError("近战位置被挡住 " + str((x, y, z)))


def supplies(archive, path):
    """名册和 A 带必须独立保底，补上最右一孔应得到真实的回执 R"""
    contents = json.loads(archive.read(path))
    fixed = {}
    for pool in contents["pools"]:
        if "conditions" in pool or len(pool["entries"]) != 1:
            continue
        entry = pool["entries"][0]
        if "name" in entry:
            fixed[entry["name"]] = entry
    if "minecraft:written_book" not in fixed or "minecraft:paper" not in fixed:
        raise ValueError("末班站缺少名册或备用纸")
    tape = fixed[NAMESPACE + ":punched_tape"]
    tags = tape["modifier"]["components"]["minecraft:custom_data"]
    if tags["sapphirelogic_pattern"] != 0b10111100:
        raise ValueError("名册中的 A 带不能用第八孔改成 R")
