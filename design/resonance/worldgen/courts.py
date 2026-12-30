"""谐振界高空的演算庭，与固定教学站分开生成"""
from worldgen.landmarks import register_complex

DECK = 271
EXTENT = 161
WEIGHT = 2


def register_court(pack, site):
    """地板与区块对齐，使四个朝向的寄存器都按原设计加载"""
    low, high = site.bounds()
    if low[0] % 16 or low[2] % 16:
        raise ValueError("模板边缘需要与寄存器的区块边界对齐")
    if high[0] != -low[0] or high[2] != -low[2]:
        raise ValueError("演算庭地坪必须关于中心对称")
    register_complex(pack, site, DECK, WEIGHT, EXTENT)
