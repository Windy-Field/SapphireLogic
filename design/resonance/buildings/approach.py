"""山坡建筑共用的入口台阶和栏杆"""
from buildings.timber import BASE, POST, RAIL, stair

SIDES = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
SUPPORTS = (POST, "polished_tuff", "polished_diorite", "chiseled_stone_bricks",
            "dark_oak_wood", "spruce_planks", "waxed_weathered_cut_copper")
FOOT = -4
TREAD = "stone_brick"


def approach(site, landing, height, width, direction, foot=FOOT):
    """从门前向外放逐级降低的石阶，最后一级到达地形适配器使用的地基高度"""
    facing = "north"
    if direction < 0:
        facing = "south"
    length = height - foot
    for step in range(length + 1):
        z = landing + step * direction
        y = height - step
        site.box((-width, y + 1, z), (width, height + 5, z), "air")
        site.box((-width, foot, z), (width, y - 1, z), BASE)
        site.box((-width, y, z), (width, y, z), stair(TREAD, facing))
        for x in (-width - 1, width + 1):
            site.pillar(x, z, foot, y, "polished_andesite")
            site.put(x, y + 1, z, "stone_brick_slab")
            if step in (0, length):
                site.put(x, y + 1, z, "chiseled_tuff_bricks")
                site.put(x, y + 2, z, "lantern")


def railings(site):
    """拼图使用模板保存的连接状态。先接好木栏和矮墙，再让游戏一起旋转"""
    for point, block in site.blocks.items():
        if block != RAIL and not block.endswith("_wall"):
            continue
        x, y, z = point
        sides = []
        for facing, delta in SIDES.items():
            neighbor = site.blocks.get((x + delta[0], y, z + delta[1]), "air")
            material = neighbor.partition("[")[0]
            if block == RAIL:
                if material.startswith(RAIL) or material in SUPPORTS:
                    sides.append(facing + "=true")
            elif material.endswith("_wall") or material in SUPPORTS:
                sides.append(facing + "=low")
        if sides:
            site.blocks[point] = block + "[" + ",".join(sides) + "]"
