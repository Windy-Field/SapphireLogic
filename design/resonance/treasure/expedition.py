"""小岛、栈桥和演算庭分别使用独立补给表，整合包可以按地点追加物品"""
from treasure.pools import Chest, item, special
from treasure.rewards import DUNGEON, PYRAMID, PATINA, WEATHERED, VERDIGRIS

VAULT_TABLE = "minecraft:chests/end_city_treasure"


def supplies(name, title, english, point, goods, facing="south"):
    """补给箱只保底少量旅行用品"""
    box = Chest(name, title, english, WEATHERED, facing, point)
    box.required = goods
    box.vanilla_table = DUNGEON
    box.tags = ["ingots/copper", "foods/bread"]
    return box


def vault():
    """最深的检修夹层保留高阶装备、振荡器和一张专属纸带"""
    box = Chest("tide_court", "零号寄存匣", "Register Zero", VERDIGRIS, "north", (0, -2, -42))
    note = special("echo_shard", "zero", ("零号校时片", "Calibration Shard 0"), [
        ("日出时归零，月升时再读一遍", "Reset at sunrise and read it again at moonrise")
    ])
    box.required = [
        note, item("sapphirelogic:sapphire", 8, 13), item("sapphirelogic:amethyst_oscillator"),
        item("enchanted_golden_apple"), item("diamond", 2, 4)
    ]
    box.vanilla_table = VAULT_TABLE
    box.tags = ["gems/diamond", "gems/sapphire", "ingots/netherite"]
    box.track = "11010001"
    return box


def gate_cache():
    """断环的普通仓箱与解谜回信箱分开，仍需解谜才能领取回信"""
    box = Chest("tide_gate", "校时员的木箱", "Timekeeper", PATINA, "north", (0, 1, -9))
    clue = special("paper", "log", ("交接簿", "Shift Log"), [
        ("大算盘正中留了一条检修通道", "A service tunnel runs through the abacus"),
        ("从背面找那块会响的踏板", "Look behind it for a plate that chimes")
    ])
    box.required = [clue, item("amethyst_shard", 2, 3)]
    box.vanilla_table = PYRAMID
    box.tags = ["gems/amethyst", "wires/copper"]
    return box


WATERWORKS = supplies("waterworks", "水工坊工具箱", "Waterworks Kit", (1, 2, -4),
                      [item("sapphirelogic_resonance:sapphire_cell"), item("wheat", 8, 12),
                       item("coal", 2, 4), item("amethyst_shard", 4, 8), item("glass_pane", 2, 4)])
WORKSHOP = supplies("mill_annex", "磨坊备料箱", "Mill Annex", (23, 68, -18),
                    [item("wheat", 8, 12), item("honeycomb", 1, 3)])
COTTAGES = [
    supplies("net_house", "渔家的鱼篓", "Net House", (14, 68, 24),
             [item("cod", 2, 4), item("fishing_rod")]),
    supplies("grain_house", "留种箱", "Seed Chest", (30, 68, 24),
             [item("wheat_seeds", 8, 12), item("beetroot_seeds", 3, 5), item("bone_meal", 2, 5)]),
    supplies("dye_house", "染坊布箱", "Dye House", (46, 68, 24),
             [item("string", 3, 6), item("blue_dye", 1, 3), item("shears")])
]
OUTCROP = supplies("outcrop", "露岩采样箱", "Outcrop", (0, 0, 2), [item("amethyst_shard")])
NEEDLE = supplies("needle", "浮晶补给箱", "Needle", (0, 0, 2), [item("bread", 1, 2)])
WILLOW = supplies("willow", "树根下的行囊", "Willow", (0, 1, 1), [item("glow_berries", 2, 4)])
DOCK = supplies("sky_dock", "缆工的工具箱", "Mooring Kit", (0, 3, -4),
                [item("lead"), item("string", 2, 5), item("torch", 2, 4)])
PRISM = supplies("prism_arch", "悬晶样本匣", "Prism Samples", (0, 0, -5),
                 [item("amethyst_shard", 1, 3), item("light_blue_stained_glass", 2, 4)])
GATE = gate_cache()
VAULT = vault()
BRIDGES = {
    "south_bridge": supplies("south_bridge", "南桥行囊", "South Bridge", (0, -1, 6), [item("torch", 2, 5)]),
    "east_bridge": supplies("east_bridge", "东桥行囊", "East Bridge", (3, -1, 0), [item("carrot", 2, 4)]),
    "west_bridge": supplies("west_bridge", "西桥行囊", "West Bridge", (4, -1, 0), [item("paper", 2, 4)])
}
SKY = [OUTCROP, NEEDLE, WILLOW, DOCK, PRISM, GATE, VAULT]
SKY.extend(BRIDGES.values())
