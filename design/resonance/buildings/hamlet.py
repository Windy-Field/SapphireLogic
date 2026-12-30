"""鹿舍、地面信标和石拱桥的外形与可使用空间"""
from buildings.storage import cabinet
from treasure.rewards import LODGE, TOWER
from buildings.timber import BASE, BEAM, CHAIN, HANGING, POST, RAIL
from buildings.timber import House, canopy, spire_roof, stair

BRIDGE_Z = 10
TOWER_X = 18
TOWER_Z = 18


def lodge(site):
    """鹿舍朝向围场，人在西边走，鹿从东边进入草地"""
    house = House(-18, -23, -15, 5, 1)
    house.build(site)
    canopy(site, -18, -15, 2)
    cabinet(site, LODGE, POST, "hay_block", BEAM + "[axis=x]")
    for x in (-22, -21, -20):
        site.put(x, 68, -22, "barrel[facing=south]")
        site.put(x, 69, -22, "hay_block")
    site.put(-14, 68, -22, "crafting_table")
    site.put(-15, 68, -22, "smoker[facing=south]")
    site.put(-22, 68, -19, "composter")
    site.put(-14, 68, -17, "cauldron")
    site.box((-21, 68, -17), (-20, 68, -17), stair("spruce", "south"))
    site.put(-20, 68, -19, RAIL)
    site.put(-20, 69, -19, "spruce_pressure_plate")
    # 单独加建饲料棚，让屋顶有高低两层
    for z in range(-22, -13):
        for x in range(-27, -24):
            y = 71 + (x + 27) // 2
            tile = "waxed_weathered_cut_copper"
            if x % 2 == 1:
                tile = stair(tile, "east")
            site.put(x, y, z, tile)
        site.put(-26, 70, z, "spruce_log[axis=z]")
    for z in (-22, -15):
        site.pillar(-26, z, 68, 70, POST)
    for z in range(-21, -17):
        site.put(-25, 68, z, "hay_block")
        site.put(-24, 68, z, "hay_block")
    for x in range(-23, -9):
        site.put(x, 68, -10, RAIL)
        site.put(x, 68, 0, RAIL)
    for z in range(-10, 1):
        site.put(-23, 68, z, RAIL)
        site.put(-10, 68, z, RAIL)
    for x in (-19, -18):
        site.put(x, 68, -10, "spruce_fence_gate[facing=south]")
    site.put(-23, 68, -4, "spruce_fence_gate[facing=west]")
    site.put(-17, 68, 0, "spruce_fence_gate[facing=south]")
    site.put(-13, 68, -7, "water_cauldron[level=3]")
    site.put(-14, 68, -7, "hay_block")
    for x in (-23, -10):
        for z in (-10, 0):
            site.put(x, 68, z, RAIL)
            site.put(x, 69, z, "lantern")


def handrail(site, x, height, z):
    """石栏杆每隔数格升起一盏铜杆灯"""
    site.put(x, height + 1, z, "stone_brick_wall")
    if abs(x) in (4, 10):
        site.put(x, height + 1, z, "chiseled_stone_bricks")
        site.put(x, height + 2, z, "waxed_copper_bars")
        site.put(x, height + 3, z, "lantern")


