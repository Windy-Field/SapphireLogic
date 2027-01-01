"""按旧版可用的方块和物品选择相近的建筑材料，不改变机械或蓝晶电路的编号"""

COMMON = {
    "iron_chain": "chain",
    "waxed_copper_chain": "chain",
    "waxed_copper_bars": "iron_bars",
    "waxed_lightning_rod": "lightning_rod",
    "firefly_bush": "fern",
    "copper_nugget": "iron_nugget",
    "copper_torch": "torch",
    "copper_lantern": "lantern",
    "copper_golem_statue": "cut_copper"
}
BEFORE_TRIALS = {
    "chiseled_tuff": "chiseled_deepslate",
    "chiseled_tuff_bricks": "chiseled_stone_bricks",
    "tuff_bricks": "stone_bricks",
    "tuff_brick_slab": "stone_brick_slab",
    "tuff_brick_stairs": "stone_brick_stairs",
    "polished_tuff": "polished_andesite",
    "polished_tuff_slab": "polished_andesite_slab",
    "polished_tuff_stairs": "polished_andesite_stairs",
    "waxed_copper_bulb": "redstone_lamp",
    "short_grass": "grass"
}
BEFORE_CHERRY = {
    "cherry_leaves": "flowering_azalea_leaves",
    "cherry_log": "birch_log",
    "stripped_cherry_log": "stripped_birch_log",
    "cherry_slab": "birch_slab",
    "pink_petals": "allium",
    "brush": "shears"
}
BEFORE_MANGROVES = {
    "mangrove_roots": "oak_leaves",
    "mangrove_wood": "dark_oak_wood",
    "pearlescent_froglight": "sea_lantern",
    "ochre_froglight": "shroomlight",
    "packed_mud": "brown_terracotta",
    "mud_bricks": "polished_deepslate",
    "echo_shard": "amethyst_shard"
}


def replacements(target):
    """相同材料在结构模板、战利品表、说明和游戏函数中使用同一个替代项"""
    names = dict(COMMON)
    for age in ("", "exposed_", "weathered_", "oxidized_"):
        names["waxed_" + age + "copper_chest"] = "chest"
        names["waxed_" + age + "copper_lantern"] = "lantern"
        if target.java17:
            metal = "waxed_" + age + "cut_copper"
            names["waxed_" + age + "chiseled_copper"] = metal
            names["waxed_" + age + "copper_grate"] = metal
    if target.java17:
        names.update(BEFORE_TRIALS)
    if target.classic:
        names.update(BEFORE_CHERRY)
    if target.caves:
        names.update(BEFORE_MANGROVES)
    names["patch_firefly_bush_near_water"] = "patch_sugar_cane"
    names["patch_grass_meadow"] = "patch_grass_plain"
    result = {}
    for original, replacement in names.items():
        result["minecraft:" + original] = "minecraft:" + replacement
    return result


def state(name, properties, materials):
    """只保留旧版同一种形状支持的状态，箱子的朝向、开合以及蓝晶线路照旧"""
    block = materials.get(name, name)
    props = dict(properties)
    if block != name:
        if block == "minecraft:redstone_lamp":
            props = {"lit": props.get("lit", "false")}
        elif block.endswith(("_cut_copper", "_leaves", "allium", "fern", "_terracotta", "_lantern", "shroomlight")):
            props.clear()
        elif block == "minecraft:lightning_rod":
            props.pop("powered_by", None)
    result = {"Name": block}
    if props:
        result["Properties"] = props
    return result
