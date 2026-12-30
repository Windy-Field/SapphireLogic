"""独立生成读带机和纸带的方块模型、背包外观、合成与掉落规则"""
from reader.art import paper_icon, textures

# 物品和世界方块保留旧注册名，基础版无需加载原先的维度模组
MOD = "sapphirelogic_resonance"
READER = MOD + ":tape_reader"
STRIP = MOD + ":punched_tape"
TEXTURE = MOD + ":block/tape_reader/"
ASSETS = "assets/" + MOD + "/"
DATA = "data/" + MOD + "/"
DIRECTIONS = {"north": 0, "east": 90, "south": 180, "west": 270}
FACES = ("north", "south", "east", "west", "up", "down")


def solid(first, last, material):
    """为滚筒、滑块等立体零件建立六个面"""
    faces = {}
    for direction in FACES:
        faces[direction] = {"texture": "#" + material, "uv": [0, 0, 16, 16]}
    return {"from": first, "to": last, "faces": faces}


def body(loaded, active):
    """机身的顶部显示纸槽，正面指示灯与输出电平同步"""
    names = {"up": "bare", "down": "back", "north": "off", "south": "back", "west": "side", "east": "side"}
    if loaded:
        names["up"] = "paper"
    if active:
        names["north"] = "on"
    faces = {}
    for direction, name in names.items():
        faces[direction] = {"texture": "#" + name, "uv": [0, 0, 16, 16]}
    elements = [{"from": [0, 0, 0], "to": [16, 15, 16], "faces": faces}]
    for x in (1, 13.5):
        elements.append(solid([x, 15, 4], [x + 1.5, 15.8, 12], "bronze"))
        elements.append(solid([x + 0.3, 15.8, 4.4], [x + 1.1, 16, 11.6], "brass"))
    return elements


def cursor(step):
    """模型默认朝北，站在正面看时左端是世界坐标较大的 X 端"""
    center = 13.25 - step * 1.5
    slide = solid([center - 0.52, 15, 5], [center + 0.52, 15.65, 11], "cursor")
    tip = solid([center - 0.45, 15.65, 7.3], [center + 0.45, 16, 8.7], "cursor_tip")
    return [slide, tip]


def write_model(pack, name, elements, names):
    """每个材质都可用同名资源包贴图替换"""
    tiles = {"particle": TEXTURE + "side"}
    for tile in names:
        tiles[tile] = TEXTURE + tile
    path = ASSETS + "models/block/tape_reader/" + name + ".json"
    pack.write_json(path, {"parent": "minecraft:block/block", "textures": tiles, "elements": elements})


def part(parts, name, conditions):
    """同一套几何体复用四个朝向"""
    for direction, angle in DIRECTIONS.items():
        selected = dict(conditions)
        selected["facing"] = direction
        parts.append({"when": selected, "apply": {"model": TEXTURE + name, "y": angle}})


def models(pack):
    """机身和读头分开组合，八个读头位置不重复存储整台机器"""
    parts = []
    tiles = textures()
    for name, tile in tiles.items():
        pack.files[ASSETS + "textures/block/tape_reader/" + name + ".png"] = tile.encode()
    for loaded in (False, True):
        for active in (False, True):
            switch = {"loaded": str(loaded).lower(), "powered": str(active).lower()}
            name = "case_" + str(int(loaded)) + str(int(active))
            write_model(pack, name, body(loaded, active), tiles)
            part(parts, name, switch)
    for position in range(8):
        name = "head_" + str(position)
        write_model(pack, name, cursor(position), tiles)
        part(parts, name, {"loaded": "true", "head": str(position)})
    pack.write_json(ASSETS + "blockstates/tape_reader.json", {"multipart": parts})

    preview = body(True, True)
    preview.extend(cursor(1))
    write_model(pack, "preview", preview, tiles)
    reader = {"type": "minecraft:model", "model": TEXTURE + "preview"}
    pack.write_json(ASSETS + "items/tape_reader.json", {"model": reader})
    paper = MOD + ":item/punched_tape"
    pack.files[ASSETS + "textures/item/punched_tape.png"] = paper_icon().encode(3)
    pack.write_json(ASSETS + "models/item/punched_tape.json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": paper}
    })
    pack.write_json(ASSETS + "items/punched_tape.json", {"model": {"type": "minecraft:model", "model": paper}})


def recipe(pack):
    """电路材料保留蓝晶体系，纸和铜允许整合包通过标签扩展"""
    pack.write_json(DATA + "tags/item/blank_tape.json", {"replace": False, "values": ["minecraft:paper"]})
    pack.write_json(DATA + "tags/item/reader_copper.json", {
        "replace": False, "values": ["minecraft:copper_ingot", {"id": "#c:ingots/copper", "required": False}]
    })
    pack.write_json(DATA + "recipe/tape_reader.json", {
        "type": "minecraft:crafting_shaped", "category": "redstone",
        "pattern": ["CPC", "WSW", "DDD"],
        "key": {"C": "#" + MOD + ":reader_copper", "P": "#" + MOD + ":blank_tape",
                "W": "sapphirelogic:copper_wire", "S": "sapphirelogic:sapphire_contact",
                "D": "minecraft:polished_deepslate"},
        "result": {"id": READER}
    })
    pack.write_json(DATA + "advancement/recipes/tape_reader.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {"contact": {"trigger": "minecraft:inventory_changed",
                                 "conditions": {"items": [{"items": "sapphirelogic:sapphire_contact"}]}}},
        "rewards": {"recipes": [READER]}
    })

    pack.write_json(DATA + "loot_table/blocks/tape_reader.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": READER}],
                   "condition": {"type": "minecraft:survives_explosion"}}]
    })


def register(pack):
    """从同一份清单生成六个游戏版本的读带机、纸带、配方和双语界面"""
    pack.text("block." + MOD + ".tape_reader", "蓝晶读带机", "Tape Reader")
    pack.text("item." + MOD + ".punched_tape", "打孔纸带", "Punched Tape")
    pack.text("tag.item." + MOD + ".blank_tape", "空白纸带材料", "Blank Tape Materials")
    pack.text("tag.item." + MOD + ".reader_copper", "读带机用铜锭", "Reader Copper Ingots")
    labels = {
        "play": ("播放", "Play"), "stop": ("停止", "Stop"),
        "step": ("单步", "Step"), "reset": ("复位", "Reset"),
        "speed": ("%s 刻", "%s ticks"), "speed_hint": ("切换每拍时长", "Change ticks per step"),
        "empty": ("放入纸或纸带", "Insert paper or tape"),
        "punch": ("点击数字打孔", "Click to punch"),
        "idle": ("已就绪", "Ready"),
        "output": ("第 %s 拍  ·  输出 %s", "Step %s  /  Out %s"),
        "hole": ("第 %s 拍", "Step %s"),
        "slot_hint": ("放入普通纸或已编好的纸带", "Insert plain paper or a punched tape")
    }
    for key, terms in labels.items():
        pack.text("screen." + MOD + "." + key, terms[0], terms[1])
    models(pack)
    recipe(pack)
