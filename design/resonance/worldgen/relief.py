"""以河岸为出生点，向外过渡到台地、山脊与海湾"""
SEA_LEVEL = 64
BANK_Y = 67
VALLEY_RADIUS = 34
ZONE_RADIUS = 45
WORLD_ID = "sapphirelogic:resonance"


def gradient(axis, start, end, first, last):
    """坐标在两端之间均匀变化，超出范围后保持端点的值"""
    return {
        "type": "minecraft:gradient", "axis": axis,
        "from_coordinate": start, "to_coordinate": end,
        "from_value": first, "to_value": last
    }


def combine(operation, left, right):
    """用两个数值或地形函数拼成原版密度运算"""
    return {"type": "minecraft:" + operation, "left": left, "right": right}


def plus(left, right):
    """叠加两层地形"""
    return combine("add", left, right)


def scale(field, factor):
    """缩放高差或气候值"""
    return combine("mul", field, factor)


def limit(field, low, high):
    """限制地形的范围，避免山峰碰到高空遗迹"""
    return {"type": "minecraft:clamp", "min": low, "max": high, "input": field}


def absolute(field):
    """取到河道中心或山脊的距离"""
    return {"type": "minecraft:abs", "input": field}


def fade(distance, start, end):
    """从开始半径到结束半径，混合比例逐渐变为一"""
    offset = plus(distance, -start)
    return limit(scale(offset, 1.0 / (end - start)), 0.0, 1.0)


def blend(first, last, amount):
    """按比例混合两个高度，避免不同地区的交界出现直墙"""
    return {"type": "minecraft:lerp", "alpha": amount, "first": first, "second": last}


def field(pack, name, value):
    """给重复使用的地形函数命名，让同一列的计算结果可以复用"""
    path = "vale/" + name
    pack.json("worldgen/density_function/" + path, {"type": "minecraft:cache", "input": value})
    return "sapphirelogic:" + path


def noise(pack, name, octave, layers):
    """创建受世界种子影响的水平噪声，层数越多，地表细节越细"""
    pack.json("worldgen/noise/vale/" + name, {
        "base_octave": octave, "base_amplitude": 0.94, "octave_count": layers
    })
    value = {"type": "minecraft:noise", "noise": "sapphirelogic:vale/" + name,
             "xz_scale": 1.0, "y_scale": 0.0}
    return field(pack, name, value)


def river_valley(pack, distance, detail, hills):
    """水车和桥落在平缓河岸上，往上下游走，河流会随种子弯曲"""
    bend = scale(hills, 16.0)
    channel = plus(gradient("x", -128, 128, -128, 128), scale(bend, fade(distance, 22, 65)))
    channel = plus(channel, scale(detail, fade(distance, 14, 30)))
    bank = limit(plus(absolute(channel), SEA_LEVEL - 6), SEA_LEVEL - 6, BANK_Y)

    # 河岸两侧留出生物可散步的草坡，在谷外升起分层石壁
    outside = fade(distance, VALLEY_RADIUS, 83)
    slope = limit(plus(absolute(channel), -11), 0, 40)
    ridge = plus(0.52, plus(scale(hills, 0.7), scale(detail, 0.16)))
    rise = scale(combine("mul", slope, limit(ridge, 0.16, 1.15)), 1.1)
    highland = plus(rise, scale(detail, 3.2))
    steps = {"type": "minecraft:floor", "input": highland, "multiple": 4}
    tiers = blend(highland, steps, 0.52)
    return field(pack, "valley", plus(bank, combine("mul", outside, tiers)))


def farm_bank():
    """田庄范围内保持平坦，街道外围用渐变接回自然山坡"""
    east = gradient("x", -128, 128, -128, 128)
    south = gradient("z", -128, 128, -128, 128)
    width = scale(absolute(plus(east, -30)), 1 / 22)
    depth = scale(absolute(plus(south, -34)), 1 / 13)
    edge = combine("max", width, depth)
    return plus(1.0, scale(fade(edge, 1.0, 1.34), -1.0))


def wilderness(pack, hills, detail):
    """大陆度划分海陆，紧密的山脊抬升为多级石台"""
    shelf = noise(pack, "shelf", -8, 3)
    spine = noise(pack, "spine", -6, 3)
    crags = limit(plus(scale(absolute(spine), -3.2), 1.0), 0.0, 1.0)
    # 陡崖从山腰开始抬升，给湖岸和坡地留出连续的浅坡
    land = plus(70.0, plus(scale(shelf, 25), scale(hills, 8)))
    high = fade(land, 75.0, 86.0)
    cliffs = scale(combine("mul", crags, high), 24.0)
    cliffs = {"type": "minecraft:floor", "input": cliffs, "multiple": 3}
    hillsides = plus(land, plus(scale(detail, 1.8), cliffs))
    return field(pack, "wild", limit(hillsides, 36, 112))


