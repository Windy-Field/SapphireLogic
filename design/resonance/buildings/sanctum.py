"""共鸣祭坛的形制。主世界只剩下待修复的石坛，回声谷保留着一座小型祭坛"""
import random

from buildings.timber import stair
from pipeline.structure import Structure

TORCH = "sapphirelogic:sapphire_torch[facing=up,lit=true]"
CLOCK = "sapphirelogic:amethyst_oscillator"
CORE = "sapphirelogic_resonance:resonance_core"
COPPER = "waxed_weathered_cut_copper"
TEAL = "waxed_oxidized_cut_copper"
BRONZE = "waxed_exposed_cut_copper"
STONE = "polished_tuff"
CARVED = "chiseled_tuff_bricks"
DARK = "polished_deepslate"
TRIM = "deepslate_tiles"
SIDES = (-1, 1)
DIRECTIONS = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
INWARD = {"north": "south", "south": "north", "east": "west", "west": "east"}
LARGE = 5
SMALL = 3
PIT = -2


def heart(site, floor, restored):
    """底座的四边都能放振荡器。预装的回程台朝东，主世界四边全部留空"""
    # 主世界留出一格深的安装槽，槽底的紫水晶提示这里曾经嵌过晶体
    if restored:
        site.put(0, floor, 0, CORE)
    else:
        site.put(0, floor, 0, "air")
        site.put(0, floor - 1, 0, "amethyst_block")
    site.pillar(0, 0, floor + 1, floor + 3, "air")
    for side in SIDES:
        for x, z in ((side, 0), (0, side)):
            site.put(x, floor, z, DARK)
            site.put(x, floor + 1, z, "air")
        for across in SIDES:
            site.put(side, floor, across, COPPER)
            site.put(side, floor + 1, across, TORCH)
    if restored:
        site.put(-1, floor + 1, 0, CLOCK + "[facing=east]")


def stairway(site, radius, height, middle, surround):
    """四条宽三格的石阶逐级朝外升高，低的一半必须朝中心"""
    for facing, (dx, dz) in DIRECTIONS.items():
        for lane in range(-1, 2):
            material = surround
            if lane == 0:
                material = middle
            x = dx * radius + dz * lane
            z = dz * radius + dx * lane
            site.put(x, height, z, stair(material, facing))


def lens(site, x, y, z):
    """海晶灯藏在浅蓝晶面下，四根石柱的光束从晶面中心发出"""
    site.put(x, y, z, "sea_lantern")
    site.put(x, y + 1, z, "light_blue_stained_glass")
    site.put(x, y + 2, z, "large_amethyst_bud[facing=up]")


def village_altar():
    """七格见方的回程台比小路低一格，正面与左右都能走下石阶"""
    site = Structure("return_altar")
    site.box((-2, 0, -2), (2, 0, 2), TRIM)
    site.box((-2, 1, -2), (2, 3, 2), "air")
    stairway(site, 2, 1, "stone_brick", "tuff_brick")
    for side in SIDES:
        for across in SIDES:
            x = side * SMALL
            z = across * SMALL
            site.box((min(x, 2 * side), 1, min(z, 2 * across)),
                     (max(x, 2 * side), 1, max(z, 2 * across)), STONE)
            site.put(2 * side, 1, 2 * across, COPPER)
            site.put(x, 2, z, CARVED)
            site.put(x, 3, z, "polished_basalt[axis=y]")
            site.put(x, 4, z, "chiseled_stone_bricks")
            east_face = "east"
            south_face = "south"
            if side < 0:
                east_face = "west"
            if across < 0:
                south_face = "north"
            site.put(2 * side, 2, z, stair("polished_tuff", east_face))
            site.put(x, 2, 2 * across, stair("polished_tuff", south_face))
            site.put(2 * side, 4, z, stair(TEAL, east_face, True))
            site.put(x, 4, 2 * across, stair(TEAL, south_face, True))
            lens(site, x, 5, z)
    heart(site, 0, True)
    return site


