"""调整箱子的位置、保底道具、纸带和随机物品时，只需修改对应的函数"""
from treasure.pools import Chest, compass, item, journal, special

# 每箱只引用一张原版随机表，剧情物品与整合包扩展另外计算
DUNGEON = "minecraft:chests/simple_dungeon"
PYRAMID = "minecraft:chests/desert_pyramid"
BRIDGE_TITLE = "桥下暗箱"

FRESH = "waxed_copper_chest"
PATINA = "waxed_exposed_copper_chest"
WEATHERED = "waxed_weathered_copper_chest"
VERDIGRIS = "waxed_oxidized_copper_chest"


def mill():
    """磨坊二楼。工具和食物可直接使用，铜锭能引导铜背甲虫"""
    chest = Chest("mill", "磨坊交班箱", "Mill", FRESH, "west", (18, 73, -18))
    note = special("paper", "mill", ("磨坊主的交班条", "Miller's Note"), [
        ("面包出炉了", "The bread is ready"),
        ("桥下有苇尾獭，带条生鱼去看看", "Take a raw fish to the reed otters under the bridge")
    ])
    chest.required = [note, item("bread", 2, 4), item("copper_ingot", 1, 3)]
    chest.vanilla_table = PYRAMID
    chest.tags = ["foods/bread", "ingots/copper", "flours", "flours/wheat"]
    chest.track = "10001000"
    return chest


def lodge():
    """鹿舍。给出引路用的紫水晶，附带一小份野外补给"""
    chest = Chest("lodge", "巡林人的行囊", "Ranger", "chest", "south", (-18, 68, -22))
    note = special("paper", "forest", ("林间拾记", "Forest Notes"), [
        ("紫水晶引鹿，铜锭引甲虫", "Offer amethyst to stags and copper ingots to beetles"),
        ("提灯引蛾，铃角羊见怪会摇铃", "Lanterns draw moths. Chime rams warn of monsters")
    ])
    chest.required = [note, item("amethyst_shard", 2, 4), item("lead")]
    chest.vanilla_table = DUNGEON
    chest.tags = ["strings", "leathers", "foods/berries", "ropes"]
    return chest


def tower():
    """巡灯箱内的普通灯笼可以照明或吸引灯绒蛾"""
    chest = Chest("tower", "巡灯箱", "Lamplighter", PATINA, "south", (18, 75, 16))
    clue = special("paper", "lamp", ("守灯人的字条", "Lamplighter's Warning"), [
        ("进洞潜行，别惊动鸣晶蝠", "Sneak in caves to avoid waking the chime bats"),
        ("听到钟声就退开，见到电火花要分散", "Back away at the bell. Spread out if you see sparks")
    ])
    chest.required = [clue, item("lantern")]
    chest.vanilla_table = DUNGEON
    chest.tags = ["dusts/glowstone", "dyes/blue", "gems/quartz"]
    return chest


def river():
    """桥拱下的隐蔽箱。回程指南针在同一维度内指向桥心"""
    chest = Chest("bridge", BRIDGE_TITLE, "Underbridge", VERDIGRIS, "east", (-5, 64, 10))

    letter = journal("bridge", ("桥下的信", "Under the Bridge"), "守灯人 / Lamplighter", [
        (
            "给晚归的人\n\n面包凉了，窗上的影子却没挪过半寸\n\n船在桥下，指南针留给你",
            "To the late traveler\n\nThe bread is cold, yet the shadow on the window hasn't "
            "moved\n\nThe boat is under the bridge. I left you the compass"
        ),
        (
            "在谐振界，指针一直朝着这座桥\n\n若看见云上的断环，替我数数还亮着几盏灯",
            "Here in the Resonance, the needle always points back to this bridge\n\n"
            "If you see a broken ring in the clouds, count the lights still burning for me"
        )
    ])
    chest.required = [letter, compass()]
    chest.vanilla_table = PYRAMID
    chest.tags = ["gems/amethyst", "gems/lapis", "drinks/honey"]
    return chest


