"""物种清单同时定义注册入口、双语名称、自然生成和村落中的初始位置"""
from pipeline.manifest import NAMESPACE
from creatures.aprons import uniforms
from creatures import eggs
from pipeline.arrival import function
from treasure.pools import item, pool, special, tape

PACKAGE = "dev.sapphirelogic.resonance.content.creature."


class Species:
    """把一个物种的模型、实体和栖息地放在一起"""

    def __init__(self, path, animal, model, chinese, english, category="creature"):
        """注册路径也是语言文件和生成规则使用的名称"""
        self.path = path
        self.creative_egg = True
        self.animal = animal
        self.model = model
        self.chinese = chinese
        self.english = english
        self.habitats = {}
        self.category = category
        self.drops = []
        self.arrivals = []
        self.farm_resident = False
        self.starting_items = []
        self.animals = []

    def habitat(self, region, weight, group):
        """设置在某个群系自然出现的相对权重和每群数量"""
        self.habitats[region] = {"type": NAMESPACE + ":" + self.path, "weight": weight, "count": group}

    def resident(self, x, y, z):
        """只在第一次建村时生成，重访时不重复添加"""
        self.animals.append((x, y, z))

    def summons(self):
        """固定入口的指令和自然村庄的实体共用一份坐标"""
        commands = []
        for x, y, z in self.animals:
            commands.append(f"summon {NAMESPACE}:{self.path} {x} {y} {z} {{PersistenceRequired:1b}}")
        return commands

    def settle(self, x, y, z, angle, feet="air"):
        """新老村庄共用一份入住记录，入住后不因重访重复召唤"""
        self.arrivals.append((x, y, z, angle, feet))


def traders():
    """居民在各自的工作地点开店，不参与野外刷怪"""
    miller = Species("miller", "Miller", "MerchantModels", "磨坊师", "Miller")
    miller.settle(23.5, 68, -6.5, 45)
    keeper = Species("clockmaker", "Clockmaker", "MerchantModels", "校钟师", "Clockmaker")
    keeper.settle(-16.5, 68, 7.5, -55)
    farmer = Species("field_farmer", "FieldFarmer", "MerchantModels", "谷地农夫", "Valley Farmer")
    farmer.settle(30.5, 68, 36.5, 45)
    farmer.starting_items = [("wheat_seeds", 20), ("carrot", 6), ("potato", 6), ("beetroot_seeds", 6)]
    fisher = Species("river_fisher", "RiverFisher", "MerchantModels", "河湾渔夫", "River Fisher")
    fisher.settle(14.5, 68, 34.5, 60)
    weaver = Species("indigo_weaver", "IndigoWeaver", "MerchantModels", "染坊织工", "Indigo Weaver")
    weaver.settle(46.5, 68, 34.5, 0)
    for trader in (farmer, fisher, weaver):
        trader.farm_resident = True
    return [miller, keeper, farmer, fisher, weaver]


def wildlife():
    """中立动物出现在能发挥习性的山坡和浅滩"""
    ram = Species("chime_ram", "ChimeRam", "ChimeRamModel", "铃角羊", "Chime Ram")
    ram.habitat("chime_ridges", 10, 2)
    ram.habitat("shattered_spires", 8, 2)
    ram.habitat("gleam_fields", 3, 2)
    ram.settle(-18.5, 68, 8.5, -60)

    otter = Species("reed_otter", "ReedOtter", "ReedOtterModel", "苇尾獭", "Reed Otter")
    otter.habitat("mirror_shoals", 12, 2)
    otter.habitat("memory_sea", 6, 1)
    otter.habitat("resonant_grove", 4, 1)
    otter.settle(-3.5, 64.5, 4.5, 80, "mossy_cobblestone_slab")
    return [ram, otter]


