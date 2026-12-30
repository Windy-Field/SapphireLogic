"""固定教学聚落与野外生成共用同一批结构，首次抵达后不再重置机关"""
from pipeline import notices
from pipeline.arrival import Arrival, PREFIX, function
from buildings.islets import bloom, crescent
from buildings.masonry import bridge
from worldgen.relief import WORLD_ID
from buildings.ruins import archive, needle, observatory, outcrop, relay, willow
from buildings.skyports import prism_arch, sky_dock
from buildings.station import tide_gate
from worldgen.landmarks import register_structure, register_island
from worldgen.distribution import Plot
from buildings import archipelago
from pipeline.structure import Structure
from treasure import install, replies
from treasure.chances import FirstVisit

DECK = 268


STORE = "sapphirelogic:tide_station"


class District:
    """坐标锚点取岛面中心，桥梁则从较小的横坐标或纵坐标开始"""

    def __init__(self, pack):
        """跟踪放置指令和区域内已经占用的坐标"""
        self.pack = pack
        self.commands = []
        self.station = Structure("tide_station")
        self.centers = {}
        self.supplies = FirstVisit(pack, self.station.name)

    def place(self, model, east, south, offset=0):
        """检查尺寸与重叠后，将局部原点换算成放置模板所需的西北底角"""
        low, high = model.bounds()
        base = DECK + offset
        self.centers[model.name] = (east, south)
        archipelago.append(self.station, model, east, south, offset)
        if base + high[1] >= 320:
            raise ValueError("建筑超过世界高度")
        corner = f"{east + low[0]} {base + low[1]} {south + low[2]}"
        self.pack.files["data/sapphirelogic/structure/ruins/" + model.name + ".nbt"] = model.encode()
        fixed = self.supplies.prepare(model, (east, base, south))
        folder = "ruins/"
        if fixed is not model:
            folder = "fixed/"
            self.pack.files["data/sapphirelogic/structure/fixed/" + model.name + ".nbt"] = fixed.encode()
        template = "sapphirelogic:" + folder + model.name
        self.commands.append(f"place template {template} {corner}")

    def build(self):
        """四座主岛之间全程可以步行，另有不阻挡主路的小型悬岛"""
        self.place(tide_gate(), 0, 0)
        self.place(relay(), 0, 44)
        self.place(archive(), -44, 0)
        self.place(observatory(), 44, 0)
        self.place(bridge("south_bridge", 13, False), 0, 19)
        self.place(bridge("east_bridge", 8, True), 22, 0)
        self.place(bridge("west_bridge", 8, True), -29, 0)
        self.place(willow(), -28, 29, -7)
        flowering = bloom()
        self.place(flowering, 28, -24, 1)
        self.place(needle(), 25, 28, -4)
        moon = crescent()
        self.place(moon, -25, -24, 5)
        self.place(needle(), 4, -33, -10)
        # 远离教学站后，可以按种子找到不同高度的同类遗迹
        dry_land = ["sapphirelogic:gleam_fields", "sapphirelogic:resonant_grove",
                    "sapphirelogic:verdigris_flats", "sapphirelogic:shattered_spires"]
        rock = Plot("land", 64, 112, relief=7, margin=6)
        register_structure(self.pack, outcrop(), self.pack.sites.roads, rock, dry_land)
        register_island(self.pack, needle(), 6, 158, 167, [moon])
        register_island(self.pack, willow(), 3, 180, 193, [flowering])
        dock = sky_dock(self.pack.addon is not None)
        register_island(self.pack, dock, 2, 174, 190)
        register_island(self.pack, prism_arch(), 3, 193, 207)
        register_island(self.pack, relay(), 2, 203, 208)
        register_island(self.pack, archive(), 1, 162, 172)
        register_island(self.pack, observatory(), 1, 210, 216)
        archipelago.export(self.pack, self.station, DECK)
        self.pack.json("tags/worldgen/structure/signal_sites", {
            "values": ["sapphirelogic:ruins/outcrop", "sapphirelogic:ruins/needle"]
        })
        install.station_rewards(self.pack, DECK, self.centers)
        self.write_functions()
        print("Station blocks:", len(self.station.blocks))

    def write_functions(self):
        """空中站与地面共用首次建造流程，保留各自的存档进度"""
        station = Arrival(self.pack, "tide_station", "sl_tide_visit", "0 268 22", (-59, -34, 59, 57))
        welcome = [
            "function sapphirelogic:resonance/treasure/tide_station",
            "tp @s 0.5 269 54.5 180 7",
            "title @s subtitle " + notices.REPAIR,
            "title @s title " + notices.STATION,
            "tellraw @s " + notices.LAND,
            "schedule function " + PREFIX + "watch 10t replace"
        ]
        self.supplies.finish(self.commands)
        station.write("enter", "0.5 296 22.5 180 22", welcome, self.commands)
        self.light_show()

    def light_show(self):
        """只读取模组输出灯，逻辑判定完全由地面的四个门完成"""
        center = "execute in " + WORLD_ID + " positioned 0 268 10 "
        function(self.pack, "watch", [
            center + "if entity @a[distance=..100] if loaded 0 269 -5 run function " + PREFIX + "sample"
        ])
        check = "block 0 269 -5 sapphirelogic:sapphire_lamp[lit=true]"
        lit = "data storage " + STORE + " active"
        function(self.pack, "sample", [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "execute if " + check + " unless " + lit + " run function " + PREFIX + "illuminate",
            "execute unless " + check + " if " + lit + " run function " + PREFIX + "dim",
            "execute if " + check + " unless data storage " + install.SOLVED + " {reply:1b} run function " + install.REPLY,
            "schedule function " + PREFIX + "watch 10t replace"
        ])
        on = ["execute unless dimension " + WORLD_ID + " run return fail"]
        off = list(on)
        for x, y, z in replies.rim(self.station):
            pos = f"{x} {DECK + y} {z}"
            on.append("execute if block " + pos + " minecraft:prismarine_bricks run setblock " + pos + " minecraft:sea_lantern")
            off.append("execute if block " + pos + " minecraft:sea_lantern run setblock " + pos + " minecraft:prismarine_bricks")
        on.extend([
            "data modify storage " + STORE + " active set value 1b",
            "title @a[distance=..90] actionbar " + notices.CONNECTED,
            "playsound minecraft:block.amethyst_block.chime block @a[distance=..60] 0 272 -4 1.6 0.7"
        ])
        off.append("data remove storage " + STORE + " active")
        function(self.pack, "illuminate", on)
        function(self.pack, "dim", off)
