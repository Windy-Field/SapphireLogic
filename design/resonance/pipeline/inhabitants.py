"""把自然村的住户和潮汐站的定位标记写成原版结构实体"""
import math
import struct

from pipeline.structure import field, integer, sequence, string, vector


class Occupant:
    """位置相对建筑原点。入驻时原版会同时旋转方块、实体坐标和视线"""

    def __init__(self, name, point, angle=0, supplies=(), tags=()):
        """实体类型、出生点、朝向、初始物品与用途标签"""
        self.name = name
        self.point = point
        self.angle = angle
        self.supplies = supplies
        self.tags = tags

    def encode(self, low):
        """方块位置用于分区，精确位置保留站在半砖上的高度"""
        coords = []
        blocks = []
        for axis in range(3):
            offset = self.point[axis] - low[axis]
            coords.append(struct.pack(">d", offset))
            blocks.append(math.floor(offset))
        entry = sequence(6, "pos", coords)
        entry = entry + vector("blockPos", blocks)
        return entry + field(10, "nbt", self.details()) + b"\x00"

    def details(self):
        """每次放置由游戏分配新身份，避免不同村庄出现相同的实体编号"""
        body = field(8, "id", string(self.name))
        body = body + field(1, "PersistenceRequired", b"\x01")
        body = body + sequence(5, "Rotation", [struct.pack(">f", self.angle), struct.pack(">f", 0)])
        if self.supplies:
            items = []
            for name, amount in self.supplies:
                item = field(8, "id", string("minecraft:" + name))
                item = item + field(3, "count", integer(amount))
                items.append(item + b"\x00")
            body = body + sequence(10, "Inventory", items)
        if self.tags:
            labels = []
            for name in self.tags:
                labels.append(string(name))
            body = body + sequence(8, "Tags", labels)
        return body + b"\x00"
