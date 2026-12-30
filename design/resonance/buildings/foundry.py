"""引电锻场的两种屋架共用三座机柜和六块战斗区域"""
from buildings import forge_timer, foundry_frame, foundry_wires
from buildings.approach import approach
from buildings.masonry import COPPER, GREEN, LIGHT, TEAL, TRIM
from buildings.names import STRUCTURE_NAMES
from pipeline.inhabitants import Occupant
from pipeline.inscriptions import lettering
from pipeline.manifest import NAMESPACE
from pipeline.structure import Structure
from pipeline.world_text import SIGNS

GROUND = -1
WIDTH = 27
BIOMES = ["sapphirelogic:copper_braids", "sapphirelogic:verdigris_flats", "sapphirelogic:shattered_spires"]


def build(vault=False, timed=True):
    """高炉厂和穹顶厂共用占地与锚点，便于在旋转后按原有数量检查供电"""
    name = "induction_forge"
    if vault:
        name = "induction_forge_vault"
    if timed:
        name = name + "_timed"
    site = Structure(name)
    site.box((-WIDTH, GROUND, -27), (WIDTH, 0, 25), "deepslate_tiles")
    site.box((-WIDTH, 2, -27), (WIDTH, 26, 25), "air")
    floor(site)
    foundry_frame.finish(site, vault)
    foundry_wires.circuits(site, vault)
    if timed:
        forge_timer.install(site, vault)
    notices(site)
    site.occupants.append(Occupant(NAMESPACE + ":copper_knight", (0.5, 2, 0.5)))
    return site


def floor(site):
    """中心双菱形之间有一条横道，四周的白石边线标明回廊和检修步道"""
    for x in range(-WIDTH, WIDTH + 1):
        for z in range(-27, 26):
            block = "polished_tuff"
            if abs(x) > 21 or abs(z) > 21:
                block = "polished_blackstone_bricks"
            elif abs(x) in (7, 8) or abs(z) == 18:
                block = "smooth_stone"
            elif (abs(x) + abs(z)) % 6 == 0:
                block = "tuff_bricks"
            if abs(x) in (8, 21) or abs(z) in (2, 18):
                block = TRIM
            if abs(x) in (7, 22) or abs(z) == 19:
                block = TEAL
            if abs(x) == 26 or abs(z) == 25:
                block = GREEN
            site.put(x, 1, z, block)
    for side in (-1, 1):
        for x in (-21, -8, 8, 21):
            for row in (0, 4, 9, 14, 18):
                site.put(x, 1, side * row, LIGHT)
        for row in range(-18, 19, 4):
            site.pillar(side * 26, row, 2, 3, "chiseled_tuff_bricks")
            site.put(side * 26, 4, row, COPPER)
        # 菱形环内的透光地砖与头顶吊具对应，不挡玩家横穿
        for x in range(-3, 4):
            for dz in range(-3, 4):
                distance = abs(x) + abs(dz)
                row = side * 9 + dz
                if distance == 3:
                    site.put(x, 1, row, GREEN)
                elif distance == 2:
                    site.put(x, 1, row, TRIM)
                elif distance <= 1:
                    site.put(x, 0, row, LIGHT)
                    site.put(x, 1, row, "light_blue_stained_glass")
    approach(site, 26, 1, 5, 1, GROUND)


def notices(site):
    """两块标牌提示断点、分区供电和铜甲的弱点"""
    lead = SIGNS.lines("foundry.switch", [
        STRUCTURE_NAMES["induction_forge"],
        ("用蓝晶粉补一处缺口", "Fill a gap with"),
        ("按同柜右侧蓝钮", "Sapphire Dust"),
        ("唤醒铜甲骑士", "Press blue to go")
    ])
    controls = SIGNS.lines("foundry.control", [
        ("柜顶灯亮时可用", "Lit panels only"),
        ("十秒断电，换柜", "10s of power"),
        ("揭开绝缘盖板", "Lift a cover"),
        ("引骑士踩上裸线", "Lure him over it")
    ])
    for x, lines in ((-4, lead), (4, controls)):
        site.put(x, 2, 22, "chiseled_tuff_bricks")
        site.put(x, 3, 22, "dark_oak_sign[rotation=0]")
        lettering(site, (x, 3, 22), lines, "yellow")
