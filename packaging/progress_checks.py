"""核对成品中的进度页、条件和公开命令，避免跨版本打包遗漏资源"""
from archive_checks import check_languages, read_json, require

ROOT = "data/sapphirelogic/"
CIRCUITS = {
    "circuits", "handbook", "blue_dust", "crossing", "bridge", "four_lanes", "bench",
    "first_gate", "all_gates", "hold_bit", "thirteen", "oscillator", "delay", "eight_beats"
}
RESONANCE = {
    "resonance", "fourth_beat", "three_landscapes", "three_outposts", "tide_station", "tide_court",
    "flour", "power", "resonant_lens", "copper_knight", "pendulum_colossus", "listener"
}
CHALLENGES = {
    "all_gates": 50, "thirteen": 50, "three_outposts": 75, "tide_court": 75,
    "copper_knight": 100, "pendulum_colossus": 100, "listener": 100
}
ACTIONS = {"first_gate", "crossing", "hold_bit", "thirteen", "eight_beats", "copper_knight", "pendulum_colossus", "listener"}


def check_circuits(archive, suffix, game):
    """每个游戏版本只装一份电路进度，旧版条件使用数组形式的物品名"""
    languages = check_languages(archive, "assets/sapphirelogic_progress/")
    nodes = check_page(archive, suffix, languages, CIRCUITS, "circuits")
    background = nodes["circuits"]["display"]["background"]
    require(background.endswith(".png") == (game != "26.4"), "进度页背景版本错误")
    criteria = nodes["all_gates"]["criteria"]
    require(len(criteria) == 7, "装配挑战应记录七种门")
    for name in criteria:
        require(name.endswith("_gate"), "装配条件不是门 " + name)
        require(criteria[name]["trigger"] == "minecraft:impossible", "装配必须由工作台确认")
    condition = nodes["circuits"]["criteria"]["sapphire"]
    target = condition["conditions"]["items"][0]["items"]
    if suffix:
        require(target == ["sapphirelogic:sapphire"], "旧版蓝宝石条件不符")
    else:
        require(target == "sapphirelogic:sapphire", "新版蓝宝石条件不符")


def location_target(player, game):
    """按版本读取地点判定的字段，返回实际需要在地图上找到的对象"""
    if game == "26.4":
        location = player["predicate"]["minecraft:location"]
    else:
        location = player["location"]
    require(location["dimension"] == "sapphirelogic:resonance", "探索进度使用了错误维度")
    if game == "1.18.2" and "feature" in location:
        return "configured_structure_feature", location["feature"]
    if game in ("1.20.1", "1.19.4", "1.19.2", "1.18.2"):
        if "structure" in location:
            return "structure", location["structure"]
        return "biome", location["biome"]
    if "structures" in location:
        return "structure", location["structures"]
    return "biome", location["biomes"]


def check_resonance(archive, languages, game, suffix):
    """到访条件必须对应实际生成的建筑与群系，防止改名后进度再也无法完成"""
    nodes = check_page(archive, suffix, languages, RESONANCE, "resonance")
    for entry in nodes.values():
        for condition in entry["criteria"].values():
            if condition["trigger"] != "minecraft:location":
                continue
            player = condition["conditions"]["player"]
            kind, target = location_target(player, game)
            check_destination(archive, kind, target)
    for entry in ("land", "leave", "enter", "computer"):
        function = ROOT + "function" + suffix + "/" + entry + ".mcfunction"
        require(b"gamemode=creative" in archive.read(function), "传送入口缺少模式检查 " + entry)
    for path in archive.namelist():
        for folder in ("structure", "biome", "feature", "configured_feature", "configured_structure_feature"):
            prefix = ROOT + "worldgen/" + folder + "/"
            if path.startswith(prefix) and path.endswith(".json"):
                require("/" not in path[len(prefix):], "公开命令仍需输入目录 " + path)


def check_destination(archive, kind, target):
    """从进度条件反查 JAR 内的注册文件，避免只检查到字符串相同"""
    namespace, name = target.split(":")
    require(namespace == "sapphirelogic", "探索条件使用了错误命名空间 " + target)
    read_json(archive, ROOT + "worldgen/" + kind + "/" + name + ".json")


def check_page(archive, suffix, languages, expected, root):
    """逐个节点检查翻译、图标和计数条件，最后沿父节点回到唯一的页签"""
    folder = ROOT + "advancement" + suffix + "/"
    nodes = {}
    for path in archive.namelist():
        if not path.startswith(folder) or not path.endswith(".json"):
            continue
        name = path[len(folder):-5]
        if "/" in name:
            continue
        entry = read_json(archive, path)
        if "display" not in entry:
            continue
        nodes[name] = entry
        display = entry["display"]
        challenge = name in CHALLENGES
        require((display["frame"] == "challenge") == challenge, "挑战类型不符 " + name)
        require(display["announce_to_chat"] == challenge, "挑战公告开关不符 " + name)
        if challenge:
            require(display["show_toast"], "挑战未启用完成提示 " + name)
            require(entry["rewards"]["experience"] == CHALLENGES[name], "挑战经验不符 " + name)
        icon = "id"
        if suffix:
            icon = "item"
        require(display["icon"].get(icon), "进度图标格式错误 " + name)
        for key in ("title", "description"):
            translation = display[key]["translate"]
            for language in languages.values():
                require(translation in language, "缺少进度翻译 " + translation)
        criteria = entry["criteria"]
        groups = []
        for criterion in criteria:
            groups.append([criterion])
        require(groups and entry["requirements"] == groups, "进度条件没有逐项计数 " + name)
        if name in ACTIONS:
            require(criteria == {"action": {"trigger": "minecraft:impossible"}}, "操作进度条件不符 " + name)
    require(set(nodes) == expected, "进度页内容不符 " + str(set(nodes) ^ expected))
    require("parent" not in nodes[root], "页签根节点不能再有父节点")
    for name in nodes:
        seen = set()
        current = name
        while current != root:
            require(current not in seen, "进度存在循环 " + name)
            seen.add(current)
            parent = nodes[current].get("parent", "")
            current = parent.removeprefix("sapphirelogic:")
            require(current in nodes and current != parent, "父进度不存在 " + parent)
    return nodes
