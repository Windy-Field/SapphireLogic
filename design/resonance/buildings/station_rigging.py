"""末班站的四座索塔、阶梯桁架、双轨缆索、救援车和中轴电报厅"""
from buildings.masonry import BRICK, COPPER, DARK, GLASS, GOLD, GREEN, LIGHT, TEAL, TRIM
from buildings.station_hall import DECK, DESK, FRAME, GRATE, IRON, SIDES, UPPER
from buildings.timber import CHAIN, HANGING, stair

TOWER = 26
ROWS = (-14, 16)
CROWN = 30
STEEL = "polished_blackstone_bricks"
RIB = "waxed_cut_copper_slab"
LENS = "light_blue_stained_glass"
SHELL = "waxed_oxidized_cut_copper_slab"
STRUT = "stripped_dark_oak_log"
LETTERS = {
    "R": ("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
    "D": ("11110", "10001", "10001", "10001", "10001", "10001", "11110"),
    "U": ("10001", "10001", "10001", "10001", "10001", "10001", "01110")
}


def build(site):
    """主体全部按中轴成对装配，左右报台只有呼号和线路顺序不同"""
    for row in ROWS:
        for side in SIDES:
            pylon(site, side * TOWER, row)
        if row > 0:
            entry_span(site, row)
        else:
            span(site, row)
    for side in SIDES:
        gantry(site, side)
        gate_lamp(site, side * 10)
        cabin(site, side * 15, ROWS[0] + 2)
        code = "D"
        if side > 0:
            code = "U"
        signal_board(site, side * DESK, -8, code)
    terminal_hall(site)
    signal_board(site, 0, -19, "R")


def tier(site, east, row, height, reach, material):
    """铜檐四角各收进一格，让柱身、挑台和尖顶逐层错开"""
    site.box((east - reach, height, row - reach + 1), (east + reach, height, row + reach - 1), material)
    site.box((east - reach + 1, height, row - reach), (east + reach - 1, height, row + reach), material)


def pylon(site, east, row):
    """四根承力柱夹一根发光的配重井，塔冠有双挑檐和避雷针"""
    for height in range(DECK, 9):
        material = BRICK
        if height in (4, 8):
            material = GOLD
        tier(site, east, row, height, 4, material)
    site.pillar(east, row, 9, CROWN, LIGHT)
    for horizontal in SIDES:
        for depth in SIDES:
            column = east + 2 * horizontal
            along = row + 2 * depth
            site.pillar(column, along, 9, CROWN, STEEL)
            site.pillar(column + horizontal, along, 9, CROWN - 1, FRAME)
            site.pillar(column, along + depth, 9, CROWN - 1, GREEN)
            site.pillar(column, along + depth, 12, 17, TRIM)
            site.pillar(column, along + depth, 22, 26, TRIM)
            site.pillar(east + horizontal, row + depth, 9, CROWN, GLASS)
            for height in (10, 18, 21, 27):
                site.put(column + horizontal, height, along, LIGHT)
                site.put(column, height, along + depth, LIGHT)
        site.pillar(east + horizontal, row, 9, CROWN, GLASS)
        site.pillar(east, row + horizontal, 9, CROWN, GLASS)
    # 所有竖柱完成后再搭交叉梁，避免后搭的右柱盖住一侧的铜梁端头
    for horizontal in SIDES:
        for height in (13, 23):
            for step in range(5):
                column = east + horizontal * (step - 2)
                site.put(column, height + step, row - 2, COPPER)
                site.put(column, height + step, row + 2, COPPER)
    for height in (9, 19, 28):
        tier(site, east, row, height, 4, DARK)
        tier(site, east, row, height + 1, 4, COPPER)
        tier(site, east, row, height + 2, 3, FRAME)
    roof(site, east, row)
    buttresses(site, east, row)
    site.pillar(east, row, 36, 37, LIGHT)
    site.put(east, 38, row, COPPER)
    site.put(east, 39, row, "lightning_rod[facing=up]")
    for side in SIDES:
        site.pillar(east + 4 * side, row, 30, 32, STEEL)
        site.put(east + 4 * side, 33, row, LIGHT)


def roof(site, east, row):
    """塔顶的铜脊沿四面下垂，暗色角梁挑出灯笼与半砖飞檐"""
    for offset in range(5):
        reach = 5 - offset
        height = CROWN + 1 + offset
        tier(site, east, row, height, reach, GREEN)
        for side in SIDES:
            site.put(east + reach * side, height, row, COPPER)
            site.put(east, height, row + reach * side, COPPER)
            if offset == 2:
                site.put(east + reach * side, height, row, LIGHT)
                site.put(east, height, row + reach * side, LIGHT)
            for depth in SIDES:
                x = east + reach * side
                z = row + reach * depth
                site.put(x, height, z, GOLD)
                if offset == 0:
                    site.put(x, height + 1, z, RIB)
                    site.put(x, height - 1, z, DARK)
                    site.put(x, height - 2, z, CHAIN)
                    site.put(x, height - 3, z, HANGING)
                    site.put(x - side, height - 1, z, FRAME)
                    site.put(x, height - 1, z - depth, FRAME)


def buttresses(site, east, row):
    """塔座正面凹入一格形成盲拱，角上的铜箍连接上下两层柱脚"""
    for side in SIDES:
        for depth in SIDES:
            site.pillar(east + 3 * side, row + 4 * depth, DECK, 8, IRON)
            site.pillar(east + 4 * side, row + 3 * depth, DECK, 8, IRON)
            for y in (3, 7, 12, 18, 22, 27):
                site.put(east + 3 * side, y, row + 3 * depth, COPPER)
        for column in range(-2, 3):
            x = east + column
            edge = row + side * 4
            ceiling = 8 - abs(column)
            site.pillar(x, edge, 3, ceiling, DARK)
            site.put(x, ceiling, edge, FRAME)
            if abs(column) == 1:
                site.pillar(x, edge, 4, 6, "chiseled_tuff_bricks")
        site.pillar(east, row + side * 4, 4, 6, LIGHT)
        site.pillar(east, row + side * 5, 4, 6, GRATE)
        for height in (15, 25):
            site.put(east, height, row + 3 * side, COPPER)
            site.put(east, height - 1, row + 3 * side, HANGING)


def entry_span(site, row):
    """入口上方的一对悬梁从塔冠向中间缓降，横梁上挂着两翼和蓝晶站徽"""
    for east in range(-22, 23):
        column = abs(east)
        drop = column * column // 80
        height = 25 + drop
        site.box((east, height - 1, row - 1), (east, height, row + 1), STEEL)
        site.put(east, height + 1, row, COPPER)
        site.put(east, height, row + 1, GREEN)
        site.put(east, height - 1, row + 1, GOLD)
        for edge in SIDES:
            site.put(east, height + 1, row + edge, SHELL)
        if column % 4 == 0:
            site.pillar(east, row + 1, height - 1, height + 1, COPPER)
            site.put(east, height, row + 2, LIGHT)
            if column > 5:
                site.pillar(east, row, height - 4, height - 2, CHAIN)
                site.put(east, height - 5, row, HANGING)
        if 5 <= column <= 18:
            for band in range(3):
                if column > 18 - band * 3:
                    continue
                feather = 24 + column // 3 - band * 2
                site.put(east, feather, row + 2, FRAME)
                site.put(east, feather + 1, row + 2, RIB)
                if column == 18 - band * 3:
                    site.put(east, feather, row + 2, LIGHT)
    crest(site, row + 3, 25)


def crest(site, row, center):
    """黑色衬板隔开铜框和发光的切角蓝晶，正反两面都能看到轮廓"""
    for east in range(-6, 7):
        for rise in range(-6, 7):
            distance = abs(east) + abs(rise)
            if distance > 6:
                continue
            y = center + rise
            site.put(east, y, row, DARK)
            if distance == 6:
                site.put(east, y, row, COPPER)
            elif distance == 5:
                site.put(east, y, row + 1, GOLD)
            elif distance == 4:
                site.put(east, y, row + 1, TEAL)
            elif distance <= 2:
                site.put(east, y, row + 1, LIGHT)
                site.put(east, y, row + 2, LENS)
                if distance <= 1:
                    site.put(east, y, row + 3, GLASS)
        if abs(east) in (3, 6):
            site.box((east, center - 1, row - 2), (east, center, row - 1), IRON)
    site.pillar(0, row, center - 9, center - 7, CHAIN)
    site.put(0, center - 10, row, HANGING)


def gate_lamp(site, east):
    """入口两侧的检修灯塔夹住主门，灯光透过格栅照在台阶上"""
    row = 23
    tier(site, east, row, DECK, 2, IRON)
    tier(site, east, row, 3, 2, GOLD)
    for height in (4, 5, 6):
        tier(site, east, row, height, 1, DARK)
        site.put(east, height, row + 1, FRAME)
    for side in SIDES:
        site.pillar(east + side, row + 1, 4, 9, TEAL)
        site.pillar(east + side, row - 1, 4, 9, TEAL)
    for height in (7, 8, 9):
        tier(site, east, row, height, 1, LIGHT)
        site.put(east, height, row + 1, GRATE)
        site.put(east, height, row - 1, GRATE)
    tier(site, east, row, 10, 1, COPPER)
    site.put(east, 11, row, GREEN)
    site.put(east, 12, row, "lightning_rod[facing=up]")


def span(site, row):
    """双索在中央下垂，塔脚上方用三角桁架承托悬挂的灯列和缆车"""
    for east in range(-22, 23):
        column = abs(east)
        height = 23 + max(0, column - 10) // 2
        lower = 20 + max(0, column - 14) // 2
        site.put(east, height, row, DARK)
        site.put(east, height + 1, row, COPPER)
        site.put(east, lower, row, FRAME)
        site.put(east, lower + 1, row, STEEL)
        if column % 5 == 0:
            site.pillar(east, row, lower + 1, height, GOLD)
            site.put(east, lower - 1, row, LIGHT)
            site.put(east, lower - 2, row, HANGING)
        diagonal = column % 8
        if diagonal > 4:
            diagonal = 8 - diagonal
        site.put(east, lower + diagonal, row + 1, COPPER)
        for side in SIDES:
            sag = column * column // 75
            site.put(east, 23 + sag, row + side * 2, "iron_chain[axis=x]")
            if column % 5 == 0:
                site.put(east, 23 + sag, row + side * 2, IRON)
                site.pillar(east, row + side * 2, lower + 1, 22 + sag, CHAIN)
                site.put(east, lower, row + side, GOLD)
                site.put(east, lower, row + side * 2, COPPER)
    for east in range(-4, 5):
        site.pillar(east, row, 20, 25 - abs(east), TEAL)
        site.put(east, 25 - abs(east), row, GOLD)
        site.put(east, 20 + abs(east), row + 1, LIGHT)


def gantry(site, side):
    """两塔之间是镂空的纵向栈道，落下的短链标出五格一节的跨度"""
    column = side * TOWER
    for row in range(-10, 13):
        for edge in SIDES:
            site.put(column + edge, 20, row, GOLD)
            site.put(column + edge, 21, row, FRAME)
        site.put(column, 20, row, GRATE)
        if (row - 1) % 5 == 0:
            site.pillar(column, row, 17, 19, CHAIN)
            site.put(column, 16, row, HANGING)
            site.put(column - side * 2, 20, row, LIGHT)


def cabin(site, east, row):
    """两辆空车停在同一高度，车底有纵梁和踏板，车顶用双吊架扣住钢索"""
    for side in SIDES:
        post = east + side * 2
        site.pillar(post, row, 18, 23 + post * post // 75, CHAIN)
        site.put(post, 18, row, DARK)
        site.put(post, 17, row, COPPER)
        site.box((post, 11, row - 1), (post, 11, row + 1), DARK)
    site.box((east - 3, 12, row - 1), (east + 3, 12, row + 1), GREEN)
    site.box((east - 3, 13, row - 1), (east + 3, 15, row + 1), LENS)
    site.box((east - 2, 13, row), (east + 2, 15, row), "air")
    site.box((east - 3, 16, row - 1), (east + 3, 16, row + 1), GOLD)
    site.box((east - 3, 17, row - 2), (east + 3, 17, row + 2), SHELL)
    for side in SIDES:
        for offset in (-3, 0, 3):
            site.pillar(east + offset, row + side, 13, 15, STRUT)
            site.put(east + offset, 12, row + side, LIGHT)
        site.put(east, 13, row + side * 2, RIB)
    site.put(east, 15, row, HANGING)


def signal_board(site, east, row, letter):
    """三座高台的呼号分别用五乘七方灯表示，实际发报仍由下方线路完成"""
    for side in SIDES:
        site.pillar(east + 4 * side, row, UPPER + 1, 17, IRON)
        site.pillar(east + 4 * side, row + 1, 9, 16, FRAME)
        for height in (9, 16):
            site.put(east + 4 * side, height, row + 1, GOLD)
    site.box((east - 3, 10, row), (east + 3, 18, row), DARK)
    site.box((east - 4, 18, row), (east + 4, 18, row), COPPER)
    site.box((east - 4, 19, row - 1), (east + 4, 19, row + 1), SHELL)
    for line, tiles in enumerate(LETTERS[letter]):
        for offset, lit in enumerate(tiles):
            if lit == "1":
                site.put(east - 2 + offset, 17 - line, row + 1, LIGHT)


def terminal_hall(site):
    """中间的电报厅留出敞开的办公室，七层退台顶上是一枚悬空的切面蓝晶"""
    site.box((-12, DECK, -25), (12, 9, -19), STEEL)
    site.box((-11, DECK, -24), (11, 5, -17), "air")
    site.box((-11, 6, -24), (11, 6, -17), IRON)
    for side in SIDES:
        for column in (4, 8, 12):
            east = side * column
            site.pillar(east, -17, DECK, 5, FRAME)
            site.pillar(east, -16, DECK, 5, IRON)
            site.put(east, 3, -16, GOLD)
            site.put(east, 5, -16, LIGHT)
        for column in (5, 6, 7, 9, 10, 11):
            east = side * column
            site.pillar(east, -17, DECK, 5, GLASS)
            site.pillar(east, -21, DECK, 6, LIGHT)
            site.put(east, 5, -17, COPPER)
        site.pillar(2 * side, -22, 6, 8, CHAIN)
        site.put(2 * side, 5, -22, HANGING)
    site.box((-12, 9, -20), (12, 9, -19), COPPER)
    for step in range(7):
        reach = 13 - step
        height = 10 + step
        site.box((-reach, height, -25), (reach, height, -21), GREEN)
        site.box((-reach, height, -20), (reach, height, -20), SHELL)
        for side in SIDES:
            site.put(reach * side, height, -20, COPPER)
            site.put(side * (7 - step), height, -19, GOLD)
            site.put(side * (6 - step), height, -19, LIGHT)
    for step in range(6):
        for side in SIDES:
            column = (5 - step) * side
            site.put(column, 10 + step, -19, DARK)
            if abs(column) > 2:
                site.put(column, 10 + step, -18, RIB)
            site.put((11 - step) * side, 10 + step, -20, COPPER)
    for column in (-3, -1, 1, 3):
        site.pillar(column, -24, DECK, 8, FRAME)
        site.pillar(column, -23, 4, 6, TRIM)
    site.box((-2, 4, -24), (2, 6, -24), GLASS)
    site.box((-2, 4, -25), (2, 6, -25), LIGHT)
    for side in SIDES:
        site.pillar(3 * side, -16, 4, 5, COPPER)
        site.put(2 * side, 5, -16, stair("polished_tuff", "north", True))
    for rise in range(-4, 5):
        width = (5 - abs(rise)) // 2
        for east in range(-width, width + 1):
            span = width - abs(east)
            site.box((east, 21 + rise, -20 - span), (east, 21 + rise, -20 + span), LENS)
            site.put(east, 21 + rise, -20, LIGHT)
    for side in SIDES:
        for step in range(5):
            site.pillar(side * (3 + step), -20, 17, 19 + step, FRAME)
            site.put(side * (3 + step), 20 + step, -20, COPPER)
            site.put(side * (3 + step), 21 + step, -20, LIGHT)