def enemies():
    """地下和露天的敌对生物按各自的光照与地表条件生成"""
    prowler = Species("echo_prowler", "EchoProwler", "ChimeBatModel", "鸣晶蝠", "Chime Bat", "monster")
    prowler.habitat("silent_depths", 9, 1)
    prowler.habitat("shattered_spires", 4, 1)
    prowler.drops.append(pool([item("amethyst_shard", 1, 2)], chance=0.65))

    watcher = Species("rust_warden", "RustWarden", "RustWardenModel", "铜钟守卫", "Copper Bell Sentinel", "monster")
    watcher.habitat("verdigris_flats", 5, 1)
    watcher.habitat("copper_braids", 4, 1)
    watcher.drops.append(pool([item("copper_nugget", 1, 3)]))
    watcher.drops.append(pool([item("sapphirelogic:copper_wire")], chance=0.25))
    soldier = Species("clockwork_soldier", "ClockworkSoldier", "SoldierModel",
                      "发条兵", "Clockwork Soldier", "monster")
    soldier.habitat("chime_ridges", 4, 1)
    soldier.habitat("verdigris_flats", 3, 1)
    soldier.drops.append(pool([item("copper_nugget", 1, 2)]))
    return [prowler, watcher, soldier]


def frontier_species():
    """花林里有授粉的暮铃雀，湿地栖息着芦背龟，台地入夜后才有掠风隼"""
    finch = Species("bellfinch", "Bellfinch", "BellfinchModel", "暮铃雀", "Dusk Bell Finch")
    finch.habitat("dusk_glade", 28, 3)
    turtle = Species("reedback", "Reedback", "ReedbackModel", "芦背龟", "Reedback Turtle")
    turtle.habitat("amber_fen", 30, 2)
    hawk = Species("gale_kite", "GaleKite", "GaleKiteModel", "掠风隼", "Gale Kite", "monster")
    hawk.habitat("wind_terraces", 24, 1)
    hawk.drops.append(pool([item("feather", 1, 3)]))
    return [finch, turtle, hawk]


def keepers():
    """逐光鳐和三位守卫随建筑生成，不占野外随机生成的位置"""
    ray = Species("beacon_ray", "BeaconRay", "BeaconRayModel", "逐光鳐", "Beacon Ray")
    statue = Species("pendulum_colossus", "PendulumColossus", "ColossusView",
                     "钟摆巨像", "Pendulum Colossus", "monster")
    statue.drops.append(pool([item("sapphirelogic_resonance:resonant_sapphire", 1, 2)]))
    statue.drops.append(pool([tape("11101110")]))
    knight = Species("copper_knight", "CopperKnight", "CopperKnightModel", "铜甲骑士", "Copper Knight", "monster")
    knight.drops.append(pool([item("sapphirelogic_resonance:resonant_lens")]))
    knight.drops.append(pool([item("sapphirelogic:insulating_cover", 4, 8)]))
    knight.drops.append(pool([item("sapphirelogic:copper_wire", 3, 6)]))
    listener = Species("listener", "Listener", "ListenerView", "报务员", "The Signalman", "monster")
    listener.creative_egg = False
    hammer = special("iron_nugget", "last_hammer", ("缺角的发报锤", "Chipped Telegraph Key"),
                     [("最后两个短点没能发出", "Two dots short of a reply")])
    listener.drops.append(pool([hammer]))
    listener.drops.append(pool([item("sapphirelogic_resonance:resonant_sapphire", 1, 2)]))
    return [ray, statue, knight, listener]


