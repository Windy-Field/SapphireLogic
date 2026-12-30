"""将整数坐标的建筑保存为 Minecraft 26.4 使用的压缩结构文件"""
import gzip
import struct

from pipeline.wording import check_line


def integer(value):
    """NBT 整数按高位在前的顺序存储"""
    return struct.pack(">i", value)


def string(text):
    """写入注册名或中文箱名，长度按字节计算。当前只使用基础多文种平面内的非空字符"""
    for char in text:
        if ord(char) == 0 or ord(char) > 65535:
            raise ValueError("结构名不能含空字符或表情符号")
    content = text.encode("utf-8")
    return struct.pack(">H", len(content)) + content


def field(kind, name, value):
    """给带名字的字段附上类型编号"""
    return bytes([kind]) + string(name) + value


def block_entity(values):
    """保存方块实体的名称和战利品表，附加数据按子对象写入"""
    parts = []
    for key, value in values.items():
        if isinstance(value, dict):
            parts.append(field(10, key, block_entity(value)))
        elif isinstance(value, bool):
            parts.append(field(1, key, bytes([int(value)])))
        elif key == "messages":
            # 标牌的四个复合标签由客户端按自己的语言解析
            messages = []
            for message in value:
                check_line(message.get("text", ""), "告示牌")
                messages.append(block_entity(message))
            parts.append(sequence(10, key, messages))
        elif isinstance(value, list):
            lines = []
            for line in value:
                lines.append(string(line))
            parts.append(sequence(8, key, lines))
        else:
            parts.append(field(8, key, string(value)))
    return b"".join(parts) + b"\x00"


def sequence(kind, name, elements):
    """同一个列表的所有成员共用一个类型编号"""
    data = bytes([kind]) + integer(len(elements)) + b"".join(elements)
    return field(9, name, data)


def vector(name, point):
    """将三维坐标或尺寸写成整数列表"""
    values = []
    for value in point:
        values.append(integer(value))
    return sequence(3, name, values)


def palette_entry(state):
    """将简短的方块表达式转换为 26.4 的 id 和 properties 字段"""
    block, opening, properties = state.partition("[")
    if ":" not in block:
        block = "minecraft:" + block
    result = field(8, "id", string(block))
    if opening:
        fields = []
        for pair in properties.removesuffix("]").split(","):
            name, value = pair.split("=")
            fields.append(field(8, name, string(value)))
        result = result + field(10, "properties", b"".join(fields) + b"\x00")
    return result + b"\x00"


def height(point):
    """支撑面先于放在上面的元件写入"""
    return point[1]


class Structure:
    """原点取建筑地坪中心，北方为负 Z，东边为正 X"""

    def __init__(self, name):
        """保存模板名，尚未放置的格子保持原状"""
        self.name = name
        self.blocks = {}
        self.block_entities = {}
        self.occupants = []

    def put(self, x, y, z, block):
        """在同一个位置重新放置时，后放的方块覆盖原方块"""
        if (x, y, z) in self.block_entities:
            raise ValueError("不能覆盖带有附加数据的方块")
        self.blocks[(x, y, z)] = block

    def box(self, start, end, block):
        """填充包含两个端点的长方体"""
        for y in range(start[1], end[1] + 1):
            for z in range(start[2], end[2] + 1):
                for x in range(start[0], end[0] + 1):
                    self.put(x, y, z, block)

    def pillar(self, x, z, bottom, top, block):
        """创建竖直立柱或吊杆"""
        self.box((x, bottom, z), (x, top, z), block)

    def bounds(self):
        """计算最小坐标与最大坐标，便于按中心定位结构"""
        low = []
        high = []
        for axis in range(3):
            values = []
            for point in self.blocks:
                values.append(point[axis])
            low.append(min(values))
            high.append(max(values))
        return low, high

    def encode(self, limit=48):
        """指令用模板默认不超过 48 格，大型自然地标按拼图生成范围单独校验"""
        low, high = self.bounds()
        size = []
        for axis in range(3):
            size.append(high[axis] - low[axis] + 1)
        if max(size) > limit:
            raise ValueError(self.name + " 超过单块结构的设计尺寸")
        palette = []
        numbers = {}
        blocks = []
        for point in sorted(self.blocks, key=height):
            state = self.blocks[point]
            if state not in numbers:
                numbers[state] = len(palette)
                palette.append(palette_entry(state))
            relative = []
            for axis in range(3):
                relative.append(point[axis] - low[axis])
            entry = vector("pos", relative) + field(3, "state", integer(numbers[state]))
            if point in self.block_entities:
                entry = entry + field(10, "nbt", block_entity(self.block_entities[point]))
            blocks.append(entry + b"\x00")
        root = field(3, "DataVersion", integer(5136))
        root = root + vector("size", size)
        root = root + sequence(10, "palette", palette)
        root = root + sequence(10, "blocks", blocks)
        residents = []
        for occupant in self.occupants:
            residents.append(occupant.encode(low))
        root = root + sequence(10, "entities", residents)
        return gzip.compress(field(10, "", root + b"\x00"), mtime=0)
