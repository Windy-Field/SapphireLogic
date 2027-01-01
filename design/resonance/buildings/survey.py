"""地区和地标的对应关系，野外遗迹在新区块生成时确定位置"""
from buildings import clockcourt, foundry, last_station
from buildings.approach import FOOT
from buildings.belfry import bell_tower
from buildings.waypoints import GROUND, waystation, wind_lookout
from buildings.weaving import loom_house
from buildings.weir import BED, tide_weir
from worldgen.landmarks import register_structure
from worldgen.distribution import Plot
from worldgen.relief import SEA_LEVEL


class Landmark:
    """每座地标的地基和群系独立配置，不同地标共享同一块候选地"""

    def __init__(self, build, region, plot):
        """保存建筑函数、群系和允许的地形范围"""
        self.build = build
        self.region = region
        self.plot = plot

    def export(self, pack, protected):
        """按屋顶和桥墩的实际用料生成植被避让表"""
        site = self.build()
        biomes = ["sapphirelogic:" + self.region]
        protect(site, protected)
        register_structure(pack, site, pack.sites.roads, self.plot, biomes)


LANDMARKS = [
    Landmark(bell_tower, "chime_ridges", Plot("land", 68, 112, relief=11, margin=11, base=FOOT)),
    Landmark(loom_house, "copper_braids", Plot("land", 64, 97, relief=9, margin=10, base=FOOT)),
    Landmark(waystation, "gleam_fields", Plot("land", 64, 108, relief=10, margin=9, base=GROUND)),
    Landmark(wind_lookout, "wind_terraces", Plot("land", 65, 124, relief=13, margin=8, base=GROUND)),
    Landmark(tide_weir, "mirror_shoals", Plot("water", SEA_LEVEL + BED, SEA_LEVEL - 2, relief=14))
]


def protect(site, protected):
    """标记建筑使用的原版和蓝晶方块，避免树冠穿过屋顶和线路"""
    for state in site.blocks.values():
        block = state.partition("[")[0]
        if block == "air":
            continue
        if ":" not in block:
            block = "minecraft:" + block
        protected.add(block)


def arena_commands(addon):
    """管理命令的反馈只发给执行者，场内玩家通过机柜和灯光判断进度"""
    prefix = "command.sapphirelogic_resonance.arena."
    addon.text(prefix + "outside", "请站在自然生成的钟庭、引电锻场或末班站内", "Stand inside a natural Clock Court, Induction Forge or Last Station")
    addon.text(prefix + "unknown", "场地尚未登记守卫", "No guardian is registered here")
    addon.text(prefix + "ready", "未开战", "Ready")
    hint = "arena.sapphirelogic_resonance."
    addon.text(hint + "clock_court", "手持紫水晶碎片右键巨像", "Use an amethyst shard on the Colossus")
    addon.text(hint + "induction_forge", "用蓝晶粉补线，再按同柜蓝钮", "Mend a gap with Sapphire Dust, then press blue")
    addon.text(hint + "last_station", "靠近报务员", "Approach the Signalman")
    addon.text(hint + "creative", "手持紫水晶碎片右键报务员", "Use an amethyst shard on the Signalman")
    addon.text(hint + "peaceful", "和平难度下守卫休眠", "Guardians sleep on Peaceful")
    addon.text(prefix + "active", "交战中", "Active")
    addon.text(prefix + "won", "已击败", "Defeated")
    addon.text(prefix + "rescued", "已接回", "Rescued")
    addon.text(prefix + "removed", "已清除", "Removed")
    addon.text(prefix + "status", "%s  登记编号 %s", "%s  Registered guardian %s")
    addon.text(prefix + "entity", "%s  %s  位置 %s", "%s  %s  Position %s")
    addon.text(prefix + "refuse", "场地尚未完全载入或守卫身份不符，原记录已保留",
               "Area not fully loaded or guardian conflict. Existing records kept")


def export_landmarks(pack):
    """以实际用材生成保护清单，防止后长的树冠、石叉或莲座穿透屋顶和箱子"""
    protected = set()
    for landmark in LANDMARKS:
        landmark.export(pack, protected)
    if pack.addon:
        arena = clockcourt.court()
        protect(arena, protected)
        # 最外侧的入口石阶距中心 26 格，地基再向外过渡 4 格，给相邻地标留出空地
        court_plot = Plot("land", 65, 112, relief=12, margin=4, base=clockcourt.GROUND, clearance=384)
        register_structure(pack, arena, pack.sites.roads, court_plot, clockcourt.BIOMES)
        pack.addon.main.append("dev.sapphirelogic.resonance.tools.arena.ArenaRegistry::register")
        pack.addon.main.append("dev.sapphirelogic.resonance.tools.worldgen.ClockGuard::register")
        arena_commands(pack.addon)
        pack.addon.main.append("dev.sapphirelogic.resonance.tools.worldgen.ForgeGuard::register")
        pack.addon.main.append("dev.sapphirelogic.resonance.tools.worldgen.StationGuard::register")
        pack.addon.main.append("dev.sapphirelogic.resonance.tools.worldgen.OldGuides::register")
        pack.addon.client.append("dev.sapphirelogic.resonance.tools.hud.ArenaHints::register")
        station = last_station.build(pack)
        protect(station, protected)
        # 两侧铜护墙已延伸到第 31 格，地基留在墙内，不进入相邻候选区
        station_plot = Plot("land", 65, 124, relief=15, margin=0, base=last_station.GROUND, clearance=384)
        register_structure(pack, station, pack.sites.roads, station_plot, last_station.BIOMES)
        forge = foundry.build()
        vault = foundry.build(True)
        protect(forge, protected)
        protect(vault, protected)
        forge_plot = Plot("land", 65, 112, relief=15, margin=3, base=foundry.GROUND, clearance=384)
        register_structure(pack, forge, pack.sites.roads, forge_plot, foundry.BIOMES,
                           variations=[vault], registry_name="induction_forge")
        # 旧世界尚未加载的拼图片段仍引用旧图纸，保留原地基深度和机柜接法
        for style in (False, True):
            old = foundry.build(style, timed=False)
            pack.files["data/sapphirelogic/structure/" + old.name + ".nbt"] = old.encode(64)
    processor = {"processor_type": "minecraft:protected_blocks", "value": sorted(protected)}
    pack.json("worldgen/processor_list/vale/preserve", {"processors": [processor]})
