"""核对两处自然地标的实体、电路和版本边界"""
import json
import math

from buildings import clockcourt, clockhand, clocktower, skyports
from buildings.masonry import DUST, LAMP, LEVER
from pipeline.validation import ROOT, check_member, check_resident, check_template
from worldgen.distribution import ROADS


def check_clock(archive, creatures, logic):
    """栈台在独立预览里保留灯路，巨像和逐光鳐只加载到完整模组"""
    rule = ROOT + "worldgen/structure/ruins/clock_court.json"
    template = ROOT + "structure/ruins/clock_court.nbt"
    for path in (rule, template):
        if (path in archive.namelist()) != creatures:
            raise ValueError("钟庭与安装版本不符 " + path)
    if logic:
        dock = skyports.sky_dock(creatures)
        check_template(archive, dock)
        for x in (-3, 3):
            check_line(dock, (x, 3, 1), 0, -1)
        if creatures:
            check_resident(dock, "beacon_ray")
        elif dock.occupants:
            raise ValueError("独立预览不应引用逐光鳐")
    if not creatures:
        return

    check_member(archive, ROADS, "clock_court")
    if json.loads(archive.read(rule))["biomes"] != clockcourt.BIOMES:
        raise ValueError("钟庭的群系与设计不符")
    arena = clockcourt.court()
    check_template(archive, arena, 64)
    check_display(arena)
    if len(arena.occupants) != 7 or arena.occupants[0].name != "sapphirelogic_resonance:pendulum_colossus":
        raise ValueError("钟庭必须有一尊巨像和六段铜指针")
    for part in arena.occupants[1:]:
        if part.name != "minecraft:block_display" or clockhand.MARK not in part.tags:
            raise ValueError("钟庭指针混入其他实体")
    if arena.occupants[0].point != (0.5, 2, 0.5):
        raise ValueError("巨像偏离钟盘中心")
    if arena.bounds()[0][1] != clockcourt.GROUND:
        raise ValueError("侧廊构件超出钟庭的地基")
    for turn, facing in enumerate(clockcourt.FACINGS):
        check_station(arena, turn, facing)
    verify_lights(arena)
    for values in arena.block_entities.values():
        if "LootTable" in values:
            raise ValueError("巨像的奖励不能提前放入箱子")
    for x in range(-4, 5):
        for z in range(-4, 5):
            for y in range(2, 14):
                if arena.blocks.get((x, y, z)) != "air":
                    raise ValueError("巨像的摆锤与钟庭重叠")
    print("Clock Court and Sky Dock verified")


def check_display(site):
    """十二个时标的灯、输出柱、输入柱和墙面拉杆必须面对同一方向"""
    row = clocktower.CLOCK_ROW
    line = (LAMP, clocktower.OUTPUT, clocktower.INPUT, clocktower.SWITCH, clocktower.CAP)
    for hour in range(12):
        angle = math.tau * hour / 12
        x = round(10 * math.sin(angle))
        y = 22 + round(10 * math.cos(angle))
        for depth, state in enumerate(line):
            point = (x, y, row + 1 - depth)
            if site.blocks.get(point) != state:
                raise ValueError("大钟接线错位 " + str(point))
    lower, upper = site.bounds()
    if upper[1] < 45 or lower[0] > -24 or upper[0] < 24:
        raise ValueError("钟庭的钟楼或廊柱缺失")


def check_station(site, turn, facing):
    """逐格检查四条控制线、数据和输出，确认所有脚下的蓝晶粉都盖有绝缘板"""
    parts = {
        (-3, 0): clockcourt.PULSE,
        (3, 0): clockcourt.RESET,
        (0, 0): "sapphirelogic:memory_cell[facing=" + facing + ",powered=false]",
        (0, -3): "sapphirelogic:not_gate[facing=" + facing + ",powered=false]",
        (0, 1): LAMP,
        (-1, -2): LAMP
    }
    for side in (-2, -1, 1, 2):
        parts[(side, 0)] = clockcourt.COVERED
    for depth in (-2, -1):
        parts[(0, depth)] = clockcourt.COVERED
    for side in range(4):
        parts[(side, -4)] = clockcourt.COVERED
        parts[(3, -1 - side)] = clockcourt.COVERED
    for point, block in parts.items():
        x, z = clockcourt.socket(turn, point[0], point[1])
        if site.blocks.get((x, 2, z)) != block or site.blocks.get((x, 1, z), "air") == "air":
            raise ValueError("钟庭存储台的组件或支撑错误 " + str((x, 2, z)))


def verify_lights(site):
    """每个方向有三盏嵌地灯，灯下的蓝晶拉杆必须有完整的支撑"""
    for turn in range(4):
        for offset in (-1, 0, 1):
            x, z = clockcourt.rotate(offset, clockcourt.MARK_RADIUS, turn)
            if site.blocks[(x, 1, z)] != LAMP or site.blocks[(x, 0, z)] != LEVER:
                raise ValueError("拍灯与传动杆没有对齐 " + str((x, z)))
            if site.blocks.get((x, -1, z), "air") == "air":
                raise ValueError("拍灯开关缺少支撑 " + str((x, z)))


def check_line(site, origin, east, south):
    """从玩家拨动的拉杆向前检查一格粉线和一盏灯，确认下方有支撑"""
    x, y, z = origin
    for state in (LEVER, DUST, LAMP):
        if site.blocks[(x, y, z)] != state or site.blocks.get((x, y - 1, z), "air") == "air":
            raise ValueError("灯路缺件或悬空 " + site.name + " " + str((x, y, z)))
        x = x + east
        z = z + south
