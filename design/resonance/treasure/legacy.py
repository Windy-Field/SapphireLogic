"""仅用于重访旧存档。保留物品、首次掉落种子和玩家后来的改建"""
import json

from pipeline.arrival import function
from treasure.rewards import BRIDGE
from worldgen.relief import WORLD_ID

STORAGE = "sapphirelogic:echo_vale"
OLD_NAMES = ("桥下 · 提灯者的暗箱", "桥下暗箱（主手持普通灯笼）")
OLD_LINES = ["— 守灯人 —", "塔顶有普通灯笼", "拿在主手", "右键打开铜箱"]


def upgrade_bridge(pack):
    """原地去掉旧版灯笼锁，只移除内容和位置都与旧提示牌相同的那一块"""
    x, y, z = BRIDGE.point
    chest = f"{x} {y} {z}"
    wall = f"{x} {y + 1} {z + 1}"
    block = "minecraft:" + BRIDGE.block.split("[")[0]
    label = json.dumps(BRIDGE.label, ensure_ascii=False)
    lines = [
        "execute unless dimension " + WORLD_ID + " run return fail",
        "execute unless data storage " + STORAGE + " ready run return fail",
        "execute if data storage " + STORAGE + " bridge_updated run return fail"
    ]

    # 不重建箱子。已有物品和未抽取的战利品表均保留在原方块实体上
    for name in OLD_NAMES:
        original = block + json.dumps({"CustomName": name}, ensure_ascii=False)
        check = f"execute if block {chest} {original} "
        lantern_lock = 'if data block ' + chest + ' {lock:{items:"minecraft:lantern"}}'
        lines.append(check + lantern_lock + f" run data remove block {chest} lock")
        lines.append(check + f"unless data block {chest} lock run data modify block {chest} CustomName set value {label}")

    sign = {"is_waxed": True, "front_text": {"messages": OLD_LINES, "color": "yellow", "has_glowing_text": True}}
    old_sign = "minecraft:spruce_wall_sign[facing=east]" + json.dumps(sign, ensure_ascii=False)
    lines.append(f"execute if data storage {STORAGE} lantern_hint if block {wall} {old_sign} run setblock {wall} air")
    lines.append("data modify storage " + STORAGE + " bridge_updated set value 1b")
    function(pack, "treasure/upgrade_bridge", lines)
