"""引电锻场的三座机柜、六片铜槽与分区门电路，生成时所有粉线都带盖板"""
from buildings.masonry import COPPER, DUST, LAMP, TRIM

TRACKS = (-14, 0, 14)
BOARD_ROW = -22
CONTROL_ROW = -20
FAR_LAMP = -17
LAMP_ROW = 20
SOURCE = "sapphirelogic:sapphire_block"
KEY = "sapphirelogic:sapphire_button[face=wall,facing=south,powered=false]"
PAD = "waxed_chiseled_copper"
READY = "waxed_copper_bulb[lit=true,powered=false]"
SOCKET = "waxed_exposed_chiseled_copper"
FRAME = "polished_blackstone_bricks"
SIDES = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}

# 以一条边路的中线为基准，列出北边回纹的各个转角。南边与另外一路由镜像得到
SCROLL = [
    (0, -17), (5, -17), (5, -8), (-1, -8), (-1, -12),
    (2, -12), (2, -14), (-4, -14), (-4, -5), (0, -5), (0, -3)
]
# 外侧的短回纹给近端异或门提供本列的信号
OUTER = [(16, -2), (20, -2), (20, 3), (17, 3), (17, 1), (15, 1)]
# 左右回纹各选六处嵌灯，后排和前排的同一位置互为镜像
SCROLL_LIGHTS = [(5, -16), (5, -8), (-1, -8), (2, -12), (-4, -14), (-4, -6)]
# 菱形环的右半边，沿两条中轴各翻折一次
DIAMOND = [
    (0, -15), (2, -15), (2, -13), (4, -13), (4, -11), (6, -11),
    (6, -7), (4, -7), (4, -5), (2, -5), (2, -3), (0, -3)
]


def circuits(site, vault):
    """后排接机柜，前排接中央的门阵。穹顶版和高炉版保留镜像回纹和不同的断点"""
    side = 1
    if vault:
        side = -1
    points = set()
    gaps = set()
    for column in TRACKS:
        controller(site, column, side)
        zone(points, column, side)
        gaps.add((column, break_row(column, vault)))
    junction(site, points)
    lay(site, points, gaps)
    for column in TRACKS:
        # 远端灯嵌在粉线下面，近端灯在入口一侧，沿途不会多出挡路的方块
        site.put(column, 1, FAR_LAMP, LAMP)
        site.put(column, 1, LAMP_ROW, TRIM)
        site.put(column, 2, LAMP_ROW, LAMP)
        for offset in (-1, 1):
            site.put(column + offset, 2, LAMP_ROW, "polished_blackstone_slab")
    markers(site, side)
    connections(site)


def markers(site, side):
    """每区六盏灯直接接收上方导线的电平，转角上的盖板仍能单独拆下"""
    for east in (-1, 1):
        for south in (-1, 1):
            for x, z in SCROLL_LIGHTS:
                column = east * (14 + side * x)
                site.put(column, 1, south * z, LAMP)
            for x, z in ((2, 13), (6, 9), (2, 5)):
                site.put(east * x, 1, south * z, LAMP)


def break_row(column, vault):
    """断点都在第一处分叉前，补上一格就能把机柜接到远端灯"""
    if column == 0:
        if vault:
            return -19
        return -18
    if vault:
        return -18
    return -19


def zone(points, column, side):
    """保留两排菱形和回纹，中间留出门电路的位置"""
    draw(points, [(0, CONTROL_ROW + 1), (0, -17)], column, 1, 1)
    draw(points, [(0, 17), (0, LAMP_ROW - 1)], column, 1, 1)
    if column == 0:
        for direction in (-1, 1):
            draw(points, DIAMOND, 0, direction, -1)
            draw(points, DIAMOND, 0, direction, 1)
        draw(points, [(0, -17), (0, -15)], 0, 1, 1)
        draw(points, [(0, 15), (0, 17)], 0, 1, 1)
        return
    direction = side
    if column < 0:
        direction = -side
    for south in (-1, 1):
        draw(points, SCROLL, column, direction, south)
    draw(points, [(0, 2), (0, 3)], column, 1, 1)


def junction(site, points):
    """左右各做一组或门，再让三个异或门分别控制靠入口的三个区域"""
    # 远中同时接两只内侧或门，远左和远右各接本侧的两只或门
    draw(points, [(-11, -3), (11, -3)], 0, 1, 1)
    for direction in (-1, 1):
        draw(points, [(13, -3), (15, -3)], 0, direction, 1)
        gate(site, 12 * direction, -3, "or_gate")
        gate(site, 16 * direction, -3, "or_gate")

        # 外侧或门只接本侧的输入，给两条路径相同的一刻延迟，避免换区时闪亮
        draw(points, OUTER, 0, direction, 1)
        draw(points, [(12, -2), (12, 1), (13, 1)], 0, direction, 1)
        draw(points, [(12, -1), (1, -1)], 0, direction, 1)
        gate(site, 14 * direction, 1, "xor_gate")

        # 近中横道从中央异或门引出，铜钩在回纹之间收尾
        draw(points, [(0, 1), (6, 1), (6, 4), (5, 4)], 0, direction, 1)

    # 只有一侧的内路带电时，中间的异或门才会接通
    gate(site, 0, -1, "xor_gate")
    draw(points, [(0, 0), (0, 3)], 0, 1, 1)


