"""每座野外潮汐站只在自己的输出灯亮起时发放一次回信箱"""
import json

from pipeline import notices
from pipeline.arrival import PREFIX, function
from treasure.rewards import FINALE
from worldgen.relief import WORLD_ID

LAMP = (0, 1, -5)
STATION = "sapphirelogic.station"
ACTIVE = "sapphirelogic.lit"
OPENED = "sapphirelogic.answered"
PULSE = "station/listen"
PERIOD = 10
DIRECTIONS = [("0", "south"), ("90", "west"), ("-90", "east"), ("180", "north"), ("-180", "north")]


def local(point, rise=0):
    """原版局部坐标随标记一起旋转，左、上、前对应原图的三个坐标轴"""
    x, y, z = point
    return f"^{x - LAMP[0]} ^{y - LAMP[1] + rise} ^{z - LAMP[2]}"


def rim(site):
    """找出断环正面的海晶石，固定教学站和野外站共用同一圈灯"""
    points = []
    for point, block in site.blocks.items():
        x, y, z = point
        if z == LAMP[2] and y >= LAMP[1] and abs(x) <= 18 and block == "prismarine_bricks":
            points.append(point)
    return points


def switch_ring(pack, site):
    """只替换断环上仍然是原材料的格子，玩家改建过的方块保留"""
    on = []
    off = []
    for point in rim(site):
        pos = local(point)
        on.append(f"execute if block {pos} minecraft:prismarine_bricks run setblock {pos} minecraft:sea_lantern")
        off.append(f"execute if block {pos} minecraft:sea_lantern run setblock {pos} minecraft:prismarine_bricks")
    on.append("tag @s add " + ACTIVE)
    on.append("playsound minecraft:block.amethyst_block.chime block @a[distance=..60] ~ ~3 ~ 1.6 0.7")
    off.append("tag @s remove " + ACTIVE)
    function(pack, "station/illuminate", on)
    function(pack, "station/dim", off)


def reply(pack):
    """箱盖有空间才发放，记录跟随标记存档，拆箱后不会补发"""
    box = local(FINALE.point)
    lid = local(FINALE.point, 1)
    metadata = json.dumps(FINALE.metadata(), ensure_ascii=False, separators=(",", ":"))
    material = "minecraft:" + FINALE.block.partition("[")[0]
    lines = [
        f"execute unless block {box} minecraft:air run return fail",
        f"execute unless block {lid} minecraft:air run return fail"
    ]
    for yaw, facing in DIRECTIONS:
        block = material + "[facing=" + facing + "]"
        lines.append(f"execute if entity @s[y_rotation={yaw}] run setblock {box} {block}{metadata} keep")
    lines.append(f"execute unless block {box} {material} run return fail")
    lines.append("tag @s add " + OPENED)
    lines.append("title @a[distance=..75] actionbar " + notices.CLICK)
    function(pack, "station/reply", lines)


def export(pack, site):
    """定时只检查玩家附近已加载的标记，不读取远方区块或重复安排任务"""
    check = "block ~ ~ ~ sapphirelogic:sapphire_lamp[lit=true]"
    here = "execute in " + WORLD_ID + " if entity @a[distance=0..] "
    select = f"as @e[type=minecraft:marker,tag={STATION},distance=0..] at @s "
    nearby = "if entity @a[distance=..90] if loaded ^-18 ^ ^ if loaded ^18 ^ ^ "
    function(pack, PULSE, [
        f"schedule function {PREFIX}{PULSE} {PERIOD}t replace",
        here + select + nearby + "run function " + PREFIX + "station/sample"
    ], on_load=True)
    function(pack, "station/sample", [
        f"execute if {check} unless entity @s[tag={ACTIVE}] run function {PREFIX}station/illuminate",
        f"execute unless {check} if entity @s[tag={ACTIVE}] run function {PREFIX}station/dim",
        f"execute if {check} unless entity @s[tag={OPENED}] run function {PREFIX}station/reply"
    ])
    switch_ring(pack, site)
    reply(pack)