def relay():
    """南闸及野外中继站都留有修复断线所需的蓝晶粉"""
    chest = Chest("relay", "南闸备件箱", "Relay", FRESH, "east", (-8, 1, 0))
    note = special("paper", "wire", ("断线报修单", "Broken Wire"), [
        ("沿白槽补上蓝晶粉", "Lay sapphire dust along the white channel"),
        ("合上两个开关，看末端的灯", "Flip both switches and check the light at the end")
    ])
    chest.required = [note, item("sapphirelogic:sapphire_dust", 2, 4)]
    chest.vanilla_table = DUNGEON
    chest.tags = ["wires/copper", "nuggets/copper", "plates/copper"]
    chest.track = "10101010"
    return chest


def archive():
    """西馆的笔记教玩家读光窗，不直接揭开四个字节的内容"""
    chest = Chest("archive", "记忆库 · 抄录匣", "Archive", VERDIGRIS, "east", (-11, 1, 0))
    record = journal("archive", ("读窗须知", "Reading the Windows"), "西馆抄录员 / Archivist", [
        (
            "从上往下读\n\n每行从左到右的位权\n128 64 32 16\n8 4 2 1\n\n只加亮窗对应的数",
            "Read from the top\n\nEach row has these weights, left to right\n128 64 32 16\n8 4 2 1\n"
            "\nAdd only the values of the lit windows"
        ),
        (
            "字母对照表\n\n69 是 E\n72 是 H\n76 是 L\n80 是 P\n\n按窗口的行序排列",
            "Letter key\n\n69 is E\n72 is H\n76 is L\n80 is P\n\nKeep the letters in the order of the rows"
        )
    ])
    chest.required = [record, item("paper", 3, 6)]
    chest.vanilla_table = PYRAMID
    chest.tags = ["papers", "feathers", "dyes/black"]
    chest.track = "01001000"
    return chest


def observatory():
    """东台奖励观测工具，说明两个开关的检验方法"""
    chest = Chest("observatory", "东台观测箱", "Observatory", PATINA, "west", (9, 1, -4))
    note = special("paper", "stars", ("校星记录", "Stargazer's Log"), [
        ("只有一路通电时，校验灯才亮", "The test lamp lights when exactly one input is on"),
        ("中央亮灯的数字之和就是站号", "Add the lit numbers in the center to find the station number")
    ])
    chest.required = [note, item("spyglass")]
    chest.vanilla_table = DUNGEON
    chest.tags = ["gems/quartz", "gems/amethyst", "gems/lapis"]
    chest.track = "01100110"
    return chest


def thirteenth():
    """世界共享的一次性终点奖励，只有中央断环的实际输出灯能触发"""
    chest = Chest("thirteenth", "第十三路 · 回信箱", "Tide Station", VERDIGRIS, "south", (3, 1, -4))
    ending = journal("ending", ("借来的一分钟", "A Borrowed Minute"), "十三号守站人 / Keeper 13", [
        (
            "我想让山谷多留一分钟白昼\n\n铜环断了，水还在流\n\n我却没等到第一颗星",
            "I wanted the valley to have one more minute of daylight\n\n"
            "The copper ring broke. Water kept flowing\n\nI never saw the first star"
        ),
        (
            "西馆那四个字节是我发的\n\n今天，控制台终于有了回音\n\n十三号线已接通\n\n谢谢你",
            "I sent those four bytes to the West Archive\n\nToday, at last, the console answered\n"
            "\nLine 13 is back\n\nThank you"
        )
    ])
    charm = special("echo_shard", "echo", ("余晖 · 十三号", "Afterglow · No. 13"), [
        ("断环的第一次回响", "The first echo of the broken ring")
    ])
    chest.required = [ending, charm, item("sapphirelogic:signal_bridge")]
    chest.vanilla_table = PYRAMID
    chest.tags = ["wires/copper", "gems/lapis", "gems/amethyst"]
    chest.track = "11011101"
    return chest


BRIDGE = river()
MILL = mill()
LODGE = lodge()
TOWER = tower()
VALLEY = [MILL, LODGE, TOWER, BRIDGE]
RELAY = relay()
ARCHIVE = archive()
OBSERVATORY = observatory()
FINALE = thirteenth()
STATIONS = [RELAY, ARCHIVE, OBSERVATORY, FINALE]