def build_relief(pack):
    """建立谐振界专用的高度、地下深度、海岸和气候采样规则"""
    center = {"type": "minecraft:distance_to_point", "point": [0, 0, 0], "metric": "euclidean"}
    distance = field(pack, "radius", {"type": "minecraft:slice", "axis": "y", "coordinate": 0, "input": center})
    hills = noise(pack, "hills", -6, 3)
    detail = noise(pack, "detail", -4, 3)
    valley = river_valley(pack, distance, detail, hills)
    wild = wilderness(pack, hills, detail)
    surface = blend(valley, wild, fade(distance, 82, 148))
    terrace = field(pack, "farm", farm_bank())
    surface = blend(surface, BANK_Y, terrace)
    surface = field(pack, "surface", plus(surface, 0.5))

    # 正值代表实心岩石，负值留给水和空气。建筑附近由原版补齐地基
    y = gradient("y", -64, 320, -64, 320)
    depth = combine("sub", surface, y)
    solid = limit(scale(depth, 0.23), -1.0, 1.0)
    temperature = noise(pack, "warmth", -7, 3)
    humidity = noise(pack, "rain", -7, 3)
    basin = limit(plus(ZONE_RADIUS, scale(distance, -1.0)), 0.0, 1.0)
    basin = combine("max", basin, terrace)
    coast = limit(scale(plus(surface, -64), 0.04), -1.0, 1.0)
    router = {
        "temperature": temperature, "vegetation": humidity,
        "continents": coast, "erosion": 0.0, "ridges": basin,
        "depth": limit(scale(plus(depth, -19), 0.05), 0.0, 1.0),
        "chunk_surface_level": surface,
        "final_density": plus(solid, {"type": "minecraft:beardifier"})
    }
    settings = {
        "noise": {"min_y": -64, "height": 384},
        "default_fluid": "minecraft:water", "sea_level": SEA_LEVEL,
        "material_rule": WORLD_ID, "noise_router": router, "spawn_target": [],
        "legacy_random_source": False, "disable_mob_generation": False
    }
    pack.json("worldgen/noise_settings/resonance", settings)
    build_materials(pack)


def block(name):
    """返回生成岩层时使用的原版方块"""
    return {"type": "minecraft:block", "result_state": "minecraft:" + name}


def when(condition, rule):
    """满足海拔、群系或表面条件时采用指定的材料"""
    return {"type": "minecraft:condition", "if_true": condition, "then_run": rule}


def above(height):
    """只选择不低于给定海拔的方块"""
    return {"type": "minecraft:y_above", "anchor": {"absolute": height},
            "add_stone_depth": False, "surface_depth_multiplier": 0}


def build_materials(pack):
    """河床铺砾石和方解石，山壁露出浅色条带，深层保留原版基岩与深板岩"""
    band = {"type": "minecraft:noise_threshold", "noise": "minecraft:calcite",
            "min_threshold": -0.09, "max_threshold": 0.09}
    rock = {"type": "minecraft:sequence", "sequence": [when(band, block("calcite")), block("tuff")]}
    lake = {"type": "minecraft:biome", "biome_is": "sapphirelogic:mirror_shoals"}
    ridge = {"type": "minecraft:biome", "biome_is": "sapphirelogic:chime_ridges"}
    top = {"type": "minecraft:sequence", "sequence": [
        when(above(SEA_LEVEL), block("grass_block")),
        when(lake, block("sand")),
        when(band, block("calcite")), block("gravel")
    ]}
    mountain = {"type": "minecraft:biome", "biome_is": "sapphirelogic:shattered_spires"}
    ground = {"type": "minecraft:sequence", "sequence": [
        when("minecraft:on_floor", top),
        when(mountain, rock),
        when(ridge, when("minecraft:under_floor", block("calcite"))),
        when(lake, when("minecraft:under_floor", block("sandstone"))),
        when("minecraft:under_floor", block("dirt")),
        when(above(73), rock)
    ]}
    pack.json("worldgen/material_rule/resonance", {
        "type": "minecraft:sequence", "sequence": [
            "minecraft:bedrock_floor", when(above(39), ground),
            "minecraft:overworld/underground", block("stone")
        ]
    })
