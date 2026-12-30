"""中央断环：四个拉杆直接连接三只与门和一只非门"""
import math
from buildings.storage import alcove, cabinet
from treasure.expedition import GATE
from treasure.rewards import FINALE
from buildings.masonry import BRICK, COPPER, DARK, GOLD, GREEN
from buildings.masonry import LAMP, LEVER, LIGHT, RIM, TEAL, TRIM
from buildings.masonry import beacon, crystal, island, lamp_floor, post

BITS = [8, 4, 2, 1]
LANES = [-9, -3, 3, 9]
DIGITS = {
    8: ["111", "101", "111", "101", "111"],
    4: ["101", "101", "111", "001", "001"],
    2: ["111", "001", "111", "100", "111"],
    1: ["010", "110", "010", "010", "111"]
}


def draw_ring(model):
    """断口留在右上方，外铜、内晶，厚度随圆弧分层变化"""
    for x in range(-18, 19):
        for y in range(1, 36):
            rise = y - 17
            radius = math.hypot(x, rise)
            angle = math.degrees(math.atan2(rise, x))
            if angle < 0:
                angle = angle + 360
            if radius < 13.2 or radius > 17.65:
                continue
            if 28 < angle < 56 or 148 < angle < 154:
                continue
            band = GREEN
            if radius < 14:
                band = TRIM
            elif radius < 15:
                band = "light_blue_concrete"
            elif radius < 16:
                band = DARK
            elif radius > 16.8:
                band = COPPER
            if angle % 22.5 < 3.8:
                band = GOLD
            model.box((x, y, -8), (x, y, -6), band)
            if 14.2 <= radius <= 15.8:
                front = RIM
                if angle % 15 < 2:
                    front = TEAL
                model.put(x, y, -5, front)
            if 16 <= radius < 17 and angle % 22.5 < 6:
                model.put(x, y, -5, COPPER)
    # 斜向的碎铜与碎晶延续圆弧，保留右上方贯穿的裂口
    for x, y in [(13, 26), (10, 30), (8, 32), (-14, 25)]:
        model.put(x, y, -7, GREEN)
        model.put(x, y, -6, LIGHT)
    for x, y in [(15, 27), (12, 31), (16, 29), (9, 33), (13, 28), (11, 33)]:
        model.put(x, y, -8, COPPER)
        model.put(x, y, -7, "blue_ice")
    for x, y in [(-6, 32), (-14, 19), (15, 15), (5, 33), (-11, 8)]:
        model.box((x - 1, y - 1, -6), (x + 1, y + 1, -6), GOLD)
        model.put(x, y, -5, LIGHT)
    crystal(model, 0, 17, -7, 4, 10)
    for side in (-1, 1):
        crystal(model, side * 7, 17, -7, 1, 3)
        for x in range(5, 13):
            model.put(side * x, 17, -7, "iron_chain[axis=x]")
        for y in range(2, 12):
            distance = 10 + y // 2
            model.box((side * distance - 1, y, -9), (side * distance + 1, y, -5), DARK)
            model.put(side * distance, y, -4, GOLD)
    # 环内的四枚悬浮铜扣构成菱形，避开晶核轮廓
    for side in (-1, 1):
        for height in (10, 24):
            x = side * 6
            model.pillar(x, -7, height - 1, height + 1, COPPER)
            model.put(x, height, -6, LIGHT)
            model.put(x + side, height, -7, GREEN)
    for y in range(27, 31):
        model.put(0, y, -7, "iron_chain")
    model.box((-5, 1, -8), (5, 2, -6), BRICK)
    model.box((-3, 3, -8), (3, 3, -6), GREEN)
    model.put(0, 4, -7, LIGHT)


def draw_bit(model, center, weight):
    """从南侧走来时依次能读到 8、4、2、1"""
    rows = DIGITS[weight]
    for row in range(len(rows)):
        for column in range(3):
            block = DARK
            if rows[row][column] == "1":
                block = "ochre_froglight"
            model.put(center + column - 1, 0, row + 13, block)
    model.put(center, 0, 12, COPPER)
    model.put(center, 1, 12, LEVER)


def circuit(model):
    """按位权计算 (8 与 4) 与 (非 2 与 1)，各路之间留出绝缘间隔"""
    for index in range(len(LANES)):
        x = LANES[index]
        draw_bit(model, x, BITS[index])
        for z in range(6, 12):
            lamp_floor(model, x, z)
    for side in (-1, 1):
        for column in range(3, 10):
            lamp_floor(model, column * side, 6)
        for row in range(2, 6):
            lamp_floor(model, 6 * side, row)
        for column in range(1, 7):
            lamp_floor(model, column * side, 2)
        model.put(6 * side, 1, 6, "sapphirelogic:and_gate[facing=north,powered=false]")
    model.put(3, 1, 9, "sapphirelogic:not_gate[facing=north,powered=true]")
    model.put(0, 0, 2, TRIM)
    model.put(0, 1, 2, "sapphirelogic:and_gate[facing=north,powered=false]")
    for z in range(-4, 2):
        lamp_floor(model, 0, z)
    for x in (-1, 1):
        model.put(x, 1, -4, LAMP)
    model.put(0, 1, -5, LAMP)
    model.put(0, 2, -4, LAMP)


def tide_gate():
    """中央岛采用十字动线，南侧解题，东西两侧通向两座分馆"""
    model = island("tide_gate", 21, 18, 12)
    for side in (-1, 1):
        for z in (-10, 9):
            post(model, 15 * side, z, 7)
        for z in (-3, 3):
            beacon(model, 19 * side, z)
        for z in (4, 13, 17):
            beacon(model, 11 * side, z)
        model.box((side * 12, 0, 4), (side * 12, 0, 16), COPPER)
        for row in range(-3, 4):
            for col in range(10, 22):
                tile = RIM
                if abs(row) == 3:
                    tile = GOLD
                model.put(col * side, 0, row, tile)
        for x in range(5, 16):
            model.put(side * x, 0, -13, TRIM)
            model.put(side * x, 0, -14, TEAL)
        crystal(model, 18 * side, 5, -4, 1, 4)
    draw_ring(model)
    circuit(model)
    # 日常物资放在环座背面，正面两个空柜中只有右边接收解谜回信
    cabinet(model, GATE, BRICK, COPPER, GREEN)
    x, y, z = FINALE.point
    for offset in (-x, x):
        alcove(model, (offset, y, z), "south", BRICK, COPPER, GREEN)
    return model
