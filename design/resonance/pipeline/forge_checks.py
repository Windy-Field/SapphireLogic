"""引电锻场的图纸和接线检查，区块加载后的行为另由实机测试覆盖"""
import json
from itertools import combinations

from buildings import forge_timer, foundry, foundry_wires
from buildings.masonry import DUST, LAMP
from pipeline.timer_checks import check_timers
from pipeline.validation import ROOT, check_member, check_resident, check_template
from worldgen.distribution import ROADS

FORGE = "ruins/induction_forge"
PANEL = foundry_wires.CONTROL_ROW
TRACKS = foundry_wires.TRACKS


def check_forge(archive, creatures):
    """两个厂房共用一条定位命令和同一份放线额度，普通预览不应装入挑战区"""
    rule = ROOT + "worldgen/structure/" + FORGE + ".json"
    pool = ROOT + "worldgen/template_pool/" + FORGE + ".json"
    prefix = ROOT + "structure/" + FORGE
    for path in (rule, pool, prefix + ".nbt", prefix + "_vault.nbt", prefix + "_timed.nbt",
                 prefix + "_vault_timed.nbt"):
        if (path in archive.namelist()) != creatures:
            raise ValueError("引电锻场与当前版本不符 " + path)
    if not creatures:
        return
    check_member(archive, ROADS, "induction_forge")
    if json.loads(archive.read(rule))["biomes"] != foundry.BIOMES:
        raise ValueError("锻场没有在指定的群系里生成")
    names = set()
    for entry in json.loads(archive.read(pool))["elements"]:
        if entry["weight"] > 0:
            names.add(entry["element"]["location"])
    if names != {"sapphirelogic:" + FORGE + "_timed", "sapphirelogic:" + FORGE + "_vault_timed"}:
        raise ValueError("自然生成时缺少一种锻场")
    kiln = check_floor(archive, False)
    vault = check_floor(archive, True)
    if len(kiln) != len(vault) or kiln == vault:
        raise ValueError("两种锻场应当用同样多的蓝晶粉，走线和断点位置要有区别")
    print("Induction Forge verified, dust per building:", len(kiln))


def check_floor(archive, vault):
    """检查场地大小、骑士起点、盖板和每条线路的维修位置，返回实际粉线坐标"""
    site = foundry.build(vault)
    check_template(archive, site, 64)
    check_resident(site, "copper_knight")
    check_template(archive, foundry.build(vault, timed=False), 64)
    if site.bounds() != ([-27, forge_timer.BOTTOM, -27], [27, 26, 28]):
        raise ValueError("锻场占地或原点发生了变化，请核对保护区和机柜位置")
    if site.occupants[0].point != (0.5, 2, 0.5):
        raise ValueError("骑士偏离了中路")
    check_clearance(site)
    wires = set()
    for point, state in site.blocks.items():
        if state.startswith("sapphirelogic:sapphire_lever"):
            raise ValueError("锻场里不应出现拉杆")
        if state.startswith(DUST):
            x, y, z = point
            if "covered=true" not in state:
                raise ValueError("锻场中有未绝缘的导线 " + str(point))
            if y < 0:
                # 待机时非门的输出仍有高电平，机房要检查的是主输出和计数位
                continue
            if "powered=false" not in state:
                raise ValueError("机柜还没启动，战斗区就通了电 " + str(point))
            if y != 2 or site.blocks.get((x, 1, z), "air") == "air":
                raise ValueError("锻场粉线偏离了地面 " + str(point))
            wires.add((x, z))
    side = 1
    if vault:
        side = -1
    check_timers(site, side)
    repaired = wires.copy()
    for x in TRACKS:
        check_cabinet(site, x, side)
        gap = foundry_wires.break_row(x, vault)
        if site.blocks[(x, 1, gap)] != foundry_wires.PAD or site.blocks[(x, 2, gap)] != "air":
            raise ValueError("断点的凿纹铜块被遮住了")
        repaired.add((x, gap))
    check_routes(site, wires, repaired, side)
    return wires


def check_clearance(site):
    """两条灯路之间保留六格净空，只允许分隔带上有避让用的石柱"""
    for x in range(-20, 21):
        for z in range(-19, 20):
            if abs(x) == 8 and z in (-15, 0, 15):
                continue
            for height in range(2, 8):
                state = site.blocks[(x, height, z)]
                if height == 2 and (state.startswith(DUST) or "_gate[" in state):
                    continue
                if state != "air":
                    raise ValueError("冲锋路线被挡 " + str((x, height, z)) + " " + state)


