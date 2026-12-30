"""三座可进出的遗迹和两种小型地标"""
import math
from buildings.storage import alcove, cabinet, pocket, recess
from treasure.rewards import ARCHIVE, OBSERVATORY, RELAY
from treasure.expedition import NEEDLE, OUTCROP, WILLOW
from buildings.masonry import BASALT, BRICK, COPPER, GLASS, GOLD, GREEN
from buildings.masonry import LAMP, LEVER, LIGHT, RIM, TEAL, TRIM
from buildings.masonry import beacon, circle, crystal, island, lamp_floor, post


def arch(model, center, z, width, foot, block):
    """以逐层内收的石拱代替平顶，拱脚高度由建筑决定"""
    for side in (-1, 1):
        previous_height = 0
        for step in range(width + 1):
            distance = width - step
            x = center + side * distance
            height = foot + round(math.sqrt(width * width - distance * distance))
            # 相邻两列在拱顶可能等高，仍需保留两格厚的拱面
            bottom = min(previous_height + 1, height)
            model.pillar(x, z, bottom, height + 1, block)
            previous_height = height


def two_inputs(model, gate, broken):
    """左右两个开关沿独立的白石沟槽进入门，中央输出驱动灯"""
    for side in (-1, 1):
        x = side * 4
        model.put(x, 0, 5, COPPER)
        model.put(x, 1, 5, LEVER)
        for z in range(1, 5):
            lamp_floor(model, x, z)
        for column in range(1, 4):
            lamp_floor(model, column * side, 1)
    if broken:
        model.put(-4, 1, 3, "air")
    model.put(0, 0, 1, TRIM)
    model.put(0, 1, 1, "sapphirelogic:" + gate + "[facing=north,powered=false]")
    for z in range(-3, 1):
        lamp_floor(model, 0, z)
    model.put(0, 1, -4, LAMP)


def relay():
    """南侧的中继站保留一根断线。入口的两排灯柱指向中央高环"""
    model = island("relay", 13, 12, 10)
    for side in (-1, 1):
        x = 8 * side
        for z in (-6, 6):
            post(model, x, z, 6)
        model.box((x - 1, 6, -6), (x + 1, 6, 6), TEAL)
        model.box((x, 7, -6), (x, 7, 6), GREEN)
        for z in (-3, 0, 3):
            model.put(x, 5, z, "iron_chain")
            model.put(x, 4, z, LIGHT)
        for z in (-9, 0, 9):
            beacon(model, 5 * side, z)
        for z in range(-11, 12):
            model.put(6 * side, 0, z, GOLD)
    for x in (-3, 3):
        beacon(model, x, -11)
        beacon(model, x, 11)
    model.box((-2, 0, 8), (2, 0, 10), RIM)
    two_inputs(model, "and_gate", True)
    # 西廊的备件柜与对面工具架共用柱距，给两只拉杆留出完整的进出路线
    cabinet(model, RELAY, "polished_tuff", "stripped_dark_oak_log", TEAL, BRICK)
    alcove(model, (8, 1, 0), "west", "polished_tuff", "stripped_dark_oak_log", TEAL, BRICK)
    model.put(8, 1, 0, "crafting_table")
    return model


def archive():
    """记忆库的八列四行光窗保存 ASCII 码，最左列代表最高位"""
    model = island("archive", 14, 14, 12)
    model.box((-11, 1, -10), (11, 13, -9), BRICK)
    for index in range(4):
        code = ord("HELP"[index])
        y = 10 - index * 2
        for column in range(8):
            x = column * 2 - 7
            tile = "black_concrete"
            if code // (2 ** (7 - column)) % 2 == 1:
                tile = LIGHT
            model.put(x, y, -8, tile)
            model.put(x, y - 1, -8, GOLD)
            model.put(x + 1, y, -8, TEAL)
            model.put(x + 1, y - 1, -8, TEAL)
    for side in (-1, 1):
        x = 10 * side
        for z in (-9, -3, 3, 9):
            post(model, x, z, 10)
        for z in range(-8, 8):
            model.pillar(x + side, z, 1, 4, "bookshelf")
            model.pillar(x + side, z, 5, 8, GLASS)
            model.put(x, 10, z, COPPER)
        for z in (-6, 0, 6):
            model.box((x - 1, 4, z - 1), (x + 1, 4, z + 1), GREEN)
        for column in range(4, 10):
            model.pillar(column * side, 9, 1, 7, RIM)
            model.pillar(column * side, 10, 2, 5, "blue_stained_glass")
            model.put(column * side, 7, 10, COPPER)
        post(model, 4 * side, 9, 8)
        post(model, 9 * side, -9, 13)
        crystal(model, 9 * side, 17, -9, 1, 3)
        for z in (-5, 1, 6):
            beacon(model, 6 * side, z)
        model.box((side * 3, 0, -6), (side * 3, 0, 13), COPPER)
        for step in range(8):
            col = side * (10 - step)
            y = 11 + step // 2
            model.box((col, y, -10), (col, y, 10), GREEN)
            model.box((col, y, 11), (col, y, 11), COPPER)
            for z in (-7, 0, 7):
                model.put(col, y, z, RIM)
    model.box((10, 1, -1), (12, 4, 1), "air")
    model.box((10, 5, -1), (12, 5, 1), COPPER)
    arch(model, 0, 10, 4, 5, TRIM)
    arch(model, 0, -8, 9, 7, COPPER)
    model.put(0, 10, 11, LIGHT)
    # 天窗将两片铜瓦连成一个完整的屋顶
    for x in range(-2, 3):
        model.box((x, 15, -10), (x, 15, 10), GLASS)
    for z in range(-10, 11, 5):
        model.box((-3, 15, z), (3, 15, z), COPPER)
        model.pillar(0, z, 12, 14, "iron_chain")
        model.put(0, 11, z, LIGHT)
    for side in (-1, 1):
        for x in (4, 7):
            model.box((x * side - 1, 1, -4), (x * side + 1, 1, -4), "dark_oak_slab")
            model.box((x * side - 1, 1, 3), (x * side + 1, 1, 3), "dark_oak_slab")
        for z in (-3, 3, 9):
            model.pillar(8 * side, z, 7, 11, "iron_chain")
            model.put(8 * side, 6, z, LIGHT)
    for z in range(-7, 14):
        model.put(0, 0, z, TEAL)
        if z % 4 == 0:
            model.put(0, 0, z, LIGHT)
    model.box((-2, 1, -7), (2, 1, -6), BASALT)
    model.put(0, 2, -6, "lectern[facing=north]")
    # 抄录匣嵌入西墙正中，北墙的光窗和书台前不堆放物品
    recess(model, ARCHIVE)
    model.put(-12, 1, 0, "dark_oak_planks")
    model.put(-12, 2, 0, "dark_oak_planks")
    model.put(-11, 3, 0, "dark_oak_log[axis=z]")
    return model


