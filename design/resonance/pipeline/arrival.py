"""共用的首次建造与等候流程，取消另一个入口的排队状态"""
from pipeline import notices
from worldgen.relief import WORLD_ID

PREFIX = "sapphirelogic:resonance/"
ENTRIES = {"land", "leave", "enter", "computer"}
VISIT_TAGS = ["sl_tide_visit", "sl_vale_visit", "sl_cpu_visit"]
WAIT_SECONDS = 15
COUNTDOWN = "sl_entry_left_"
CLEAR = PREFIX + "arrival/clear"
TICK = PREFIX + "arrival/count"
# 先试原位，已有人时沿入口平台向两边让开
LANDING_OFFSETS = (0, 1, -1, 2, -2, 3, -3)
ENTRY_RADIUS = 440


def function(pack, name, lines, on_load=False):
    """游戏函数放在自己的命名空间中，便于在附加模组与独立预览之间复用"""
    # 玩家入口直接跟在命名空间后，定时任务保持原路径，旧世界的排队任务仍能继续
    folder = "resonance/"
    if name in ENTRIES:
        folder = ""
    path = "data/sapphirelogic/function/" + folder + name + ".mcfunction"
    payload = ("\n".join(lines) + "\n").encode("utf-8")
    if path in pack.files and pack.files[path] != payload:
        raise ValueError("两个模块定义了同名游戏函数 " + name)
    pack.files[path] = payload
    if on_load:
        pack.on_load("sapphirelogic:" + folder + name)


def queue_functions(pack):
    """每个玩家只带一个剩余秒数标签，换站、成功和超时都只清自己的标签"""
    clear = []
    for tag in VISIT_TAGS:
        clear.append("tag @s remove " + tag)
    clear.append("tag @s remove sl_vale_return")
    for seconds in range(1, WAIT_SECONDS + 1):
        clear.append("tag @s remove " + COUNTDOWN + str(seconds))
    function(pack, "arrival/clear", clear)
    function(pack, "arrival/timeout", [
        "title @s actionbar " + notices.DISTANCE,
        "function " + CLEAR
    ])

    # 先处理剩余一秒的人，再从小到大减一，新写入的标签不会在同一刻再次倒计时
    count = ["execute if entity @s[tag=" + COUNTDOWN + "1] run return run function " + PREFIX + "arrival/timeout"]
    for seconds in range(2, WAIT_SECONDS + 1):
        current = COUNTDOWN + str(seconds)
        previous = COUNTDOWN + str(seconds - 1)
        test = "execute if entity @s[tag=" + current + "] run "
        count.append(test + "tag @s add " + previous)
        count.append(test + "tag @s remove " + current)
    function(pack, "arrival/count", count)


def landing(pack, name, x, y, z, yaw, pitch):
    """创造预览使用原有入口，相邻位置有地板且能站人时避开先到的玩家"""
    commands = []
    for offset in LANDING_OFFSETS:
        point = f"{x + offset} {y} {z}"
        place = "execute positioned " + point
        space = " if block ~ ~ ~ minecraft:air if block ~ ~1 ~ minecraft:air"
        floor = " unless block ~ ~-1 ~ minecraft:air"
        free = " unless entity @a[gamemode=!spectator,distance=..0.96]"
        commands.append(place + space + floor + free + f" run return run tp @s {point} {yaw} {pitch}")
    # 兼容旧存档中改建过的入口，仍可从原位进入
    commands.append(f"tp @s {x} {y} {z} {yaw} {pitch}")
    function(pack, "arrival/" + name, commands)
    return "function " + PREFIX + "arrival/" + name


def departure(pack):
    """仅在试玩维度的创造模式下返回主世界"""
    lines = [
        "execute unless dimension " + WORLD_ID + " run return fail",
        "execute unless entity @s[gamemode=creative] run return fail"
    ]
    queue_functions(pack)
    lines.append("function " + CLEAR)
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
            "execute unless entity @s[gamemode=creative] run title @s actionbar " + notices.CREATIVE,
            "execute unless entity @s[gamemode=creative] run return fail"
        ]
        enter.append("function " + CLEAR)
        enter.append("tag @s add " + COUNTDOWN + str(WAIT_SECONDS))
        enter.append("tag @s add " + self.tag)
        enter.append("execute in " + WORLD_ID + " run tp @s " + start)
        # 追加新请求不会推迟上一位玩家已经排好的检查
        enter.append("schedule function " + self.path + "wait_1 1s append")
        function(self.pack, entry, enter)
        self.wait_for_chunks()
        self.place_once(commands)
        lines = [
            "execute unless dimension " + WORLD_ID + " run return fail",
            "function " + CLEAR
        ]
        lines.extend(welcome)
        function(self.pack, self.name + "welcome", lines)

    def wait_for_chunks(self):
        """按秒检查四角，最多等待十五秒，不强制保留区块"""
        waiting = f"@a[tag={self.tag},gamemode=creative,distance=..{ENTRY_RADIUS}]"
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
        queued = "@a[tag=" + self.tag + "]"
        # 旧存档可能停在第一次检查之前，这时玩家身上只有目的地，没有个人倒计时
        old = "@a[tag=" + self.tag
        for seconds in range(1, WAIT_SECONDS + 1):
            old = old + ",tag=!" + COUNTDOWN + str(seconds)
        old = old + "]"

        # 有人等候才安排下一秒。替换同名任务会合并同一秒内先后进站的请求
        repeat = "schedule function " + self.path + "wait_1 1s replace"
        function(self.pack, self.name + "wait_1", [
            "tag " + old + " add " + COUNTDOWN + str(WAIT_SECONDS),
            center + "if entity " + waiting + " run function " + self.path + "poll",
            "execute as " + queued + " at @s run function " + TICK,
            "execute if entity " + queued + " run " + repeat
        ])
        # 旧存档已经排好的任务仍能继续，旧标签没有个人计数时补上剩余时间
        for attempt in range(2, WAIT_SECONDS + 1):
            remaining = WAIT_SECONDS - attempt + 1
            function(self.pack, self.name + "wait_" + str(attempt), [
                "tag " + old + " add " + COUNTDOWN + str(remaining),
                "execute if entity " + queued + " run " + repeat
            ])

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
