"""地面各站点的随身补给和守站人的笔记"""
from treasure.expedition import supplies
from treasure.pools import Chest, item, journal, special
from treasure.rewards import DUNGEON, PYRAMID, PATINA, WEATHERED, VERDIGRIS


def keeper():
    """钟楼用一次敲钟比喻执行一条指令，纸带是独立的乐谱样品"""
    chest = Chest("bell_tower", "校钟匣", "Timekeeper", VERDIGRIS, "south", (0, 5, -4))
    record = special("paper", "bell", ("停钟值守表", "Clock Duty Roster"), [
        ("一声一步，四声停机", "One step per chime. Stop after four"),
        ("重来时先关自动，再复位", "Turn off Auto before pressing Reset")
    ])
    chest.required = [record, item("amethyst_shard", 2, 4)]
    chest.vanilla_table = DUNGEON
    chest.tags = ["gems/amethyst", "nuggets/copper", "dusts/glowstone"]
    chest.track = "10001000"
    return chest


def weaver():
    """织工的记事簿记录六位指令，演算庭可以直接照书拨动拉杆"""
    chest = Chest("loom_house", "织工的针线箱", "Weaver", WEATHERED, "south", (3, 2, -4))
    notebook = journal("weaver", ("梭上的六个孔", "Six Holes"), "织工 / Weaver", [
        (
            "每行六孔\n\n前两孔选动作，后四孔写数\n打孔为 1，留白为 0\n\n动作表\n00 装入    01 加\n10 异或    11 减",
            "Six holes per row\n\nFirst 2 bits select an operation. Last 4 set a number\n"
            "Hole = 1, blank = 0\n\n00 Load   01 Add\n10 XOR    11 Subtract"
        ),
        (
            "交给守站人的样带\n\n00 0101\n01 0110\n10 0100\n11 0010\n\n照着样带拨动四排拉杆",
            "Sample for the keeper\n\n00 0101\n01 0110\n10 0100\n11 0010\n\n"
            "Copy this pattern to the four rows of levers"
        ),
        (
            "抬头找云上的大算盘\n\n登上两盏路灯间的看台，按中间的单步键",
            "Look up for a giant abacus in the clouds\n\nStand between the two lamps on the "
            "platform and press Step in the middle"
        )
    ])
    chest.required = [notebook, item("string", 3, 6), item("copper_ingot", 1, 3)]
    chest.vanilla_table = PYRAMID
    chest.tags = ["strings", "wires/copper", "plates/copper", "papers"]
    chest.track = "00001101"
    return chest


def ferryman():
    """闸上的蓝色标尺记录四盏灯的权值，傍晚可用小船离开"""
    chest = Chest("tide_weir", "观潮员的船箱", "Tidekeeper", PATINA, "south", (-15, 5, -1))
    slip = special("paper", "water", ("湖面的倒影", "Reflections"), [
        ("水尺从矮到高代表 1、2、4、8", "Read the water gauges from shortest to tallest as 1, 2, 4, 8"),
        ("把亮起的数相加就是站号", "Add the lit values to find the station number")
    ])
    chest.required = [slip, item("spruce_boat"), item("cooked_cod", 2, 4)]
    chest.vanilla_table = DUNGEON
    chest.tags = ["foods/seafood", "rods/wooden", "gems/quartz"]
    chest.track = "11011101"
    return chest


BELL = keeper()
LOOM = weaver()
WEIR = ferryman()
SHELTER = supplies("waystation", "驿站行囊", "Traveler's Satchel", (0, 2, -3),
                   [item("bread", 1, 3), item("paper", 2, 4), item("leather", 1, 2)])
LOOKOUT = supplies("wind_lookout", "哨兵的行装", "Lookout Kit", (1, 2, 0),
                   [item("feather", 1, 3), item("arrow", 3, 6)], "east")
SURVEY = [BELL, LOOM, WEIR, SHELTER, LOOKOUT]
