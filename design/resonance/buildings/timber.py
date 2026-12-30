"""河谷的原版木构建筑。坐标使用实际海拔，入口朝南"""
from worldgen.relief import BANK_Y

WOOD = "spruce_planks"
BEAM = "dark_oak_log"
POST = "stripped_spruce_log"
PLASTER = "calcite"
BASE = "stone_bricks"
ROOF = "waxed_oxidized_cut_copper"
EDGE = "waxed_weathered_cut_copper"
RIDGE = "dark_prismarine"
RAIL = "spruce_fence"
GLASS = "light_blue_stained_glass_pane"
CHAIN = "waxed_copper_chain"
HANGING = "lantern[hanging=true]"
FLOOR = BANK_Y
STOREY_HEIGHT = 5
STAIR_CLEARANCE = 3


def stair(material, facing, upper=False):
    """楼梯朝向高的一侧，倒放时可以做拱券或屋檐"""
    half = "bottom"
    if upper:
        half = "top"
    return material + "_stairs[facing=" + facing + ",half=" + half + "]"


def beam(site, first, last, block=BEAM):
    """根据两个端点确定横梁的木纹方向"""
    axis = "x"
    if first[0] == last[0]:
        axis = "z"
    site.box(first, last, block + "[axis=" + axis + "]")


def entrance(site, x, z):
    """门前留出两级高的通道，横梁下挂一对门灯"""
    for height in range(1, 4):
        site.put(x, FLOOR + height, z, "air")
    for side in (-1, 1):
        site.pillar(x + side, z, FLOOR + 1, FLOOR + 3, POST)
        site.put(x + side, FLOOR + 4, z + 1, BEAM)
        site.put(x + side, FLOOR + 3, z + 1, HANGING)
    site.put(x, FLOOR + 4, z, BEAM)


def canopy(site, x, z, width):
    """门廊沿街伸出三格，檐下保留足够的通行高度"""
    for side in (-1, 1):
        column = x + side * width
        site.put(column, 68, z + 3, "stone_brick_wall")
        site.pillar(column, z + 3, 69, 70, RAIL)
    beam(site, (x - width, 71, z + 3), (x + width, 71, z + 3))
    for offset in range(1, 5):
        height = 72
        cover = ROOF + "_slab"
        if offset == 1:
            height = 73
        if offset == 2:
            cover = ROOF
        if offset == 4:
            height = 71
            cover = stair(EDGE, "north")
        for column in range(x - width - 1, x + width + 2):
            if site.blocks.get((column, height, z + offset), "air") == "air":
                site.put(column, height, z + offset, cover)


def spire_roof(site, x, y, z, radius):
    """四坡攒尖顶，边缘用不同氧化程度的铜楼梯收边"""
    for step in range(radius, 0, -1):
        level = y + radius - step
        material = ROOF
        if step == radius:
            material = EDGE
        site.box((x - step, level, z - step), (x + step, level, z + step), material)
        for offset in range(-step + 1, step):
            site.put(x + step, level, z + offset, stair(material, "west"))
            site.put(x - step, level, z + offset, stair(material, "east"))
            site.put(x + offset, level, z + step, stair(material, "north"))
            site.put(x + offset, level, z - step, stair(material, "south"))
    site.put(x, y + radius, z, ROOF)
    site.put(x, y + radius + 1, z, "waxed_lightning_rod[facing=up]")


