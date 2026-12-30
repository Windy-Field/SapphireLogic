"""合并中央断环、三个分馆、桥梁和小岛，让自然生成的一整站共用朝向"""
from pipeline.inhabitants import Occupant
from treasure import replies
from worldgen.landmarks import register_complex

EXTENT = 128
WEIGHT = 3


def append(station, section, east, south, offset):
    """保留每一份箱子和告示牌的附加数据，重复出现的小岛也有独立存货"""
    for point, block in section.blocks.items():
        x, y, z = point
        position = (east + x, offset + y, south + z)
        if position in station.blocks:
            raise ValueError("潮汐站模块重叠 " + str(position))
        station.put(east + x, offset + y, south + z, block)
        if point in section.block_entities:
            station.block_entities[position] = section.block_entities[point]


def export(pack, station, deck):
    """每座自然站自带一个原版标记，保存本地断环和解谜状态"""
    lamp = replies.LAMP
    position = (lamp[0] + 0.5, lamp[1], lamp[2] + 0.5)
    station.occupants.append(Occupant("minecraft:marker", position, tags=[replies.STATION]))
    register_complex(pack, station, deck, WEIGHT, EXTENT)
    replies.export(pack, station)
