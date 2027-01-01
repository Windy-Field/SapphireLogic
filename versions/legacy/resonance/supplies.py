"""按旧版本的配方、进度和战利品格式保存物品，纸带程序与翻译键不变"""
import json


def ingredient(value):
    """旧版用不同的字段区分物品和标签"""
    if isinstance(value, list):
        alternatives = []
        for choice in value:
            alternatives.append(ingredient(choice))
        return alternatives
    if not isinstance(value, str):
        return value
    if value.startswith("#"):
        return {"tag": value[1:]}
    return {"item": value}


def recipe(data, target):
    """用目标版本的材料表示方式和成品字段，不更改数量与所需时间"""
    if "key" in data:
        for key, value in data["key"].items():
            data["key"][key] = ingredient(value)
    if "ingredients" in data:
        items = []
        for item in data["ingredients"]:
            items.append(ingredient(item))
        data["ingredients"] = items
    if "ingredient" in data:
        data["ingredient"] = ingredient(data["ingredient"])
    if target.java17:
        result = data["result"]
        if data["type"] in ("minecraft:smelting", "minecraft:smoking", "minecraft:blasting"):
            data["result"] = result["id"]
        else:
            result["item"] = result.pop("id")
    return data


def advancement(data, target):
    """进度页面继续使用原有父子关系，调整图标、背景和探索条件"""
    display = data.get("display", {})
    if "background" in display:
        display["background"] = "minecraft:textures/gui/advancements/backgrounds/end.png"
    if target.java17 and "icon" in display:
        icon = display["icon"]
        icon["item"] = icon.pop("id")
    for rule in data.get("criteria", {}).values():
        condition = rule.get("conditions", {})
        if rule["trigger"] == "minecraft:location":
            original = condition["player"]["predicate"]["minecraft:location"]
            position = dict(original)
            if target.java17:
                if "biomes" in position:
                    position["biome"] = position.pop("biomes")
                if "structures" in position:
                    position["structure"] = position.pop("structures")
                if target.caves and "structure" in position:
                    position["feature"] = position.pop("structure")
            condition["player"] = {"location": position}
        if target.java17:
            for item in condition.get("items", []):
                if not isinstance(item.get("items"), str):
                    continue
                if item["items"].startswith("#"):
                    item["tag"] = item.pop("items")[1:]
                else:
                    item["items"] = [item["items"]]
    return data


def component(text):
    """旧版将带颜色和翻译的文字保存成 JSON 字符串"""
    return json.dumps(text, ensure_ascii=False, separators=(",", ":"))


def old_book(values):
    """把书名、作者和逐页内容存入旧版物品标签"""
    book = values["minecraft:written_book_content"]
    pages = []
    for page in book["pages"]:
        pages.append(component(page))
    return {"title": book["title"], "author": book["author"], "pages": pages, "resolved": False}


def old_components(values):
    """旧的数据标签同时保存纸带、物品名称和指南针目标"""
    tags = dict(values.get("minecraft:custom_data", {}))
    display = {}
    if "minecraft:custom_name" in values:
        display["Name"] = component(values["minecraft:custom_name"])
    if "minecraft:lore" in values:
        lines = []
        for line in values["minecraft:lore"]:
            lines.append(component(line))
        display["Lore"] = lines
    if display:
        tags["display"] = display
    if "minecraft:written_book_content" in values:
        tags.update(old_book(values))
    if "minecraft:lodestone_tracker" in values:
        target = values["minecraft:lodestone_tracker"]["target"]
        point = target["pos"]
        tags["LodestoneDimension"] = target["dimension"]
        tags["LodestonePos"] = {"X": point[0], "Y": point[1], "Z": point[2]}
        tags["LodestoneTracked"] = False
    return {"function": "minecraft:set_nbt", "tag": component(tags)}


def function(source, target):
    """新版一个修改项对应旧版战利品的一条函数"""
    step = dict(source)
    kind = step.pop("type")
    step["function"] = kind
    if kind == "minecraft:set_components":
        values = step["components"]
        if target.java17:
            return old_components(values)
        if "minecraft:custom_name" in values:
            values["minecraft:custom_name"] = component(values["minecraft:custom_name"])
        if "minecraft:lore" in values:
            lines = []
            for line in values["minecraft:lore"]:
                lines.append(component(line))
            values["minecraft:lore"] = lines
        if "minecraft:written_book_content" in values:
            book = values["minecraft:written_book_content"]
            pages = []
            for page in book["pages"]:
                pages.append(component(page))
            book["pages"] = pages
    return step


def condition(source):
    """随机抽取和爆炸掉落条件继续使用原来的参数"""
    item = dict(source)
    item["condition"] = item.pop("type")
    return item


def loot(table, target):
    """宝箱引用外置战利品表，旧版通过直接引用额外表保留原有补给"""
    for pool in table.get("pools", []):
        if "condition" in pool:
            pool["conditions"] = [condition(pool.pop("condition"))]
        for entry in pool["entries"]:
            if "modifier" in entry:
                entry["functions"] = [function(entry.pop("modifier"), target)]
            if entry["type"] == "minecraft:tag":
                entry["name"] = entry.pop("items").removeprefix("#")
            if entry["type"] == "minecraft:loot_table":
                value = entry.pop("value")
                if value.startswith("#sapphirelogic:resonance/"):
                    suffix = value.split("/", 1)[1]
                    value = "sapphirelogic:chests/resonance/extra/" + suffix
                if target.java17:
                    entry["name"] = value
                else:
                    entry["value"] = value
    return table