def population():
    """新增物种时，在这里选择栖息地和村庄里的第一次相遇地点"""
    hart = Species("glimmer_hart", "GlimmerHart", "HartModel", "晶角鹿", "Crystal Stag")
    hart.habitat("copper_braids", 7, 2)
    hart.habitat("gleam_fields", 12, 3)
    hart.habitat("resonant_grove", 8, 2)
    hart.resident(-18.5, 68, -6.5)
    hart.resident(-14.5, 68, -3.5)

    beetle = Species("copperback", "Copperback", "BeetleModel", "铜背甲虫", "Copperback Beetle")
    beetle.habitat("copper_braids", 14, 3)
    beetle.habitat("chime_ridges", 6, 2)
    beetle.habitat("gleam_fields", 7, 2)
    beetle.habitat("verdigris_flats", 16, 3)
    beetle.habitat("shattered_spires", 7, 2)
    beetle.resident(21.5, 68.15, 6.5)
    beetle.resident(20.5, 68, -1.5)

    moth = Species("lantern_moth", "LanternMoth", "MothModel", "灯绒蛾", "Lantern Moth")
    moth.habitat("mirror_shoals", 7, 2)
    moth.habitat("chime_ridges", 9, 2)
    moth.habitat("gleam_fields", 5, 2)
    moth.habitat("resonant_grove", 12, 3)
    moth.habitat("verdigris_flats", 3, 1)
    moth.resident(-15.5, 70, 5.5)
    moth.resident(17.5, 70, 10.5)
    species = [hart, beetle, moth]
    species.extend(traders())
    species.extend(wildlife())
    species.extend(enemies())
    species.extend(frontier_species())
    species.extend(keepers())
    return species


def natural_spawns(region, species, attributes):
    """只向谐振界的指定群系添加生物，不改变主世界的生成表"""
    settings = attributes["minecraft:gameplay/natural_mob_spawns"]
    choices = settings["argument"]["spawns_by_category"]
    for animal in species:
        if region in animal.habitats:
            group = choices.setdefault(animal.category, [])
            group.append(animal.habitats[region])


def settlement(pack):
    """只在村庄已经加载、落脚处有空间时迎接新居民，成功后写入全世界共享的标记"""
    commands = []
    storage = "storage sapphirelogic:echo_vale"
    for animal in pack.species:
        for index in range(len(animal.arrivals)):
            x, y, z, angle, feet = animal.arrivals[index]
            key = f"resident_{animal.path}_{index}"
            position = f"{x} {y} {z}"
            missing = "unless data " + storage + " {" + key + ":1b}"
            if animal.farm_resident:
                missing = missing + " if data " + storage + " farm_ready"
            clear = f"if block ~ ~ ~ minecraft:{feet} if block ~ ~1 ~ minecraft:air unless block ~ ~-1 ~ minecraft:air"
            success = "store success " + storage + " " + key + " byte 1"
            inventory = []
            for material, count in animal.starting_items:
                inventory.append(f'{{id:"minecraft:{material}",count:{count}}}')
            supplies = ",".join(inventory)
            info = f"{{PersistenceRequired:1b,Rotation:[{angle}f,0f],Inventory:[{supplies}]}}"
            summon = f"summon {NAMESPACE}:{animal.path} ~ ~ ~ {info}"
            commands.append(f"execute {missing} positioned {position} {clear} {success} run {summon}")
    function(pack, "echo_vale/residents", commands)


def register(pack, addon):
    """每个物种分别登记实体和渲染器"""
    addon.text("message.sapphirelogic_resonance.wait", "铜背甲虫已停下", "Copperback stopped")
    addon.text("message.sapphirelogic_resonance.walk", "铜背甲虫恢复活动", "Copperback moving")
    immune = {"replace": False, "values": [NAMESPACE + ":pendulum_colossus"]}
    pack.write_json("data/minecraft/tags/entity_type/immune_to_freezing.json", immune)
    pack.species = population()
    for animal in pack.species:
        addon.main.append(PACKAGE + animal.animal + "::register")
        view = PACKAGE + animal.model + "::register"
        if view not in addon.client:
            addon.client.append(view)
        key = "entity." + NAMESPACE + "." + animal.path
        addon.text(key, animal.chinese, animal.english)
        if animal.creative_egg:
            eggs.register(pack, addon, animal)
        if animal.drops:
            table = {"type": "minecraft:entity", "pools": animal.drops}
            pack.write_json(f"data/{NAMESPACE}/loot_table/entities/{animal.path}.json", table)
    settlement(pack)
    uniforms(pack)
