"""用共用转轴的原版方块展示实体拼出铜指针，不需要在大钟上反复拆放方块"""
import struct

from pipeline.inhabitants import Occupant
from pipeline.structure import field, integer, sequence, string

MARK = "sapphirelogic.clock_hand"
PIN = "sapphirelogic.clock_pin"
DURATION = 0


def assemble(site, height, row):
    """指针由深色包边、铜条、箭头和轮毂构成。正面朝南时，局部 X 轴指向钟面内侧"""
    pivot = (0.5, height + 0.5, row + 3.4)
    parts = [
        HandPart(pivot, "polished_blackstone", -1.8, 10.1, 0.79, 0.4, 0),
        HandPart(pivot, "waxed_cut_copper", -1.6, 9.7, 0.39, 0.15, -0.21),
        HandPart(pivot, "waxed_exposed_cut_copper", 6.9, 1.38, 1.3, 0.54, 0),
        HandPart(pivot, "gold_block", 8.28, 0.68, 0.63, 0.44, 0),
        HandPart(pivot, "dark_prismarine", -0.83, 1.66, 1.66, 0.78, 0),
        HandPart(pivot, "diamond_block", -0.43, 0.86, 0.86, 0.32, -0.42)
    ]
    parts[-1].tags = (MARK, PIN)
    site.occupants.extend(parts)


class HandPart(Occupant):
    """零件沿指针中线安装，翻转半圈后以自身中心对称，跨过三点和九点时不必倒转模型"""

    def __init__(self, pivot, block, start, length, width, depth, recess):
        """起点沿指针方向量取，负值表示轴心另一边的配重"""
        center = (pivot[0], pivot[1] + start + length / 2, pivot[2] - recess)
        super().__init__("minecraft:block_display", center, -90, tags=(MARK,))
        self.material = "minecraft:" + block
        self.scale = (depth, length, width)
        self.offset = (-depth / 2, -length / 2, -width / 2)

    def details(self):
        """只写入初始形状，后续每拍只同步位置和朝向，不创建新的实体"""
        body = super().details()[:-1]
        body = body + field(8, "block_state", string(self.material))
        transform = floats("translation", self.offset)
        transform = transform + floats("scale", self.scale)
        transform = transform + floats("left_rotation", (0, 0, 0, 1))
        transform = transform + floats("right_rotation", (0, 0, 0, 1))
        body = body + field(10, "transformation", transform + b"\x00")
        body = body + field(3, "teleport_duration", integer(DURATION))
        body = body + field(5, "view_range", struct.pack(">f", 2.0))
        return body + b"\x00"


def floats(name, values):
    """三维坐标和四元数都按原版要求保存为浮点数列表"""
    parts = []
    for value in values:
        parts.append(struct.pack(">f", value))
    return sequence(5, name, parts)
