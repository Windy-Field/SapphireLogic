"""入口和解谜消息由每位玩家的客户端翻译，命令部分保持原样"""
from buildings.names import STRUCTURE_NAMES
from pipeline.world_text import notice

CREATIVE = notice("creative", "请切换到创造模式", "Switch to Creative mode", "white")
DISTANCE = notice("distance", "请将视距和模拟距离调至至少 8 个区块后重试",
                  "Set both render and simulation distance to at least 8 chunks and try again", "yellow")

VALE = notice("vale", "回声谷", "Echo Vale")
MILL = notice("mill", "磨坊楼上有张交班条", "Look upstairs in the mill for a note", "gold")
RETURN = notice("return", "站上桥西的共鸣祭坛即可返回", "Stand on the altar west of the bridge to return")
LEAVE = notice("leave", "返回主世界  /function sapphirelogic:resonance/leave",
               "Back to the Overworld  /function sapphirelogic:resonance/leave")

station_chinese, station_english = STRUCTURE_NAMES["tide_station"]
STATION = notice("station", station_chinese, station_english)
REPAIR = notice("repair", "补好南闸的断线，找出站号", "Repair the south gate wire and find the station number", "gold")
LAND = notice("land", "返回回声谷  /function sapphirelogic:resonance/land",
              "Back to Echo Vale  /function sapphirelogic:resonance/land")
CONNECTED = notice("connected", "十三号线已接通，西馆收到 4 个字节", "Line 13 connected · West Archive received 4 bytes")
CLICK = notice("click", "断环右侧传来咔哒声", "You hear a click to the right of the broken ring", "gold")

court_chinese, court_english = STRUCTURE_NAMES["tide_court"]
COURT = notice("court", court_chinese, court_english)
ARITHMETIC = notice("calculator", "下层按键演算，左右木梯通往上层的四位主板",
                    "Use the buttons below or climb either ladder to the four-bit computer")
ORIGINAL = notice("first_court", "这座演算庭保留了原来的四位程序，新生成的演算庭还带有下层演算室",
                  "This court keeps its four-bit program. Newly generated courts also have a lower calculator room")
