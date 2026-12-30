"""共用的岛基、铜柱、悬晶和桥面"""
import math
import random

from buildings.approach import railings
from buildings.storage import pocket
from pipeline.structure import Structure
from treasure.expedition import BRIDGES

STONE = "deepslate_bricks"
DARK = "polished_blackstone"
BRICK = "deepslate_tiles"
BASALT = "polished_basalt"
LIGHT = "sea_lantern"
COPPER = "waxed_cut_copper"
GOLD = "waxed_exposed_cut_copper"
GREEN = "waxed_oxidized_cut_copper"
TEAL = "dark_prismarine"
TRIM = "smooth_quartz"
GLASS = "cyan_stained_glass"
RIM = "prismarine_bricks"
LAMP = "sapphirelogic:sapphire_lamp[lit=false]"
LEVER = "sapphirelogic:sapphire_lever[face=floor,facing=north,powered=false]"
DUST = "sapphirelogic:sapphire_dust"


def crystal(model, x, y, z, radius, length):
    """用不对称明暗面切出上下两个尖端，最亮的一面朝来路"""
    for rise in range(-length, length + 1):
        width = round(radius * (1 - abs(rise) / length))
        for east in range(-width, width + 1):
            for south in range(-width, width + 1):
                distance = abs(east) + abs(south)
                if distance > width:
                    continue
                block = "light_blue_stained_glass"
                if distance < width:
                    block = LIGHT
                elif east > 0:
                    block = "blue_terracotta"
                    if east == width and south == 0:
                        block = "blue_concrete"
                elif south < 0:
                    block = "cyan_concrete"
                elif east == 0:
                    block = "light_blue_stained_glass"
                    if abs(rise) < length // 2:
                        block = "light_blue_concrete"
                if width == 0:
                    block = LIGHT
                model.put(x + east, y + rise, z + south, block)


def island(name, width, depth, fall):
    """中央为平整石坪，外沿由砖砌台阶过渡到自然的倒锥形岩层"""
    model = Structure(name)
    randomizer = random.Random(name)
    rocks = [STONE, "deepslate", "tuff", "cobbled_deepslate", BASALT]
    for x in range(-width, width + 1):
        for z in range(-depth, depth + 1):
            distance = max(abs(x) / width, abs(z) / depth)
            corner = (abs(x) / width + abs(z) / depth) / 1.52
            distance = max(distance, corner)
            if distance > 1:
                continue
            bottom = -2 - round((fall - 3) * (1 - distance))
            bottom = bottom - randomizer.randint(0, 1)
            for y in range(bottom, -1):
                stone = randomizer.choice(rocks)
                if abs(x + z * 2) % 17 == 0 and y < -2:
                    stone = "amethyst_block"
                model.put(x, y, z, stone)
            model.put(x, -1, z, BRICK)
            paving = STONE
            if (x + z) % 5 == 0:
                paving = "polished_deepslate"
            if distance > 0.96:
                paving = COPPER
            elif distance > 0.88:
                paving = TEAL
            model.put(x, 0, z, paving)
    # 沿岩层断面生长的晶牙把岩盘与天空连接起来
    for side in (-1, 1):
        for depth_side in (-1, 1):
            x = side * round(width * 0.51)
            z = depth_side * round(depth * 0.62)
            tip = -fall + randomizer.randint(1, 3)
            model.pillar(x, z, tip, -3, TEAL)
            if tip < -4:
                model.put(x, tip, z, LIGHT)
                model.put(x, tip - 1, z, "amethyst_cluster[facing=down]")
    return model


def post(model, x, z, tall):
    """灰黑立柱配铜箍，发光的竖缝在远处也能标出建筑边界"""
    model.box((x - 1, 0, z - 1), (x + 1, 1, z + 1), DARK)
    for y in range(2, tall):
        surface = BASALT
        if y == 2 or y == tall - 1:
            surface = COPPER
        model.put(x, y, z, surface)
        for side in (-1, 1):
            model.put(x + side, y, z, surface)
            model.put(x, y, z + side, surface)
        if 3 <= y < tall - 1:
            model.put(x, y, z + 1, GLASS)
            if y % 3 == 0:
                model.put(x, y, z, LIGHT)
    model.box((x - 1, tall, z - 1), (x + 1, tall, z + 1), GREEN)
    model.put(x, tall + 1, z, LIGHT)
    model.put(x, tall + 2, z, "prismarine_brick_slab")


def beacon(model, x, z):
    """矮灯柱只放在路边，始终保留三格通道"""
    model.put(x, 1, z, "polished_blackstone_bricks")
    model.put(x, 2, z, LIGHT)
    model.put(x, 3, z, "waxed_cut_copper_slab")


def bridge(name, length, along_x):
    """桥梁用两条铜轨指路，桥腹的拱圈从侧面可以看见"""
    span = Structure(name)
    for step in range(length):
        for cross in range(-2, 3):
            x = cross
            z = step
            if along_x:
                x = step
                z = cross
            paving = "smooth_stone"
            if abs(cross) == 1:
                paving = TEAL
            if abs(cross) == 2:
                paving = COPPER
                span.put(x, 1, z, "polished_deepslate_wall")
                if step % 5 == 0:
                    beacon(span, x, z)
            if cross == 0 and step % 5 == 0:
                paving = LIGHT
            span.put(x, 0, z, paving)
            span.put(x, -1, z, BRICK)
            edge = min(step, length - 1 - step)
            if abs(cross) == 2 and edge < 5:
                span.pillar(x, z, edge - 6, -2, STONE)
    railings(span)
    # 补给藏在桥面中线下，东西桥的检修口相对断环左右对称
    chest = BRIDGES[name]
    x, y, z = chest.point
    pocket(span, chest, BRICK)
    facing = "north"
    if along_x:
        facing = "east"
        if name == "west_bridge":
            facing = "west"
    span.put(x, 0, z, f"dark_oak_trapdoor[half=top,facing={facing}]")
    return span


def circle(model, y, radius, block):
    """用半格误差保留圆周上的方块，圆心在地坪中心"""
    for x in range(-radius, radius + 1):
        for z in range(-radius, radius + 1):
            if abs(math.hypot(x, z) - radius) < 0.57:
                model.put(x, y, z, block)


def lamp_floor(model, x, z):
    """亮色底座让玩家看清独立的深蓝粉线"""
    model.put(x, 0, z, TRIM)
    model.put(x, 1, z, DUST)
