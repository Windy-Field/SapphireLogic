"""调整旧版游戏函数使用的方块、文本标签和命令格式"""
import json
import re


def original_names(line, target):
    """只改变完整的原版编号，不更改自定义注册名"""
    for old, new in target.materials.items():
        if old in line:
            line = re.sub(re.escape(old) + r"(?![a-z0-9_])", new, line)
    return line


def containers(line):
    """旧版箱名是一个由 JSON 编码的字符串，保留每名玩家可读的翻译键"""
    if '"CustomName":' in line:
        start = line.index("{", line.index("setblock "))
        payload, length = json.JSONDecoder().raw_decode(line[start:])
        payload["CustomName"] = json.dumps(payload["CustomName"], ensure_ascii=False, separators=(",", ":"))
        body = json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
        line = line[:start] + body + line[start + length:]
    return line


def convert(path, payload, target):
    """转换同一入口下的所有命令，保留执行者和实际选区"""
    lines = []
    for line in payload.decode("utf-8").splitlines():
        line = original_names(line, target)
        if "place template " in line and line.endswith(" none none 1 0 strict"):
            # 模板的旋转和镜像都是默认值，旧版直接在坐标后选择保留线路形状
            line = line.removesuffix(" none none 1 0 strict") + " strict"
            line = line.replace("store success storage", "store result storage")
        if "setblock " in line:
            line = containers(line)
        lines.append(line)
    if target.java17:
        lines = legacy(path, lines, target)
    return ("\n".join(lines) + "\n").encode("utf-8")


def legacy(path, lines, target):
    """旧版没有提前返回指令。为当前函数保存停止位置，后续语句仅在尚未停止时执行"""
    route = path.split("/function/")[1].removesuffix(".mcfunction").replace("/", "_")
    storage = "storage sapphirelogic:steps " + route
    active = "execute unless data " + storage + " "
    clear = "data remove " + storage
    result = [clear]
    for number, original in enumerate(lines, 1):
        line = original
        if target.classic:
            line = line.replace("dimension sapphirelogic:resonance", "predicate sapphirelogic:inside_resonance")
        if target.early:
            # 只在已载入的区块中查询方块。结构空位是技术方块，不会出现在这三个入口
            line = re.sub(r"if loaded (\S+ \S+ \S+)", r"unless block \1 minecraft:structure_void", line)
        if target.java17:
            line = re.sub(r"count:(\d+)", r"Count:\1b", line)
        if line.startswith("return "):
            break
        if "store success storage" in line and "run function sapphirelogic:resonance/treasure/first_" in line:
            # 旧服会把子函数排进执行队列，命令当场返回零。等补给函数实际完成后再登记这一段
            guard, rest = line.split(" store success storage ")
            destination, function = rest.split(" byte 1 run ")
            area = destination.split()[0]
            result.append(active + "run " + guard + " run " + function)
            finished = "if data storage " + area + " {chests_v1:1b}"
            result.append(active + finished + " run data modify storage " + destination + " set value 1b")
            continue
        if " run return " not in line:
            result.append(active + "run " + line)
            continue
        guard, action = line.split(" run return ", 1)
        guard = guard.removeprefix("execute ")
        result.append(active + guard + " run data modify " + storage + " set value " + str(number))
        if action.startswith("run "):
            # 先选出第一个可用落点再传送，位置改变后也不会被下一个候选格重复传送
            selection = "execute if data storage sapphirelogic:steps {" + route + ":" + str(number) + "} "
            result.append(selection + action)
    result.append(clear)
    return result
