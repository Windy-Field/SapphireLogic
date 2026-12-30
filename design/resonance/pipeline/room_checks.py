"""同时检查固定入口、野外建筑和不带机械的村庄模板"""
from buildings import belfry, islets, ruins, skyports, station, waterworks, waypoints, weaving, weir
from buildings.approach import SIDES
from buildings.farmstead import HOUSES
from buildings.masonry import bridge
from buildings.vault import store_register
from pipeline.structure import Structure
from treasure import expedition, rewards, survey
from treasure.sanctum import RELIQUARY
from worldgen.sanctuaries import models


def material(site, x, y, z):
    """比较方块材料时忽略旋转后会改变的朝向和连接状态"""
    return site.blocks.get((x, y, z), "air").partition("[")[0]


def check_storage(site, chest):
    """箱子左右必须有等距的同材质构件，下面有承托，上面能开盖"""
    x, y, z = chest.point
    name = chest.path
    if site.block_entities.get(chest.point) != chest.metadata():
        raise ValueError("战利品表与柜位不符 " + name)
    if site.blocks[chest.point] != chest.block:
        raise ValueError("容器或开口朝向被改动 " + name)
    if material(site, x, y - 1, z) == "air":
        raise ValueError("箱子下方没有承托 " + name)
    east, south = SIDES[chest.facing]
    left = material(site, x - south, y, z + east)
    right = material(site, x + south, y, z - east)
    if left == "air" or left != right:
        raise ValueError("柜位两侧没有对齐 " + name)

    lid = site.blocks.get((x, y + 1, z), "air")
    if name in expedition.BRIDGES:
        if not lid.startswith("dark_oak_trapdoor[half=top,"):
            raise ValueError("桥面检修口必须与路面齐平 " + name)
        for height in (y + 2, y + 3):
            if material(site, x, height, z) != "air":
                raise ValueError("桥面检修口上方有遮挡 " + name)
        return
    if lid != "air":
        raise ValueError("箱盖无法打开 " + name)

    # 露岩和悬晶的箱子与地面齐平，从上方取用
    feet = y
    if chest in (expedition.NEEDLE, expedition.OUTCROP, expedition.PRISM):
        feet = y + 1
    for height in (feet, feet + 1):
        space = material(site, x + east, height, z + south)
        if space not in ("air", "water", "ladder"):
            raise ValueError("箱前没有站立空间 " + name + " " + space)


def check_village(site):
    """检查室内净空、相邻两栋房屋的接缝，以及塔台两侧的灯座"""
    for chest in rewards.VALLEY + expedition.COTTAGES + [expedition.WORKSHOP]:
        check_storage(site, chest)
    for x in (21, 25):
        for z in (-19, -18, -17):
            for y in (68, 69, 70):
                if material(site, x, y, z) != "air":
                    raise ValueError("备料架旁的后门被挡住 " + str((x, y, z)))
    for z in range(-20, -11):
        if material(site, 18, 72, z) != "spruce_planks":
            raise ValueError("副屋屋檐切入磨坊楼板 " + str(z))
        if "copper" in material(site, 19, 73, z):
            raise ValueError("副屋屋面切入磨坊东墙 " + str(z))
    for x in range(15, 22):
        expected = "polished_andesite"
        if x in (16, 20):
            expected = "chiseled_stone_bricks"
            if material(site, x, 75, 21) != "lantern":
                raise ValueError("渔舍檐口覆盖了塔台灯笼")
        if material(site, x, 74, 21) != expected:
            raise ValueError("渔舍檐口覆盖了信标塔平台 " + str(x))
        for z in range(15, 22):
            for height in range(75, 79):
                if material(site, x, height, z).endswith("_leaves"):
                    raise ValueError("树叶挡住了观景台 " + str((x, height, z)))

    rooms = [(13, 6, -24, -12, 77), (23, 4, -19, -9, 72), (-18, 5, -23, -15, 72)]
    for x in HOUSES:
        rooms.append((x, 4, 23, 30, 72))
    for center, radius, back, front, ceiling in rooms:
        for x in range(center - radius + 1, center + radius):
            for z in range(back + 1, front):
                for y in range(68, ceiling + 1):
                    block = material(site, x, y, z)
                    if block.endswith("_leaves") or "_cut_copper" in block or block == "calcite":
                        raise ValueError("树冠或屋面侵入室内 " + str((x, y, z)) + " " + block)


def check_buildings():
    """逐一核对各处柜位，断环只检查预留位，验证后不会把奖励提前放进地图"""
    check_storage(waterworks.build(), expedition.WATERWORKS)
    check_storage(belfry.bell_tower(), survey.BELL)
    check_storage(weaving.loom_house(), survey.LOOM)
    check_storage(weir.tide_weir(), survey.WEIR)
    check_storage(waypoints.waystation(), survey.SHELTER)
    check_storage(waypoints.wind_lookout(), survey.LOOKOUT)
    check_storage(skyports.sky_dock(), expedition.DOCK)
    check_storage(skyports.prism_arch(), expedition.PRISM)
    for site in models():
        check_storage(site, RELIQUARY)
    check_storage(ruins.relay(), rewards.RELAY)
    check_storage(ruins.archive(), rewards.ARCHIVE)
    check_storage(ruins.observatory(), rewards.OBSERVATORY)
    check_storage(ruins.needle(), expedition.NEEDLE)
    check_storage(ruins.outcrop(), expedition.OUTCROP)
    check_storage(ruins.willow(), expedition.WILLOW)
    check_storage(islets.crescent(), expedition.NEEDLE)
    check_storage(islets.bloom(), expedition.WILLOW)

    gate = station.tide_gate()
    check_storage(gate, expedition.GATE)
    x, y, z = rewards.FINALE.point
    for offset in range(-1, 2):
        for height in range(y, y + 3):
            if material(gate, x + offset, height, z) != material(gate, -x - offset, height, z):
                raise ValueError("断环两侧的柜位不对称")
    rewards.FINALE.place(gate)
    check_storage(gate, rewards.FINALE)
    vault = Structure("register")
    store_register(vault)
    check_storage(vault, expedition.VAULT)
    for name, chest in expedition.BRIDGES.items():
        length = 8
        if name == "south_bridge":
            length = 13
        check_storage(bridge(name, length, length == 8), chest)
