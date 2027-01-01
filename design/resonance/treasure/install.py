"""补齐旧试玩地图里的空位置，并用真实蓝晶灯发放单次终点奖励"""
from pipeline import notices
from pipeline.arrival import function, PREFIX
from worldgen.relief import WORLD_ID
from treasure.survey import SURVEY
from treasure.expedition import COTTAGES, SKY, WATERWORKS, WORKSHOP
from treasure.rewards import ARCHIVE, FINALE, OBSERVATORY, RELAY, STATIONS, VALLEY

STATION = "sapphirelogic:tide_station"
SOLVED = "sapphirelogic:resonance_rewards"
REPLY = PREFIX + "treasure/reply"

# 早期地图还没写入首次补给标记，旧位置有东西时不能在新位置重复发放
EARLIER = {
    "mill": (17, 73, -15), "lodge": (-21, 68, -21), "tower": (15, 75, 21),
    "mill_annex": (25, 68, -13), "relay": (-5, 1, 7), "archive": (-5, 1, -6),
    "observatory": (6, 1, 4)
}


def export(pack):
    """原版没有蓝晶器件，也不加载浮岛箱子"""
    boxes = VALLEY + SURVEY + [WORKSHOP] + COTTAGES
    if pack.with_logic:
        boxes.extend(STATIONS)
        boxes.extend(SKY)
    if pack.addon:
        boxes.append(WATERWORKS)
    for chest in boxes:
        chest.write(pack)
    positions = []
    for chest in VALLEY + [WORKSHOP]:
        positions.append((chest, (0, 0, 0)))
    update_old_world(pack, "echo_vale", positions)


def station_rewards(pack, deck, centers):
    """复用站区自身的坐标，野外同类建筑只含各自的普通箱"""
    positions = []
    for chest in (RELAY, ARCHIVE, OBSERVATORY):
        x, z = centers[chest.path]
        positions.append((chest, (x, deck, z)))
    update_old_world(pack, "tide_station", positions)

    # 灯亮后才放置箱子。记录第一次成功，玩家破坏箱子后也不会补发
    guard = "execute unless dimension " + WORLD_ID + " run return fail"
    ready = "execute unless data storage " + STATION + " ready run return fail"
    test = "execute unless block 0 " + str(deck + 1) + " -5 sapphirelogic:sapphire_lamp[lit=true] run return fail"
    claimed = "execute if data storage " + SOLVED + " {reply:1b} run return fail"
    place = "execute store success storage " + SOLVED + " reply byte 1 " + FINALE.command((0, deck, 0))
    function(pack, "treasure/reply", [
        guard, ready, test, claimed, place,
        "execute if data storage " + SOLVED + " {reply:1b} run title @a[distance=..90] actionbar " + notices.CLICK
    ])


def update_old_world(pack, name, positions):
    """只在已建好的站点首次重访时尝试一次，已放置过的容器不会被替换"""
    key = "sapphirelogic:" + name
    lines = [
        "execute unless dimension " + WORLD_ID + " run return fail",
        "execute unless data storage " + key + " ready run return fail",
        "execute if data storage " + key + " chests_v1 run return fail"
    ]
    for chest, offset in positions:
        conditions = "execute "
        if chest.path in EARLIER:
            x, y, z = EARLIER[chest.path]
            old = f"{x + offset[0]} {y + offset[1]} {z + offset[2]}"
            x, y, z = chest.point
            support = f"{x + offset[0]} {y + offset[1] - 1} {z + offset[2]}"
            conditions = conditions + f"if block {old} minecraft:air unless block {support} minecraft:air "
        lines.append(conditions + chest.command(offset))
    lines.append("data modify storage " + key + " chests_v1 set value 1b")
    function(pack, "treasure/" + name, lines)
