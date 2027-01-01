"""入口和解谜消息由每位玩家的客户端翻译，命令部分保持原样"""
from buildings.names import STRUCTURE_NAMES
from pipeline.world_text import notice

CREATIVE = notice("creative", "请切换到创造模式", "Switch to Creative mode", "white")
DISTANCE = notice("distance", "视距和模拟距离至少需要 8 个区块",
                  "Set render and simulation distance to at least 8", "yellow")

RETURN = notice("return", "站上桥西的祭坛返回", "Return via the altar west of the bridge")
REPAIR = notice("repair", "补好南闸断线，找出站号", "Repair the south gate wire and find the station number", "gold")
CLICK = notice("click", "断环右侧传来咔哒声", "You hear a click to the right of the broken ring", "gold")

court_chinese, court_english = STRUCTURE_NAMES["tide_court"]
COURT = notice("court", court_chinese, court_english)
ARITHMETIC = notice("calculator", "下层按键演算，左右木梯通往上层的四位主板",
                    "Use the buttons below or climb either ladder to the four-bit computer")
ORIGINAL = notice("first_court", "这座演算庭保留了原来的四位程序，新生成的演算庭还带有下层演算室",
                  "This court keeps its four-bit program. Newly generated courts also have a lower calculator room")
