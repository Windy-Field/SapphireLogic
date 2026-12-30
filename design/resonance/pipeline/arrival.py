"""共用的首次建造与等候流程，取消另一个入口的排队状态"""
from pipeline import notices
from worldgen.relief import WORLD_ID

PREFIX = "sapphirelogic:resonance/"
VISIT_TAGS = ["sl_tide_visit", "sl_vale_visit", "sl_cpu_visit"]


def function(pack, name, lines, on_load=False):
    """游戏函数放在自己的命名空间中，便于在附加模组与独立预览之间复用"""
    path = "data/sapphirelogic/function/resonance/" + name + ".mcfunction"
    payload = ("\n".join(lines) + "\n").encode("utf-8")
    if path in pack.files and pack.files[path] != payload:
        raise ValueError("两个模块定义了同名游戏函数 " + name)
    pack.files[path] = payload
    if on_load:
        pack.on_load(PREFIX + name)


def clear_queue():
    """一个玩家同时只能等待一个目的地"""
    lines = []
    for tag in VISIT_TAGS:
        lines.append("tag @s remove " + tag)
    return lines


def departure(pack):
    """仅在试玩维度的创造模式下返回主世界"""
    lines = [
        "execute unless dimension " + WORLD_ID + " run return fail",
        "execute unless entity @s[gamemode=creative] run return fail"
    ]
    lines.extend(clear_queue())
    if pack.addon:
        # 组合版交给服务器处理异步加载和个人出生点，独立预览不依赖模组代码
        lines.append("tag @s add sl_vale_return")
    else:
        lines.append("execute in minecraft:overworld run tp @s 0.5 240 0.5 0 15")
    function(pack, "leave", lines)


class Arrival:
    """每个入口有各自的坐标范围、存储进度和到达提示"""

    def __init__(self, pack, name, tag, center, corners):
        """中心用于等候和检查，四角用来确认建筑所需区块已经就绪"""
        self.pack = pack
        self.name = name + "/"
        self.path = PREFIX + self.name
        self.storage = "sapphirelogic:" + name
        self.tag = tag
        self.center = center
        self.corners = corners

    def write(self, entry, start, welcome, commands):
        """开始加载，等建筑就绪后再欢迎玩家"""
        enter = [
            "execute unless entity @s[gamemode=creative] run tellraw @s " + notices.CREATIVE,
            "execute unless entity @s[gamemode=creative] run return fail"
        ]
        enter.extend(clear_queue())
        enter.append("tag @s add " + self.tag)
        enter.append("execute in " + WORLD_ID + " run tp @s " + start)
        enter.append("schedule function " + self.path + "wait_1 1s replace")
        function(self.pack, entry, enter)
        self.wait_for_chunks()
        self.place_once(commands)
        lines = [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "tag @s remove " + self.tag
        ]
        lines.extend(welcome)
        function(self.pack, self.name + "welcome", lines)

    def wait_for_chunks(self):
        """按秒检查四角，最多等待十五秒，不强制保留区块"""
        waiting = "@a[tag=" + self.tag + ",gamemode=creative,distance=..440]"
        center = "execute in " + WORLD_ID + " positioned " + self.center + " "
        ready = "execute"
        west, north, east, south = self.corners
        for x in (west, east):
            for z in (north, south):
                ready = ready + f" if loaded {x} 70 {z}"
        function(self.pack, self.name + "arrive", [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "execute unless data storage " + self.storage + " ready run function " + self.path + "build",
            "execute if data storage " + self.storage + " ready as " + waiting + " run function " + self.path + "welcome"
        ])
        function(self.pack, self.name + "poll", [
            "execute unless dimension " + WORLD_ID + " run return fail",
            ready + " run function " + self.path + "arrive"
        ])
        for attempt in range(1, 16):
            commands = [center + "if entity " + waiting + " run function " + self.path + "poll"]
            if attempt < 15:
                task = self.path + "wait_" + str(attempt + 1)
                commands.append(center + "if entity " + waiting + " run schedule function " + task + " 1s replace")
            else:
                commands.append(center + "run tellraw " + waiting + " " + notices.DISTANCE)
                commands.append(center + "run tag " + waiting + " remove " + self.tag)
            function(self.pack, self.name + "wait_" + str(attempt), commands)

    def place_once(self, commands):
        """每个模板只放置一次，中断时从缺少的模板继续"""
        lines = [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "execute if data storage " + self.storage + " ready run return fail"
        ]
        for index in range(len(commands)):
            key = "part_" + str(index)
            test = "data storage " + self.storage + " {" + key + ":1b}"
            action = "store success storage " + self.storage + " " + key + " byte 1"
            lines.append("execute unless " + test + " " + action + " run " + commands[index])
            lines.append("execute unless " + test + " run return fail")
        lines.append("data modify storage " + self.storage + " ready set value 1b")
        function(self.pack, self.name + "build", lines)