def observatory():
    """用三道倾斜铜轨组成大型星仪，异或门的两路输入从南面进入"""
    model = island("observatory", 14, 14, 12)
    for radius, material in [(12, GREEN), (10, TRIM), (8, GOLD)]:
        circle(model, 0, radius, material)
    for index in range(8):
        angle = math.pi * index / 4
        x = round(11 * math.cos(angle))
        z = round(11 * math.sin(angle))
        if x == 0 or z == 0:
            continue
        post(model, x, z, 8)
    for step in range(360):
        angle = math.radians(step)
        x = round(10 * math.cos(angle))
        rise = round(10 * math.sin(angle))
        model.put(x, 12 + rise, -4, COPPER)
        model.put(x, 12 + rise, -5, TEAL)
        model.put(round(5 * math.cos(angle)), 12 + rise, round(7 * math.cos(angle)) - 4, GOLD)
        model.put(x, 12 + round(4 * math.cos(angle)), round(9 * math.sin(angle)) - 4, GREEN)
    for side in (-1, 1):
        post(model, side * 10, -4, 10)
        crystal(model, side * 10, 12, -4, 1, 3)
    crystal(model, 0, 12, -4, 3, 5)
    for x in (-4, 4):
        beacon(model, x, 10)
    two_inputs(model, "xor_gate", False)
    # 利用星仪东侧的三格宽支座，从柱脚内侧取用观测记录
    recess(model, OBSERVATORY)
    return model


def needle():
    """不带电路的悬晶小岛，在高空提示附近可能有遗迹"""
    model = island("needle", 5, 5, 8)
    crystal(model, 0, 7, 0, 2, 7)
    crystal(model, -3, 4, 2, 1, 4)
    crystal(model, 2, 3, -2, 1, 3)
    pocket(model, NEEDLE, TEAL)
    return model


def willow():
    """铜根长出紫晶树冠，灯果挂在两侧低枝上"""
    model = island("willow", 8, 8, 10)
    model.pillar(0, 0, 1, 11, "warped_stem")
    for direction in range(7):
        angle = direction * math.tau / 7
        for step in range(1, 6):
            x = round(step * math.cos(angle))
            z = round(step * math.sin(angle))
            level = 5 + step + direction % 3
            model.pillar(x, z, level - 2, level, "stripped_warped_stem")
            model.put(x, 1, z, GREEN)
        for east in range(-3, 4):
            for south in range(-3, 4):
                distance = math.hypot(east, south)
                if distance > 3.1:
                    continue
                leaves = "azalea_leaves[persistent=true]"
                if (east + south) % 3 == 0:
                    leaves = "flowering_azalea_leaves[persistent=true]"
                model.pillar(x + east, z + south, level, level + 3 - int(distance), leaves)
        model.pillar(x, z, level - 4, level - 2, "iron_chain")
        model.put(x, level - 5, z, LIGHT)
        model.put(x, level - 6, z, "amethyst_cluster[facing=down]")
    # 中间的树根向两边分岔，树干前留下能开盖的位置
    model.put(0, 1, 1, "air")
    model.put(0, 1, 2, "air")
    cabinet(model, WILLOW, GREEN, "stripped_warped_stem", "warped_slab")
    return model


def outcrop():
    """三根高低不同的晶柱从原生岩石中生长，地面和水面都能辨认"""
    model = island("outcrop", 4, 4, 5)
    crystal(model, 0, 4, 0, 2, 6)
    crystal(model, 2, 3, 1, 1, 3)
    crystal(model, -2, 2, -1, 1, 3)
    for x, z in [(-2, 2), (2, -2), (-3, 0), (0, -3)]:
        model.put(x, 1, z, "amethyst_block")
        model.put(x, 2, z, "amethyst_cluster")
    pocket(model, OUTCROP, "smooth_basalt")
    return model
