"""在建筑的立柱、书架或岩层中留出三格宽的收纳位"""
from buildings.approach import SIDES


def alcove(site, point, facing, footing, sides, lintel, backing=None):
    """箱子放在两根立柱的正中，朝向决定哪一侧留给玩家站立"""
    x, y, z = point
    east, south = SIDES[facing]
    for offset in (-1, 0, 1):
        column = x + south * offset
        row = z - east * offset
        if backing:
            site.pillar(column - east, row - south, y, y + 2, backing)
        if offset != 0:
            site.put(column, y, row, footing)
            site.put(column, y + 1, row, sides)
        site.put(column, y + 2, row, lintel)


def cabinet(site, chest, footing, sides, lintel, backing=None):
    """围绕实际战利品位置搭柜子，留出箱盖后再放入唯一的容器"""
    alcove(site, chest.point, chest.facing, footing, sides, lintel, backing)
    chest.place(site)


def recess(site, chest):
    """在已有的实心柱脚或书墙中开出两格高的凹槽"""
    x, y, z = chest.point
    site.pillar(x, z, y, y + 1, "air")
    chest.place(site)


def pocket(site, chest, border):
    """将小岛补给箱降到地面以下，左右两块同材质的岩石标出位置"""
    x, y, z = chest.point
    site.put(x, y - 1, z, border)
    for side in (-1, 1):
        site.put(x + side, y, z, border)
    recess(site, chest)
