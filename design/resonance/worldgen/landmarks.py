"""群系、结构和模板池采用同一份注册信息"""
from buildings.names import STRUCTURE_NAMES
from treasure.chances import processors
from worldgen import preview
from worldgen.distribution import Plot, ROOT
from worldgen.terrain import REGIONS

LOW_LAYER = (150, 238)
HIGH_LAYER = (240, 319)


def register_island(pack, model, weight, low, high, variations=()):
    """小岛按岛面高度分层，岸线最高点和大站最低处之间留有净空"""
    check_band(model, low, high, LOW_LAYER)
    plot = Plot("sky", low, high)
    register_structure(pack, model, pack.sites.islets, plot, weight=weight, variations=variations)


def register_complex(pack, model, deck, weight, extent):
    """所有高空大建筑复用同一个选址网格，避免叠在一起"""
    check_band(model, deck, deck, HIGH_LAYER)
    plot = Plot("sky", deck, deck, clearance=384)
    register_structure(pack, model, pack.sites.skyline, plot, weight=weight, extent=extent)


def check_band(model, low, high, zone):
    """从模型最低和最高方块校验整段浮岛高度，不能只比较地坪"""
    bottom, top = model.bounds()
    if low + bottom[1] < zone[0] or high + top[1] > zone[1]:
        raise ValueError("结构超出高空净空范围 " + model.name)


def register_structure(pack, model, grid, plot, biomes=None, weight=1, extent=64,
                       dimension=None, variations=(), registry_name=None):
    """模板原点统一取建筑中心，原版拼图负责旋转、实体和容器落地"""
    lower, upper = model.bounds()
    radius = max(-lower[0], upper[0], -lower[2], upper[2]) + plot.rules["margin"]
    # 相邻分区的两个候选点，最少相隔 separation + 1 个区块
    separation = grid.placement["separation"]
    if radius * 2 >= (separation + 1) * 16:
        raise ValueError("建筑间的净空不足 " + model.name)
    # 更换带地下室的新图纸时，定位命令、群系和存档里的结构名不变
    if registry_name is None:
        registry_name = model.name
    name = "ruins/" + registry_name
    key = ROOT + registry_name
    element = {
        "element_type": "minecraft:single_pool_element",
        "location": ROOT + model.name,
        "processors": processors(pack, model),
        "projection": "rigid"
    }
    if not pack.addon:
        preview.constrain(element, plot, lower[1])
    pool = {"fallback": "minecraft:empty", "elements": [{"element": element, "weight": 1}]}
    # 同一座建筑的不同风化外观共用选址与定位命令，不能改变地基和中心
    for version in variations:
        if version.bounds() != model.bounds():
            raise ValueError("同组建筑外框不一致 " + version.name)
        choice = element.copy()
        choice["location"] = ROOT + version.name
        choice["processors"] = processors(pack, version)
        pool["elements"].append({"element": choice, "weight": 1})
        pack.files["data/sapphirelogic/structure/ruins/" + version.name + ".nbt"] = version.encode(extent)
    pack.json("worldgen/template_pool/" + name, pool)
    if biomes is None:
        biomes = []
        for region in REGIONS:
            if region.name != "echo_vale":
                biomes.append("sapphirelogic:" + region.name)
    entry = {
        "biomes": biomes,
        "start_pool": key,
        "spawn_overrides": {},
        "step": "surface_structures",
        "terrain_adaptation": "none"
    }
    if dimension:
        entry["dimension"] = dimension
    plot.apply(pack, entry, lower, extent)
    pack.files["data/sapphirelogic/structure/ruins/" + model.name + ".nbt"] = model.encode(extent)
    pack.json("worldgen/structure/" + name, entry)
    grid.include(registry_name, weight)
    # 独立数据包没有附加模组的语言表，未命名的小岛也沿用原来的显示方式
    if pack.addon and registry_name in STRUCTURE_NAMES:
        chinese, english = STRUCTURE_NAMES[registry_name]
        pack.addon.text("structure.sapphirelogic.ruins." + registry_name, chinese, english)
