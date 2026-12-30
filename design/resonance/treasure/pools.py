"""把箱子里的保底物品、加权抽取和整合包扩展分别写成原版战利品池"""
import json

from pipeline.world_text import STORIES
from worldgen.relief import WORLD_ID

ROOT = "chests/resonance/"
NAMESPACE = "sapphirelogic:"
DEFAULT_EXTRA_CHANCE = 0.4


def number(low, high):
    """固定数量直接写整数，范围则在两个端点之间均匀选取"""
    if low < 1 or high < low:
        raise ValueError("抽取次数和物品数量必须为正")
    if low == high:
        return low
    return {"type": "minecraft:uniform", "min": low, "max": high}


def item(name, low=1, high=1, weight=1):
    """生成一条物品记录，未标记命名空间时使用原版物品"""
    if ":" not in name:
        name = "minecraft:" + name
    if weight < 1:
        raise ValueError("权重必须为正")
    entry = {"type": "minecraft:item", "name": name, "weight": weight}
    if low != 1 or high != 1:
        entry["modifier"] = {"type": "minecraft:set_count", "count": number(low, high)}
    return entry


def special(name, key, title, lines, components=None):
    """线索物品使用可翻译的名称与说明，保留原有工具功能"""
    entry = item(name)
    details = {}
    if components:
        details.update(components)
    label = STORIES.line(key + ".title", title[0], title[1])
    label.update({"color": "aqua", "italic": False})
    details["minecraft:custom_name"] = label
    lore = STORIES.lines(key + ".hint", lines)
    for line in lore:
        line.update({"color": "gray", "italic": False})
    details["minecraft:lore"] = lore
    entry["modifier"] = {"type": "minecraft:set_components", "components": details}
    return entry


def journal(key, title, author, pages):
    """正文和物品名按玩家语言切换，原版书籍的纯文本署名和书名同时保留两种语言"""
    book_title = title[0] + " / " + title[1]
    if len(book_title) > 32:
        raise ValueError("手记书名过长 " + key)
    contents = STORIES.lines(key + ".page", pages)
    book = {"title": book_title, "author": author, "pages": contents, "resolved": True}
    return special("written_book", key, title, [], {"minecraft:written_book_content": book})


def compass():
    """目标固定在回声谷石桥上，不依赖可被拆掉的磁石"""
    target = {"dimension": WORLD_ID, "pos": [0, 70, 10]}
    tracker = {"target": target, "tracked": False}
    hint = ("在谐振界指向回声谷石桥", "Points to the stone bridge in Echo Vale while in the Resonance")
    return special("compass", "compass", ("归谷针", "Vale Compass"), [hint], {"minecraft:lodestone_tracker": tracker})


def tape(pattern):
    """纸带的左端为第一个时刻，八位数据存进物品自身"""
    if len(pattern) != 8 or not set(pattern).issubset({"0", "1"}):
        raise ValueError("纸带必须是八个 0 或 1")
    entry = item("sapphirelogic_resonance:punched_tape")
    entry["modifier"] = {
        "type": "minecraft:set_components",
        "components": {
            "minecraft:custom_data": {"sapphirelogic_pattern": int(pattern, 2)},
            "minecraft:lore": [{"text": pattern[:4] + " " + pattern[4:], "color": "#64cef5", "italic": False}]
        }
    }
    return entry


def pool(entries, low=1, high=1, chance=1.0):
    """一次抽取只选择一条记录，概率对整个池生效"""
    if not entries or not 0 < chance <= 1:
        raise ValueError("战利品池需要有效物品和概率")
    result = {"rolls": number(low, high), "entries": entries}
    if chance < 1:
        result["condition"] = {"type": "minecraft:random_chance", "chance": chance}
    return result


class Chest:
    """一个箱子负责自己的外观、位置、保底物品和可替换奖励表"""

    def __init__(self, path, title, english, block, facing, point):
        """地面坐标为绝对坐标，浮岛坐标以建筑的地坪中心为原点"""
        self.path = path
        self.title = title
        self.english = english
        self.label = STORIES.line("chest." + path, title, english)
        self.facing = facing
        self.block = block + "[facing=" + facing + "]"
        self.point = point
        self.required = []
        self.vanilla_table = None
        self.tags = []
        self.track = None
        self.loot_id = NAMESPACE + ROOT + path

    def extra(self, pack):
        """给每个地点独立的可选标签和子表，缺少第三方模组时自动略过"""
        path = "resonance/supplies/" + self.path
        if pack.addon:
            key = "tag.item.sapphirelogic." + path.replace("/", ".")
            pack.addon.text(key, self.title + "补给", self.english + " Supplies")
        values = []
        for tag in self.tags:
            values.append({"id": "#c:" + tag, "required": False})
        pack.json("tags/item/" + path, {"replace": False, "values": values})
        # 展开后只从标签中抽取一件，防止模组越多箱子塞得越满
        entry = {"type": "minecraft:tag", "items": "#" + NAMESPACE + path, "expand": True}
        bonus = pool([entry], chance=DEFAULT_EXTRA_CHANCE)
        table = ROOT + "extra/" + self.path
        pack.json("loot_table/" + table, {"type": "minecraft:chest", "pools": [bonus]})
        # 整合包也能把整张自定义子表追加进来，同时保留其他作者的内容
        extension = "resonance/" + self.path
        pack.json("tags/loot_table/" + extension, {"replace": False, "values": [NAMESPACE + table]})
        return pool([{"type": "minecraft:loot_table", "value": "#" + NAMESPACE + extension}])

    def write(self, pack):
        """将必出物品各自隔离，额外材料与程序纸带不会降低必出率"""
        pools = []
        for fixed in self.required:
            pools.append(pool([fixed]))
        if pack.addon and self.track:
            pools.append(pool([tape(self.track)]))
        # 直接引用游戏的表，保留原版附魔、空抽和整合包对该表的改动
        if not self.vanilla_table:
            raise ValueError("未选择战利品表 " + self.path)
        pools.append(pool([{"type": "minecraft:loot_table", "value": self.vanilla_table}]))
        pools.append(self.extra(pack))
        table = {"type": "minecraft:chest", "pools": pools, "random_sequence": self.loot_id}
        pack.json("loot_table/" + ROOT + self.path, table)

    def metadata(self):
        """所有铜箱共用原版箱子方块实体，让游戏在首次取用时生成物品"""
        return {"id": "minecraft:chest", "LootTable": self.loot_id, "CustomName": self.label}

    def place(self, site):
        """不占用门、楼梯或已有容器，并为箱盖留出空间"""
        x, y, z = self.point
        for height in (y, y + 1):
            if site.blocks.get((x, height, z), "air") != "air":
                raise ValueError("箱子或箱盖被挡住 " + self.path)
        # 野外生成时也要清掉箱盖上方可能残留的树叶和泥土
        site.put(x, y + 1, z, "air")
        site.put(x, y, z, self.block)
        site.block_entities[self.point] = self.metadata()

    def command(self, offset):
        """用于补充旧试玩世界和产生解谜奖励，地面有玩家方块时保持原样"""
        x, y, z = self.point
        x = x + offset[0]
        y = y + offset[1]
        z = z + offset[2]
        location = f"{x} {y} {z}"
        metadata = json.dumps(self.metadata(), ensure_ascii=False, separators=(",", ":"))
        conditions = f"if block {location} minecraft:air if block {x} {y + 1} {z} minecraft:air"
        return conditions + " run setblock " + location + " minecraft:" + self.block + metadata + " keep"
