"""独立数据包没有 Java 选址器，用原版拼图的四角条件筛掉陡坡和深水"""
from worldgen.relief import BANK_Y, SEA_LEVEL, combine, gradient

DEPTH = 7
HEADROOM = 9
COVER = "rooted_dirt"


def configure(pack):
    """单独预览时用密度函数计算地表和模板底部的高差"""
    y = gradient("y", -64, 320, -64, 320)
    distance = combine("sub", "sapphirelogic:vale/surface", y)
    pack.json("worldgen/density_function/vale/site_depth", distance)


def corners(density, minimum, maximum):
    """要求模板底面的四个角全部在指定区间内"""
    return {
        "density_function": "sapphirelogic:vale/" + density,
        "acceptable_density": [minimum, maximum],
        "corners": "bottom",
        "required_corners": 4
    }


def constrain(element, plot, minimum_y):
    """用原版高度限制保护入口、河岸和桥墩，数值以模板底面为基准"""
    rules = plot.rules
    layer = rules["layer"]
    tests = [corners("radius", plot.clearance, 60000000)]
    if layer == "land":
        drop = plot.base - minimum_y
        difference = min(DEPTH - 1, rules["relief"])
        tests.append(corners("site_depth", drop - difference, drop + difference + 1))
        tests.append(corners("surface", SEA_LEVEL, rules["maximum"] + 1))
        element["override_liquid_settings"] = "ignore_waterlogging"
    if layer == "water":
        tests.append(corners("surface", rules["minimum"] + 1, rules["maximum"] + 1))
    element["corner_constraint"] = tests


def river_earth(site):
    """普通拼图只能按一个高度放整村，预留房前净空并在街道下填实土层"""
    lower, upper = site.bounds()
    for x in range(lower[0], upper[0] + 1):
        for z in range(lower[2], upper[2] + 1):
            # 只填模板没有指定的格子，磨坊池底、农田和桥洞原样保留
            for y in range(BANK_Y - DEPTH, BANK_Y + HEADROOM + 1):
                if (x, y, z) in site.blocks:
                    continue
                state = "air"
                if y == BANK_Y:
                    state = "grass_block"
                elif y == BANK_Y - 1:
                    state = COVER
                elif y < BANK_Y - 3:
                    state = "stone"
                elif y < BANK_Y:
                    state = "dirt"
                site.put(x, y, z, state)