def check_cabinet(site, column, side):
    """两只按钮固定在同一面墙上，从场内沿铜槽走近时都能按到"""
    board = column + 2 * side
    row = foundry_wires.BOARD_ROW
    expected = forge_timer.post("down", "south", "blue_out")
    if site.blocks[(board, 4, row)] != foundry_wires.READY:
        raise ValueError("机柜中央缺少初始亮起的选区灯")
    if site.blocks[(board, 2, row)] != expected:
        raise ValueError("锻场的输出接头没有朝向地面线")
    for offset, color in ((1, "light_blue_concrete"), (-1, "orange_concrete")):
        x = board + offset
        button = "sapphirelogic:sapphire_button[face=wall,facing=south,powered=false]"
        if site.blocks[(x, 2, row)] != button or site.blocks[(x, 2, row - 1)] != color:
            raise ValueError("按钮没有安装在机柜正面，或底色与端口相反")
        for z in range(row + 1, PANEL + 2):
            if site.blocks[(x, 3, z)] != "air":
                raise ValueError("机柜正面的操作位置被挡住了")
    if site.blocks[(column, 2, PANEL)] != "sapphirelogic:and_gate[facing=south,powered=false]":
        raise ValueError("机柜缺少朝向场内的与门")
    if site.blocks[(column, 2, foundry_wires.LAMP_ROW)] != LAMP:
        raise ValueError("检修回路缺少入口灯")
    if site.blocks[(column, 1, foundry_wires.FAR_LAMP)] != LAMP:
        raise ValueError("检修回路缺少远端地灯")
    if not site.blocks[(column, 2, foundry_wires.FAR_LAMP)].startswith(DUST):
        raise ValueError("地灯上方没有导线")


def check_routes(site, wires, repaired, side):
    """沿实际粉线和门的左右触点验算所有修复组合，断开的回路不能从邻区借电"""
    sources = set()
    gates = {}
    for point, state in site.blocks.items():
        x, height, z = point
        if height < 0:
            continue
        if state == foundry_wires.SOURCE:
            sources.add((x, z))
        if "_gate[" in state:
            if height != 2 or "facing=south" not in state:
                raise ValueError("分区门的朝向有误 " + str(point))
            gates[(x, z)] = state.partition("[")[0]
    if len(gates) != 10 or len(sources) != 3:
        raise ValueError("机柜或分区门数量错误")
    for x, z in sources:
        for east, south in foundry_wires.SIDES.values():
            if (x + east, z + south) in repaired:
                raise ValueError("恒定电源直接接到了粉线 " + str((x, z)))
    # 额度只认地板里的维修标记，机罩和柱顶上的同种铜块不算
    markers = set()
    for point, state in site.blocks.items():
        x, height, z = point
        if height == 1 and state == foundry_wires.PAD:
            markers.add((x, z))
    if markers != repaired - wires or len(markers) != 3:
        raise ValueError("需要补齐的断点数与放线额度不一致")
    for amount in range(len(markers) + 1):
        for chosen in combinations(sorted(markers), amount):
            floor = wires.union(chosen)
            for column in TRACKS:
                light = simulate(floor, sources, gates, column, side)
                restored = (column, foundry_wires.FAR_LAMP) in light
                if restored != markers_in_column(chosen, column):
                    raise ValueError("断点和供电范围不符 " + str(column))
                check_zones(floor, light, column, restored)


def markers_in_column(markers, column):
    """返回本次修复的几个缺口里有没有所选的那一个"""
    for x, row in markers:
        if x == column:
            return True
    return False


def simulate(floor, sources, gates, column, side):
    """以一块存储板的输出作为起点，按从后排到入口的顺序经过三层门"""
    board = column + 2 * side
    light = connected(floor, (board, foundry_wires.BOARD_ROW + 1))
    for row in (PANEL, -3, -1, 1):
        contacts = light.union(sources)
        for point, gate in gates.items():
            x, z = point
            if z != row:
                continue
            left = (x - 1, z) in contacts
            right = (x + 1, z) in contacts
            if gate == "sapphirelogic:and_gate":
                on = left and right
            elif gate == "sapphirelogic:or_gate":
                on = left or right
            elif gate == "sapphirelogic:xor_gate":
                on = left != right
            else:
                raise ValueError("未知分区门 " + gate)
            if on:
                light.update(connected(floor, (x, z + 1)))
    return light


def check_zones(floor, light, column, restored):
    """检查三盏地灯和三盏入口灯，接通后的通电范围应在四分之一到一半之间"""
    if restored and not len(floor) <= len(light) * 4 <= 2 * len(floor):
        raise ValueError("超出供电范围 " + str((column, len(light), len(floor))))
    for x in TRACKS:
        far = restored and x == column
        near = restored and ((column == 0) != (x == 0))
        if ((x, foundry_wires.FAR_LAMP) in light) != far:
            raise ValueError("远端灯与机柜不符 " + str((column, x)))
        if ((x, foundry_wires.LAMP_ROW - 1) in light) != near:
            raise ValueError("入口灯分区错误 " + str((column, x)))


def connected(wires, start):
    """沿四个方向查找相连的粉线，在环路上每格只查一次"""
    visited = set()
    if start not in wires:
        return visited
    visited.add(start)
    todo = [start]
    while todo:
        x, z = todo.pop()
        for east, south in foundry_wires.SIDES.values():
            neighbor = (x + east, z + south)
            if neighbor in wires and neighbor not in visited:
                visited.add(neighbor)
                todo.append(neighbor)
    return visited