class House:
    """在同一个木框架上组合屋顶、楼层、窗台和走廊"""

    def __init__(self, x, back, front, radius, floors):
        """横向以屋脊为中心，前后两端是山墙位置"""
        self.x = x
        self.back = back
        self.front = front
        self.radius = radius
        self.floors = floors
        self.eaves = FLOOR + STOREY_HEIGHT * floors
        self.left = x - radius
        self.right = x + radius

    def clear_rooms(self, site):
        """把室内和阁楼明确留空，后续种树时树冠就不会穿过山墙"""
        for x in range(self.left + 1, self.right):
            high = self.eaves + self.radius - abs(x - self.x)
            site.box((x, FLOOR + 1, self.back + 1), (x, high, self.front - 1), "air")

    def build(self, site):
        """从地基开始，再铺楼板和外墙，最后把屋脊封住"""
        self.clear_rooms(site)
        site.box((self.left, FLOOR - 2, self.back), (self.right, FLOOR, self.front), BASE)
        for floor in range(self.floors):
            y = FLOOR + floor * STOREY_HEIGHT
            self.level(site, y)
            self.windows(site, y)
        self.gables(site)
        self.roof(site)
        center = (self.front + self.back) // 2
        beam(site, (self.left + 1, self.eaves, center), (self.right - 1, self.eaves, center), POST)
        entrance(site, self.x, self.front)
        for floor in range(self.floors - 1):
            self.loft_stairs(site, FLOOR + floor * STOREY_HEIGHT)

    def level(self, site, y):
        """楼板和柱子保留木纹，浅色墙体嵌入深色梁柱之间"""
        site.box((self.left, y, self.back), (self.right, y, self.front), WOOD)
        center = (self.front + self.back) // 2
        for z in (self.front, self.back):
            site.box((self.left, y + 1, z), (self.right, y + 4, z), PLASTER)
            for x in (self.left, self.x - 1, self.x + 1, self.right):
                site.pillar(x, z, y, y + 4, BEAM)
            beam(site, (self.left, y + 5, z), (self.right, y + 5, z))
        for x in (self.left, self.right):
            site.box((x, y + 1, self.back + 1), (x, y + 4, self.front - 1), PLASTER)
            site.pillar(x, center, y, y + 4, BEAM)
            beam(site, (x, y + 5, self.back), (x, y + 5, self.front))
        if y == FLOOR:
            for z in (self.front, self.back):
                site.box((self.left, y, z), (self.right, y, z), BASE)
        for side in (-1, 1):
            x = self.x + 2 * side
            site.put(x, y + 5, center, WOOD)
            site.put(x, y + 4, center, HANGING)

    def windows(self, site, y):
        """窗外有遮雨板和花盆，窗内用灯笼照亮房间"""
        for side in (-1, 1):
            x = self.x + side * (self.radius - 2)
            for z in (self.back, self.front):
                site.pillar(x, z, y + 2, y + 3, GLASS)
                site.put(x, y + 1, z, POST)
            site.put(x, y + 1, self.front + 1, "spruce_slab[type=top]")
            site.put(x, y + 2, self.front + 1, "potted_cornflower")
            site.put(x, y + 4, self.front + 1, "spruce_trapdoor[half=top]")
            wall = self.x + self.radius * side
            for z in (self.front - 2, self.back + 2):
                site.pillar(wall, z, y + 2, y + 3, GLASS)
                site.put(wall, y + 1, z, POST)
                site.put(wall + side, y + 4, z, "spruce_trapdoor[half=top]")

    def gables(self, site):
        """屋顶下的三角墙露出木框，中心嵌一盏暖色小窗"""
        for z in (self.front, self.back):
            for offset in range(-self.radius, self.radius + 1):
                x = self.x + offset
                high = self.eaves + self.radius - abs(offset)
                site.pillar(x, z, self.eaves + 1, high, PLASTER)
                site.put(x, high, z, BEAM)
            site.pillar(self.x, z, self.eaves + 1, self.eaves + self.radius, BEAM)
            site.put(self.x, self.eaves + 2, z, "ochre_froglight")
            for side in (-1, 1):
                site.put(self.x + side, self.eaves + 2, z, "spruce_trapdoor[open=true,facing=north]")

    def roof(self, site):
        """整坡使用铜楼梯，两端做深色包边，屋脊两头露出木梁"""
        ridge = self.eaves + self.radius + 1
        for z in range(self.back - 1, self.front + 2):
            site.put(self.x, ridge, z, RIDGE)
            site.put(self.x, ridge + 1, z, "dark_prismarine_slab")
            for side in (-1, 1):
                facing = "west"
                if side < 0:
                    facing = "east"
                for offset in range(1, self.radius + 2):
                    x = self.x + offset * side
                    y = ridge - offset
                    tile = ROOF
                    if z < self.back or z > self.front or offset == self.radius + 1:
                        tile = EDGE
                    site.put(x, y, z, stair(tile, facing))
                    # 山墙木框已经托住屋瓦，只在空着的地方补檐底
                    below = site.blocks.get((x, y - 1, z), "air")
                    if 1 < offset <= self.radius and below == "air":
                        site.put(x, y - 1, z, WOOD)
        for z in (self.back - 1, self.front + 1):
            site.put(self.x, ridge + 1, z, POST)

    def loft_stairs(self, site, floor):
        """两列木梯共用楼梯口，玩家迈向下一级时身体仍有一部分在前一格"""
        ceiling = floor + STOREY_HEIGHT
        for step in range(STOREY_HEIGHT):
            x = self.left + 2 + step
            height = floor + 1 + step
            for z in (self.back + 1, self.back + 2):
                site.pillar(x, z, floor + 1, height - 1, WOOD)
                site.put(x, height, z, stair("spruce", "east"))
                # 踏步上方留三格净空，最高一级本身嵌入楼板，不能挖掉
                if height < ceiling and ceiling - height <= STAIR_CLEARANCE:
                    site.put(x, ceiling, z, "air")