def sunken_court(site):
    """两层嵌石围住凹下去的祭坛，四条浅色石带从台阶延伸到荒草中"""
    for x in range(-7, 8):
        for z in range(-7, 8):
            radius = max(abs(x), abs(z))
            distance = abs(x) + abs(z)
            if distance > 11:
                continue
            height = 0
            material = "tuff_bricks"
            if radius <= 2:
                height = PIT
                material = TRIM
            elif radius == 3:
                height = PIT + 1
                material = "deepslate_bricks"
            elif radius == 4:
                material = STONE
            elif radius == 7 or distance == 11:
                material = "cracked_stone_bricks"
            if radius >= 5 and min(abs(x), abs(z)) == 0:
                material = "smooth_basalt"
            site.pillar(x, z, PIT - 1, height - 1, "tuff")
            site.put(x, height, z, material)
            if height < 0:
                site.pillar(x, z, height + 1, 0, "air")
    stairway(site, 3, PIT + 1, "polished_andesite", "deepslate_brick")
    stairway(site, 4, 0, "stone_brick", "tuff_brick")
    for side in SIDES:
        for across in SIDES:
            site.put(2 * side, PIT, 2 * across, "chiseled_deepslate")
            site.put(3 * side, PIT + 1, 3 * across, BRONZE)
            for x, z in ((2 * side, 3 * across), (3 * side, 2 * across)):
                site.put(x, PIT + 1, z, TEAL)
            for x, z in ((3 * side, 4 * across), (4 * side, 3 * across)):
                site.put(x, 0, z, "chiseled_stone_bricks")
            for x, z in ((side, 5 * across), (5 * side, across)):
                site.put(x, 0, z, COPPER)
    heart(site, PIT, False)


def obelisk(site, x, z):
    """宽石基、竖槽柱身和外挑的铜檐依次承托柱顶的蓝晶"""
    site.box((x - 1, -2, z - 1), (x + 1, 0, z + 1), "tuff_bricks")
    site.box((x - 1, 1, z - 1), (x + 1, 1, z + 1), "chiseled_deepslate")
    site.pillar(x, z, 2, 6, CARVED)
    site.put(x, 7, z, BRONZE)
    for face, (dx, dz) in DIRECTIONS.items():
        east = x + dx
        south = z + dz
        site.put(east, 1, south, "polished_tuff")
        site.put(east, 2, south, "chiseled_tuff")
        site.put(east, 3, south, "polished_basalt[axis=y]")
        site.put(east, 4, south, "polished_basalt[axis=y]")
        site.put(east, 5, south, CARVED)
        site.put(east, 6, south, stair("deepslate_tile", INWARD[face], True))
        site.put(east, 7, south, stair(TEAL, INWARD[face]))
        site.put(east, 8, south, "cyan_stained_glass_pane[" + INWARD[face] + "=true]")
        # 斜切的柱脚向地面收边，内侧的石梁留下昔日穹顶的拱肩
        if dx * x + dz * z > 0:
            site.put(x + 2 * dx, 1, z + 2 * dz, stair("mossy_stone_brick", INWARD[face]))
        else:
            site.put(x + 2 * dx, 5, z + 2 * dz, stair("polished_tuff", INWARD[face], True))
            site.put(x + 2 * dx, 6, z + 2 * dz, COPPER + "_slab")
    for side in SIDES:
        for across in SIDES:
            east = x + side
            south = z + across
            site.put(east, 2, south, COPPER + "_slab")
            site.put(east, 5, south, "chiseled_stone_bricks")
            # 四个朝向祭坛的内角需要让出斜射光束的路径
            if side * x < 0 and across * z < 0:
                site.put(east, 6, south, "tuff_brick_slab")
            else:
                site.put(east, 6, south, "tuff_bricks")
                site.put(east, 7, south, BRONZE + "_slab")
    lens(site, x, 8, z)


def weather(site, seed):
    """风化只影响外侧铺石和倒塌的围墙，不能破坏台基、台阶和柱角"""
    generator = random.Random(seed)
    stones = ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "tuff_bricks"]
    for point, block in site.blocks.items():
        x, y, z = point
        if y == 0 and block == "tuff_bricks" and max(abs(x), abs(z)) >= 5:
            if generator.random() < 0.45:
                site.put(x, y, z, generator.choice(stones))
    for dx, dz in DIRECTIONS.values():
        site.put(dx * 8, 0, dz * 8, "gravel")
        for side in SIDES:
            for lane in range(2, 6):
                x = dx * 7 + dz * side * lane
                z = dz * 7 + dx * side * lane
                site.put(x, -1, z, "tuff")
                site.put(x, 0, z, generator.choice(stones))
                if lane == 2:
                    site.put(x, 1, z, CARVED)
                    site.put(x, 2, z, "lantern")
                elif generator.random() < 0.64:
                    site.put(x, 1, z, generator.choice(stones))
                    if generator.random() < 0.55:
                        site.put(x, 2, z, "mossy_stone_brick_slab")
                else:
                    site.put(x, 1, z, "moss_carpet")
            for lane in range(1, 5):
                x = dx * 8 + dz * side * lane
                z = dz * 8 + dx * side * lane
                if generator.random() < 0.58:
                    site.put(x, 0, z, generator.choice(("moss_block", "gravel", "coarse_dirt", "rooted_dirt")))


def ruin(name, seed):
    """主世界露天遗迹，整座建筑不会生成振荡器"""
    site = Structure(name)
    sunken_court(site)
    for side in SIDES:
        for across in SIDES:
            obelisk(site, side * LARGE, across * LARGE)
    weather(site, seed)
    return site
