"""主世界共鸣遗迹的线索和整合包补给"""
from treasure.pools import Chest, item, journal
from treasure.rewards import DUNGEON, WEATHERED


def reliquary():
    """每处遗迹必出一枚碎片，门芯和振荡器都要由玩家制作"""
    chest = Chest("resonance_sanctum", "守坛人的铜匣", "Keeper's Cache", WEATHERED, "west", (4, 1, -5))
    note = journal("sanctum", ("缺失的第四拍", "The Missing Beat"), "守坛人 / Altar Keeper", [
        (
            "四盏蓝火还亮着，石柱却不再回应\n\n最后一块门芯碎了。我把能用的那一片藏在匣子里\n\n将新门芯嵌入中央的凹槽，把紫晶振荡器放在它旁边的磨制深板岩上",
            "The four blue flames still burn, but the pillars are silent\n\n"
            "I saved a fragment of the broken core in the chest\n\n"
            "Fit a new core in the center. Set an oscillator beside it on polished deepslate"
        ),
        (
            "共鸣门芯\n\n蓝宝石　紫晶　蓝宝石\n触　点　碎片　触　点\n蓝宝石　紫晶　蓝宝石\n\n紫晶用紫水晶碎片，触点用蓝晶触点，中央放门芯碎片",
            "Resonance Core\n\nS   A   S\nC   F   C\nS   A   S\n\nS  Sapphire\nA  Amethyst Shard\n"
            "C  Sapphire Contact\nF  Core Fragment"
        ),
        (
            "紫晶振荡器\n\n　　紫水晶碎片\n铜丝　蓝晶粉　铜丝\n石头　石头　石头\n\n用精铜丝，在工作台上摆好",
            "Amethyst Oscillator\n\n     A\nW   D   W\nS   S   S\n\nA  Amethyst Shard\n"
            "W  Fine Copper Wire\nD  Sapphire Dust\nS  Stone\n\nUse a crafting table"
        ),
        (
            "站上共鸣门芯，听完四次共鸣\n\n离开中央，光便会散去\n\n回程时，在石桥西边找同样的四根柱子",
            "Stand on the core for four pulses\n\nStep off and the light fades\n\n"
            "To get back, find the four pillars west of the stone bridge"
        )
    ])
    chest.required = [item("sapphirelogic_resonance:core_fragment"), note, item("amethyst_shard", 1, 2), item("copper_ingot", 1, 3)]
    chest.vanilla_table = DUNGEON
    chest.tags = ["gems/amethyst", "wires/copper", "dusts/sapphire"]
    return chest


RELIQUARY = reliquary()
