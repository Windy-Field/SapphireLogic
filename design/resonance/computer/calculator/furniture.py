"""演算庭下层的双行灯屏、铜木按键台和左右检修廊"""
from computer.calculator.panel import FACE, KEY_TEXT, KEY_HEIGHT, KEY_ROW
from computer.calculator import engraving
from pipeline.inscriptions import sign
from pipeline.world_text import SIGNS

PATINA = "waxed_oxidized_cut_copper"
COPPER = "waxed_cut_copper"
BRASS = "waxed_exposed_cut_copper"
WOOD = "dark_oak_planks"
FRAME = "polished_blackstone"
POST = "stripped_spruce_log"
LIGHT = "ochre_froglight"
GLASS = "tinted_glass"
LADDER = 10
KEY_HELP = SIGNS.lines("desk_keys", [
    ("按数字和运算符", "Press the keys"),
    ("每边最多两位", "Up to 2 digits"),
    ("同键等它弹起", "Wait for release"),
    ("C 清零", "C clears all")
])
READ_HELP = SIGNS.lines("desk_read", [
    ("上排看算式", "Expression above"),
    ("下排看结果", "Answer below"),
    ("除法与开方", "Division / root"),
    ("左商或根  右余", "Remainder right")
])
DOWN = SIGNS.line("desk_down", "十进制演算 ↓", "Calculator ↓")
UP = SIGNS.line("desk_up", "四位程序 ↑", "4-bit program ↑")


def install(site, rack):
    """先把信号电路装好再安边框，每个交接位置都能单独验证"""
    screen(site, rack.panel)
    gallery(site)
    keyboard(site, rack.panel)
    stairs(site)
    balcony(site)


def screen(site, panel):
    """顶部一排显示算式，底部一排用负号和两盏分隔灯区分读数"""
    for x in range(-23, 24):
        for y in range(-23, -1):
            if (x, y, FACE) in panel.lamps or (x, y, FACE - 1) in panel.lamps:
                continue
            block = "black_concrete"
            if abs(x) == 23 or y in (-23, -2):
                block = PATINA
            elif abs(x) == 22 or y == -13:
                block = FRAME
            site.put(x, y, FACE, block)
    # 两排读数之间留出一道暗铜线，竖笔正前方不能用饰面遮挡灯光
    for x in range(-23, 24):
        site.put(x, -13, FACE + 1, "waxed_weathered_cut_copper_slab")
        for height in (-23, -2):
            material = BRASS
            if x % 6 == 0:
                material = COPPER
            site.put(x, height, FACE + 1, material)
    for side in (-1, 1):
        site.pillar(23 * side, FACE + 1, -23, -2, POST)
        for y in (-22, -13, -3):
            site.put(23 * side, y, FACE + 1, COPPER)
            site.put(22 * side, y, FACE + 1, BRASS)


def gallery(site):
    """屏前留空，地板下的玻璃条可以看见按键送出的信号"""
    for x in range(-24, 25):
        for z in range(12, 46):
            if 24 <= z < 31:
                floor = -18
            elif z >= 31:
                floor = -19
            else:
                floor = -23
            if 30 <= z <= 39 and abs(x) <= 5:
                continue
            if (x, floor, z) in site.blocks:
                raise ValueError("走道遮挡线路 " + str((x, floor, z)))
            block = "dark_prismarine"
            if abs(x) in (6, 14, 22) or z in (15, 23, 31, 40, 45):
                block = BRASS
            elif abs(x) % 4 == 0 and z % 5 == 0:
                block = "sea_lantern"
            elif z < 23 or (z < 30 and abs(x) < 7):
                block = "light_blue_stained_glass"
            # 走道下面有线路上坡时，玻璃允许粉线爬到旁边那一级
            below = site.blocks.get((x, floor - 1, z), "")
            if below.startswith(("sapphirelogic:sapphire_dust", "sapphirelogic:wire_crossing")):
                block = "light_blue_stained_glass"
            site.put(x, floor, z, block)
    for side in (-1, 1):
        side_aisle(site, side)
    for x in range(-23, 24):
        site.put(x, -18, 45, "dark_oak_fence")
        if x % 5 == 0:
            site.put(x, -17, 45, "lantern")