def stone_bridge(site):
    """两端各走四级台阶，正中桥洞留给船只通过"""
    for x in range(-12, 13):
        edge = abs(x)
        top = 70
        if edge >= 6:
            top = max(67, 70 - (edge - 4) // 2)
        facing = "west"
        if x < 0:
            facing = "east"
        bottom = top - 1
        if edge >= 3:
            bottom = top - 2
        if edge >= 5:
            bottom = max(61, 69 - (edge - 3) ** 2 // 2)
        if edge >= 8:
            bottom = 63
        for z in range(BRIDGE_Z - 2, BRIDGE_Z + 3):
            site.pillar(x, z, bottom, top, BASE)
            if abs(z - BRIDGE_Z) == 2:
                if edge in (3, 5, 6):
                    site.put(x, bottom, z, stair("stone_brick", facing, True))
                if edge in (7, 9):
                    site.put(x, 65, z, "mossy_stone_bricks")
                handrail(site, x, top, z)
            else:
                cover = "polished_andesite"
                if edge in (5, 7, 9):
                    cover = stair("stone_brick", facing)
                site.put(x, top, z, cover)
    for side in (-1, 1):
        for z in (7, 13):
            site.pillar(side * 7, z, 62, 67, "mossy_stone_bricks")
            site.put(side * 7, 68, z, "stone_brick_slab")


def beacon_tower(site):
    """沿塔外的楼梯登上观景台，顶层用染色玻璃包住冷光源"""
    x = TOWER_X
    z = TOWER_Z
    # 观景廊没有外墙，预留的通道同样不能让周围的树冠伸进来
    site.box((x - 3, 75, z - 3), (x + 3, 78, z + 3), "air")
    site.box((x - 2, 67, z - 2), (x + 2, 73, z + 2), BASE)
    for side in (-1, 1):
        for other in (-1, 1):
            site.pillar(x + 2 * side, z + 2 * other, 68, 73, "polished_andesite")
            site.pillar(x + 2 * side, z + 2 * other, 75, 78, RAIL)
            site.put(x + 2 * side, 78, z + 2 * other, POST)
    site.box((x - 3, 74, z - 3), (x + 3, 74, z + 3), "polished_andesite")
    for side in (-1, 1):
        site.box((x - 2, 75, z + 2 * side), (x + 2, 75, z + 2 * side), RAIL)
        site.box((x + 2 * side, 75, z - 2), (x + 2 * side, 75, z + 2), RAIL)
        site.put(x + side, 76, z, "blue_stained_glass")
    # 北侧留出面向塔心的柜门，取物时不用站到栏杆外面
    site.put(x, 76, z + 1, "cyan_stained_glass")
    site.put(x, 75, z - 2, "air")
    cabinet(site, TOWER, POST, POST, BEAM + "[axis=x]", "spruce_planks")
    site.put(x, 75, z, "blue_terracotta")
    site.put(x, 76, z, "sea_lantern")
    site.put(x, 77, z, "light_blue_stained_glass")
    site.put(x, 78, z, "cyan_stained_glass_pane")
    site.put(x, 77, z + 1, "light_blue_stained_glass_pane")
    for side in (-1, 1):
        site.put(x + 2 * side, 73, z + 3, "stone_brick_stairs[half=top,facing=north]")
        site.put(x + 2 * side, 74, z + 3, "chiseled_stone_bricks")
        site.put(x + 2 * side, 75, z + 3, "lantern")
    spire_roof(site, x, 79, z, 3)
    # 从西北角登塔，连续七级的高度差与平台齐平
    for step in range(7):
        row = z - 7 + step
        for column in (x - 4, x - 3):
            if step <= 3:
                site.pillar(column, row, 68, 67 + step, BASE)
            else:
                site.pillar(column, row, 68, 67 + step, "polished_andesite")
            site.put(column, 68 + step, row, stair("stone_brick", "south"))
            site.pillar(column, row, 69 + step, 75, "air")
    site.put(x - 2, 75, z, "air")
    site.put(x - 4, 74, z, "polished_andesite")
    site.put(x - 4, 75, z, RAIL)
    site.put(x - 3, 74, z, "polished_andesite")
    for step in (1, 2, 4, 5):
        row = z - 7 + step
        site.pillar(x - 5, row, 68, 68 + step, "mossy_stone_bricks")
        site.put(x - 5, 69 + step, row, RAIL)
    for step in (0, 3, 6):
        site.pillar(x - 5, z - 7 + step, 68, 68 + step, BEAM)
        site.put(x - 5, 69 + step, z - 7 + step, "lantern")
    # 塔前的石质压力板既能被玩家踩下，也能让铜背甲虫停在上面
    site.put(x + 3, 73, z, CHAIN)
    for side in (-1, 1):
        site.pillar(x + 2 * side, z + 2, 68, 71, "mossy_stone_bricks")
        site.put(x + side, 68, z + 3, "flowering_azalea")
    for row in (4, 6, 8):
        site.put(21, 67, row, "redstone_lamp")
        site.put(21, 68, row, "stone_pressure_plate")
    for offset in (-1, 0, 1):
        site.pillar(x + offset, z + 2, 69, 71, "mossy_stone_bricks")
        site.put(x + offset, 72, z + 2, "chiseled_stone_bricks")
    site.put(x, 71, z + 3, "spruce_planks")
    site.put(x, 70, z + 3, HANGING)
    site.put(x + 3, 72, z, HANGING)
