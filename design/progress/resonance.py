"""谐振界的旅行、工程和三场守卫挑战，只随组合版加载"""
from progress.tree import NAMESPACE, Tree, operation

ADDON = "sapphirelogic_resonance:"
WORLD = NAMESPACE + "resonance"
LANDSCAPES = ("dusk_glade", "amber_fen", "wind_terraces")
OUTPOSTS = ("bell_tower", "loom_house", "tide_weir")


def register(pack, game):
    """同一张原版进度页从主世界的门芯碎片开始，后续分支可以独立探索"""
    tree = Tree(game, "end")
    tree.add("resonance", None, ADDON + "core_fragment",
             ("谐振界", "The Resonance"),
             ("在主世界的共鸣遗迹中找到门芯碎片", "Obtain a core fragment from a Resonance Sanctum"),
             tree.collect([ADDON + "core_fragment"]))
    passage = {"arrived": {"trigger": "minecraft:changed_dimension", "conditions": {"to": WORLD}}}
    tree.add("fourth_beat", "resonance", ADDON + "resonance_core",
             ("四拍即合", "Fourth Time's the Charm"),
             ("进入谐振界", "Enter the Resonance"), passage)
    travel(tree)
    engineering(tree)
    guardians(tree)

    for name, entry in tree.nodes.items():
        pack.write_json(tree.folder + name + ".json", entry)
    for key, chinese in tree.chinese.items():
        pack.addon.text(key, chinese, tree.english[key])


def travel(tree):
    """按自然建筑的实际范围记录到访，收集线索的顺序由玩家决定"""
    tree.add("three_landscapes", "fourth_beat", ADDON + "dusk_bell",
             ("拈花惹草", "Touch Grass"),
             ("走过暮铃林、琥珀苇泽和风蚀台地",
              "Visit Dusk Bell Grove, Amber Fen and Wind-Carved Terraces"),
             visit("biomes", LANDSCAPES), "goal")
    tree.add("three_outposts", "three_landscapes", "minecraft:bell",
             ("差旅费找谁报？", "Can I Expense This?"),
             ("找到三钟楼、铜梭工坊和观潮闸",
              "Visit the Three-Bell Tower, Loom House and Tide Weir"),
             visit("structures", OUTPOSTS), "challenge", 75)
    tree.add("tide_station", "three_outposts", "minecraft:sea_lantern",
             ("请注意站台与地面的高差", "Mind the Drop"),
             ("登上自然生成的十三号潮汐站", "Reach a naturally generated Tide Station 13"),
             visit("structures", ["tide_station"]), "goal")
    tree.add("tide_court", "tide_station", NAMESPACE + "sapphire_codec",
             ("原来这就是云计算", "Cloud Computing"),
             ("走进自然生成的演算庭", "Visit a naturally generated Arithmetic Court"),
             visit("structures", ["tide_court"]), "challenge", 75)


def engineering(tree):
    """物品条件沿用原版背包事件，自动化系统和玩家交易获得的产物也能计入"""
    tree.add("flour", "fourth_beat", ADDON + "flour",
             ("这下有面儿了", "Flour Power"),
             ("获得一份小麦粉", "Obtain wheat flour"),
             tree.collect([ADDON + "flour"]))
    tree.add("power", "flour", ADDON + "sapphire_cell",
             ("水到电成", "Current Affairs"),
             ("获得蓝晶发电机、电池和电动机", "Obtain a sapphire dynamo, cell and motor"),
             tree.collect([ADDON + "sapphire_dynamo", ADDON + "sapphire_cell", ADDON + "sapphire_motor"]),
             "goal")
    tree.add("resonant_lens", "power", ADDON + "resonant_lens",
             ("晶雕细琢", "Focus on the Beat"),
             ("给晶体谐振器送入亮 30 刻、灭 10 刻的信号，取得谐振透镜",
              "Get a resonant lens. Try 30 ticks on, 10 off at the crystal resonator"),
             tree.collect([ADDON + "resonant_lens"]), "goal")


def guardians(tree):
    """场地守卫可能被电路或反击击败，统一由场地结算参战者"""
    tree.add("copper_knight", "fourth_beat", "minecraft:lightning_rod",
             ("骑实，咱俩挺来电", "Watt a Knight!"),
             ("在引电锻场用通电的裸线击败铜甲骑士",
              "Defeat the Copper Knight with live wires in the Induction Forge"),
             operation(), "challenge", 100)
    tree.add("pendulum_colossus", "fourth_beat", "minecraft:clock",
             ("寿钟正寝", "Clean Its Clock"),
             ("在钟庭击败钟摆巨像", "Defeat the Pendulum Colossus in the Clock Court"),
             operation(), "challenge", 100)
    # 钟声和电码排在同一条节奏分支，避免第五排图标被原版进度窗口裁掉
    tree.add("listener", "pendulum_colossus", "sapphirelogic_resonance:punched_tape",
             ("点到为止", "That’s All, Dots!"),
             ("在末班站击败报务员，或回应它的求救", "Defeat the Signalman or answer its distress call at the Last Station"),
             operation(), "challenge", 100)


def visit(field, names):
    """复用 26.4 原版的位置条件，无需每刻遍历维度内的玩家和建筑"""
    criteria = {}
    for name in names:
        location = {"dimension": WORLD, field: NAMESPACE + name}
        player = {
            "type": "minecraft:entity_properties",
            "entity": "this",
            "predicate": {"minecraft:location": location}
        }
        criteria[name] = {"trigger": "minecraft:location", "conditions": {"player": player}}
    return criteria
