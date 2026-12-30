"""只识别固定村庄里 1.10 原有的双层回程台，避开玩家自建的传送点"""
from buildings.sanctum import CLOCK, COPPER, TORCH

OLD_FLOOR = 2


def deck(east, south):
    """原来的铜角和两圈石阶都要对上，缺少一格就保留玩家的布局"""
    radius = max(abs(east), abs(south))
    if radius == 0:
        return "minecraft:amethyst_block"
    if radius == 1:
        if east == 0 or south == 0:
            return "minecraft:polished_deepslate"
        return "minecraft:" + COPPER
    if abs(east) == 2 and abs(south) == 2:
        return "minecraft:chiseled_deepslate"
    if east == 0 or south == 0:
        return "minecraft:stone_brick_stairs[half=bottom]"
    return "minecraft:deepslate_brick_stairs[half=bottom]"


def fixtures(east, south):
    """旧版原装振荡器朝东且处于停机状态，玩家改过的档位不重置"""
    if east == -1 and south == 0:
        return CLOCK + "[facing=east,rate=4,running=false]"
    if abs(east) == 1 and abs(south) == 1:
        return TORCH
    if abs(east) == 2 and abs(south) == 2:
        return "minecraft:small_amethyst_bud[facing=up]"
    return "minecraft:air"


def guard(offset, point, normal):
    """原来有祭坛的位置要逐块匹配，其余位置继续执行空地保护"""
    east, height, south = offset
    if max(abs(east), abs(south)) > 2:
        return normal
    if height == OLD_FLOOR:
        expected = deck(east, south)
    elif height == OLD_FLOOR + 1:
        expected = fixtures(east, south)
    else:
        return normal
    x, y, z = point
    return f"execute unless block {x} {y} {z} {expected} run return fail"
