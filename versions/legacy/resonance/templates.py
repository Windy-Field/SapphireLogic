"""只转换项目生成的结构调色板和少量方块实体，原有方块坐标与电路顺序逐字节保留"""
import gzip
import json
import struct
import materials

PALETTE = b"\x09\x00\x07palette\x0a"
ENTRY = b"\x0a\x00\x03nbt"
NUMBER_FORMATS = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
DATA_VERSION = {"1.21.1": 3955, "1.20.1": 3465, "1.19.4": 3337, "1.19.2": 3120, "1.18.2": 2975}


class Tags:
    """读取结构生成器使用的数字、字符串、列表和复合标签"""

    def __init__(self, body, offset):
        """从指定字段的第一个字节开始，解析结束时位置指向下一个字段"""
        self.body = body
        self.offset = offset

    def number(self, form):
        """NBT 的整数与浮点数都按大端顺序存放"""
        value = struct.unpack_from(form, self.body, self.offset)[0]
        self.offset = self.offset + struct.calcsize(form)
        return value

    def string(self):
        """字符串长度是字节数，不能用中文字数代替"""
        length = self.number(">H")
        start = self.offset
        self.offset = start + length
        return self.body[start:self.offset].decode("utf-8")

    def value(self, kind):
        """列表保留元素类型，避免把向量、旋转角或字节开关写成整数"""
        if kind in NUMBER_FORMATS:
            return self.number(NUMBER_FORMATS[kind])
        if kind == 8:
            return self.string()
        if kind == 9:
            entry = self.number(">b")
            size = self.number(">i")
            values = []
            for index in range(size):
                values.append(self.value(entry))
            return entry, values
        if kind == 10:
            result = {}
            field = self.number(">b")
            while field != 0:
                name = self.string()
                result[name] = (field, self.value(field))
                field = self.number(">b")
            return result
        raise ValueError("未知的结构标签类型 " + str(kind))


def encode(kind, value):
    """写回相同类型的字段，复合标签以零结束"""
    if kind in NUMBER_FORMATS:
        return struct.pack(NUMBER_FORMATS[kind], value)
    if kind == 8:
        value = value.encode("utf-8")
        return struct.pack(">H", len(value)) + value
    parts = []
    if kind == 9:
        entry, values = value
        parts.append(struct.pack(">bi", entry, len(values)))
        for item in values:
            parts.append(encode(entry, item))
    elif kind == 10:
        for name, field in value.items():
            parts.append(bytes([field[0]]) + encode(8, name) + encode(field[0], field[1]))
        parts.append(b"\x00")
    else:
        raise ValueError("不能编码结构字段 " + str(kind))
    return b"".join(parts)


def chest_directions(payload, replacements):
    """读取原始箱子类型和朝向，让普通箱子也能区分原来的固定补给与随机补给"""
    body = gzip.decompress(payload)
    reader = Tags(body, body.index(PALETTE) + len(PALETTE))
    count = reader.number(">i")
    directions = {}
    for index in range(count):
        state = reader.value(10)
        original = state["id"][1]
        if replacements.get(original, original) != "minecraft:chest":
            continue
        facing = state["properties"][1]["facing"][1]
        if facing not in directions:
            directions[facing] = []
        directions[facing].append(original)
    return directions


def palette(entry, names):
    """调色板和钟楼实体的方块状态共用一份名称转换表"""
    name = entry["id"][1]
    props = {}
    if "properties" in entry:
        for key, field in entry["properties"][1].items():
            props[key] = field[1]
    converted = materials.state(name, props, names)
    result = {"Name": (8, converted["Name"])}
    if "Properties" in converted:
        fields = {}
        for key, value in converted["Properties"].items():
            fields[key] = (8, value)
        result["Properties"] = (10, fields)
    return result


def message(fields):
    """旧版箱名和告示牌要求把文字组件作为 JSON 字符串存储"""
    text = {}
    for key, field in fields.items():
        text[key] = field[1]
    return json.dumps(text, ensure_ascii=False, separators=(",", ":"))


def details(entry, target):
    """转换仓库、村民背包和原版计算机面板，保持原来的战利品表与翻译键"""
    if "CustomName" in entry:
        entry["CustomName"] = (8, message(entry["CustomName"][1]))
    if "front_text" in entry:
        front = entry["front_text"][1]
        lines = []
        for text in front["messages"][1][1]:
            lines.append(message(text))
        if target.classic:
            entry.pop("front_text")
            entry.pop("back_text", None)
            entry.pop("is_waxed", None)
            for index, line in enumerate(lines):
                entry["Text" + str(index + 1)] = (8, line)
            entry["GlowingText"] = front.get("has_glowing_text", (1, 0))
            entry["Color"] = front.get("color", (8, "black"))
        else:
            front["messages"] = (9, (8, lines))
    if "Inventory" in entry and target.java17:
        for item in entry["Inventory"][1][1]:
            if "count" in item:
                item["Count"] = (1, item.pop("count")[1])
    if "block_state" in entry:
        kind, value = entry["block_state"]
        if kind == 8:
            value = {"id": (8, value)}
        if "id" in value:
            entry["block_state"] = (10, palette(value, target.materials))
        if target.early and entry["id"][1] == "minecraft:block_display":
            # 早期游戏没有展示实体，保留六个钟表零件各自的材质与实际尺寸
            entry["id"] = (8, "sapphirelogic_resonance:clock_hand")
            entry["Scale"] = entry.pop("transformation")[1]["scale"]
            entry["Material"] = entry.pop("block_state")[1]["Name"]
    return entry


def convert(payload, target):
    """原样复制大段方块索引，仅重写版本号、调色板和有额外内容的格子"""
    body = gzip.decompress(payload)
    start = body.index(PALETTE) + len(PALETTE)
    reader = Tags(body, start)
    count = reader.number(">i")
    prefix = body[:start]
    old = b"DataVersion" + struct.pack(">i", 5136)
    new = b"DataVersion" + struct.pack(">i", DATA_VERSION[target.version])
    if old not in prefix:
        raise ValueError("结构数据版本变更，请检查转换器")
    parts = [prefix.replace(old, new), struct.pack(">i", count)]
    for index in range(count):
        entry = palette(reader.value(10), target.materials)
        parts.append(encode(10, entry))
    while True:
        at = body.find(ENTRY, reader.offset)
        if at < 0:
            parts.append(body[reader.offset:])
            break
        parts.append(body[reader.offset:at + len(ENTRY)])
        reader.offset = at + len(ENTRY)
        entry = details(reader.value(10), target)
        parts.append(encode(10, entry))
    return gzip.compress(b"".join(parts), compresslevel=5, mtime=0)