def side_aisle(site, side):
    """檐梁、柱脚和灯笼左右成对，屏幕旁可以透过玻璃查看机架"""
    for z in range(12, 46):
        if z in (12, 20, 28, 36, 44):
            site.pillar(24 * side, z, -17, -2, POST)
            for y in (-16, -10, -4):
                site.put(24 * side, y, z, COPPER)
            site.pillar(23 * side, z, -4, -2, WOOD)
            site.put(23 * side, -5, z, LIGHT)
            site.put(23 * side, -6, z, PATINA)
        else:
            for y in range(-17, -2):
                site.put(24 * side, y, z, GLASS)
    for z in (24, 40):
        for x in range(6, 24):
            site.put(side * x, -2, z, POST + "[axis=x]")
            if x % 4 == 0:
                site.put(side * x, -3, z, COPPER)
                site.put(side * x, -4, z, LIGHT)
    for step in range(5):
        for x in (18, 19, 20):
            site.put(x * side, -19 - step, 23 - step, "polished_tuff_stairs[facing=south]")


def keyboard(site, panel):
    """同一排按钮放在同一高度，数字和符号刻在邻近的小木牌上"""
    for point, name in panel.labels.items():
        symbol = KEY_TEXT.get(name, name[-1])
        engraving.label(site, point, symbol)
    # 最上一级与屏前走道相接，站在这里能看到下排完整的读数
    for x in range(-6, 7):
        site.put(x, -15, 31, "spruce_planks")
        site.put(x, -15, 30, "spruce_stairs[facing=south]")
        site.put(x, -16, 29, "spruce_stairs[facing=south]")
        site.put(x, -17, 28, "spruce_stairs[facing=south]")
    for row in range(4):
        height = KEY_HEIGHT - row
        front = KEY_ROW + row * 2
        for x in range(-5, 6):
            if (x, height, front - 1) not in site.blocks:
                site.put(x, height, front - 1, POST)
            if (x, height - 1, front) not in site.blocks:
                support = "spruce_planks"
                if abs(x) in (1, 5):
                    support = "waxed_copper_grate"
                    site.put(x, height - 2, front, LIGHT)
                site.put(x, height - 1, front, support)
            if (x, height - 1, front - 1) not in site.blocks:
                site.put(x, height - 1, front - 1, "gray_stained_glass")
        for side in (-1, 1):
            site.put(6 * side, height, front - 1, COPPER)
            site.put(7 * side, height, front - 1, POST)
            site.put(7 * side, height - 1, front, "spruce_stairs[facing=north]")
            site.put(6 * side, height - 1, front, "polished_tuff_stairs[facing=north]")
    for side in (-1, 1):
        site.pillar(8 * side, 33, -19, -15, POST)
        site.put(8 * side, -14, 33, "lantern")
        site.put(8 * side, -18, 40, PATINA)
    sign(site, -8, -17, 40, KEY_HELP, "yellow")
    sign(site, 8, -17, 40, READ_HELP, "yellow")


def stairs(site):
    """原主板的外走道通到下层操作位，两个梯井都避开门脚和程序线"""
    for side in (-1, 1):
        x = side * LADDER
        for y in range(-18, 0):
            site.put(x, y, 42, POST)
            site.put(x, y, 43, "ladder[facing=south]")
        site.put(x, 0, 43, "dark_oak_trapdoor[facing=north,half=top,open=true]")
        site.put(x, 0, 42, COPPER)
        sign(site, x, 1, 42, [DOWN], "yellow")
        site.put(x + side, -18, 42, COPPER)
        sign(site, x + side, -17, 42, [UP], "yellow")


def balcony(site):
    """看台比最高排按钮高出四格，视线刚好越过键盘顶沿，能看清灯窗下横"""
    for z in range(42, 46):
        for x in range(-2, 3):
            block = "spruce_planks"
            if z == 42:
                block = BRASS
            if abs(x) == 2:
                block = POST
            site.put(x, -11, z, block)
        for offset in range(7):
            for side in (-1, 1):
                x = side * (3 + offset)
                facing = "west"
                if side < 0:
                    facing = "east"
                site.put(x, -11 - offset, z, "spruce_stairs[facing=" + facing + "]")
    for x in range(-2, 3):
        site.put(x, -10, 45, "dark_oak_fence")
    for side in (-1, 1):
        for z in (42, 45):
            site.pillar(2 * side, z, -18, -12, POST)
        site.put(2 * side, -9, 45, "lantern")
        site.put(2 * side, -11, 42, LIGHT)
        for x in (3, 8, 13, 18):
            site.put(x * side, -3, 28, "sea_lantern")
        for row in range(1, 4):
            site.put(side * 6, KEY_HEIGHT - row, KEY_ROW + row * 2 - 1, PATINA)