def gate(site, x, z, name):
    """每扇门的左右两侧接输入，正对入口的一面输出。转换区的门座与可拆的检修位分色"""
    if site.blocks[(x, 2, z)] != "air":
        raise ValueError("门电路占用了其他构件 " + str((x, z)))
    base = "waxed_weathered_chiseled_copper"
    if z == CONTROL_ROW:
        base = SOCKET
    site.put(x, 1, z, base)
    site.put(x, 2, z, "sapphirelogic:" + name + "[facing=south,powered=false]")


def draw(points, path, base, east, south):
    """逐段连接水平或竖直的转角，反向绘制时也包含两个端点"""
    for index in range(1, len(path)):
        start_x, start_z = path[index - 1]
        end_x, end_z = path[index]
        if start_x != end_x and start_z != end_z:
            raise ValueError("铜槽必须沿方格转弯")
        for x in range(min(start_x, end_x), max(start_x, end_x) + 1):
            for z in range(min(start_z, end_z), max(start_z, end_z) + 1):
                points.add((base + east * x, south * z))


def lay(site, points, gaps):
    """用深色石材衬出铜槽，转角嵌铜绿，断点露出带纹路的底板"""
    for x, z in sorted(points):
        for east, south in SIDES.values():
            if (x + east, z + south) not in points:
                edge = (x + east, 1, z + south)
                if site.blocks.get(edge) in ("polished_tuff", "tuff_bricks", "smooth_stone"):
                    site.put(x + east, 1, z + south, "deepslate_tiles")
        if (x, z) in gaps:
            site.put(x, 1, z, PAD)
            continue
        if site.blocks.get((x, 2, z)) != "air":
            raise ValueError("锻场线路被占用 " + str((x, z)))
        horizontal = (x - 1, z) in points or (x + 1, z) in points
        vertical = (x, z - 1) in points or (x, z + 1) in points
        surface = COPPER
        if horizontal and vertical:
            surface = "waxed_oxidized_cut_copper"
        site.put(x, 1, z, surface)
        site.put(x, 2, z, DUST)


def controller(site, column, side):
    """两只按钮都朝向场内，蓝钮接存储板的时钟端，橙钮接复位端"""
    seat = column + 2 * side
    for offset in range(-2, 4):
        site.put(column + offset * side, 1, CONTROL_ROW, FRAME)
    gate(site, column, CONTROL_ROW, "and_gate")
    site.put(column - side, 2, CONTROL_ROW, SOURCE)
    site.put(seat, 2, BOARD_ROW, "sapphirelogic:memory_cell[facing=south,powered=false]")
    site.put(seat, 2, BOARD_ROW - 1, SOURCE)

    # 输出先直走两格再拐向与门，避免复位按钮从侧面直接点亮输出线
    site.put(seat, 2, BOARD_ROW + 1, DUST)
    site.put(seat, 2, CONTROL_ROW, DUST)
    site.put(column + side, 2, CONTROL_ROW, DUST)
    for offset, color in ((1, "light_blue_concrete"), (-1, "orange_concrete")):
        x = seat + offset
        site.pillar(x, BOARD_ROW - 1, 2, 3, color)
        site.put(x, 2, BOARD_ROW, KEY)

    # 机罩两侧收边，按钮前方保持通畅，站在同一块地砖上就能操作两只按钮
    for offset in (-2, 2):
        site.pillar(seat + offset, BOARD_ROW - 1, 2, 3, FRAME)
        site.put(seat + offset, 4, BOARD_ROW - 1, PAD)
    for offset in (-1, 0, 1):
        site.put(seat + offset, 4, BOARD_ROW - 1, COPPER)
        site.put(seat + offset, 4, BOARD_ROW, COPPER)
        site.put(seat + offset, 5, BOARD_ROW, "waxed_oxidized_cut_copper_slab")
    # 灯嵌在机罩正中央，左右仍以橙、蓝衬底标出按钮，电源线和断点数量不变
    site.put(seat, 4, BOARD_ROW, READY)
    site.put(seat, 3, BOARD_ROW - 1, "waxed_copper_lantern")
    site.put(seat, 1, CONTROL_ROW + 1, TRIM)


def connections(site):
    """预先写好每个弯角的连接面，所有原有蓝晶粉都处于覆盖状态"""
    for point, block in site.blocks.items():
        if block != DUST:
            continue
        x, height, z = point
        states = ["covered=true", "powered=false"]
        for direction, offset in SIDES.items():
            neighbor = (x + offset[0], height, z + offset[1])
            material = site.blocks.get(neighbor, "air")
            if material.startswith("sapphirelogic:"):
                states.append(direction + "=side")
        site.blocks[point] = DUST + "[" + ",".join(states) + "]"
