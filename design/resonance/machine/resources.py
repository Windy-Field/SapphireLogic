"""谐振界机械模型和数据共用的路径与方向"""
from pipeline.manifest import NAMESPACE as MOD

ASSETS = "assets/" + MOD + "/"
DATA = "data/" + MOD + "/"
DIRECTIONS = {"north": 0, "east": 90, "south": 180, "west": 270}
FACES = ("north", "south", "east", "west", "up", "down")
