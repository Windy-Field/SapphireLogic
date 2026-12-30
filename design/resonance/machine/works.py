"""把机器的外观、工具等级、框架材料和加工原料写入独立附加包"""
from machine import core, finish, housings
from machine.resources import DATA
from pipeline.manifest import NAMESPACE

MACHINES = [
    ("drive_shaft", housings.supports, "copper", "ShaftRenderer"),
    ("water_wheel", housings.wheel, "walnut", "WheelRenderer"),
    ("mill_wheel", housings.mill_wheel, "walnut", "MillWheelRenderer"),
    ("stone_mill", housings.mill, "stone", "MillRenderer"),
    ("resonance_kiln", housings.resonator, "amethyst", "ResonatorRenderer"),
    ("sluice_gate", housings.sluice, "walnut", "SluiceRenderer"),
    ("resonance_lift", housings.lift, "copper", "LiftRenderer"),
    ("sapphire_dynamo", housings.dynamo, "sapphire", "DynamoRenderer"),
    ("sapphire_motor", housings.motor, "patina", "MotorRenderer")
]
BRICKS = ["minecraft:bricks", "minecraft:stone_bricks", "minecraft:deepslate_bricks",
          "minecraft:tuff_bricks", "minecraft:mud_bricks", "minecraft:polished_blackstone_bricks"]

LABELS = {
    "forward": ("传动轴正转", "Shaft turning forward"),
    "reverse": ("传动轴反转", "Shaft turning in reverse"),
    "matched": ("晶体已对上节拍", "Crystal in sync"),
    "receiving": ("晶体收到蓝晶信号", "Receiving a sapphire signal"),
    "waiting": ("等待原料或下一拍", "Waiting for input or the next pulse"),
    "mill_recipe": ("转轴驱动 · %s 刻", "Shaft · %s ticks"),
    "pulse_recipe": ("振荡器 %s 刻 × %s", "%s ticks × %s cycles"),
    "pattern_recipe": ("亮 %s 刻 灭 %s 刻 × %s", "%s ticks on, %s off × %s"),
    "dynamo_ports": ("两侧接轴，背面供电，上下通电制动", "Shaft on either side · Power out at back · Signal above or below to stop"),
    "motor_ports": ("背面接电，两侧接轴，上下通电启动", "Power in at back · Shaft on either side · Signal above or below to start"),
    "meter": ("储电 %s/%s E · 功率 %s E/t", "Stored %s/%s E · Power %s E/t"),
    "battery": ("电池 %s/%s E", "Battery %s/%s E"),
    "no_transfer": ("机内 %s E · 电池 %s E", "Machine %s E · Battery %s E"),
    "idle": ("传动已停止", "Drive stopped"),
    "running": ("传动正常", "Drive engaged"),
    "incomplete": ("结构不完整", "Incomplete structure"),
    "connect": ("沿轴线接入水轮", "Connect a water wheel along the axle"),
    "opposed": ("两端水轮转向相反", "Wheels are turning against each other"),
    "brake": ("信号制动中", "Brake engaged"),
    "clear_wheel": ("轮心周围留出 3×3 空间", "Clear a 3×3 area around the hub"),
    "clear_mill_wheel": ("大水轮需要直径 13 格、厚 3 格的空间", "Clear a wheel bay 13 blocks across and 3 deep"),
    "flow": ("让活水沿轮缘流动", "Run flowing water along the rim"),
    "resonator_feed": ("两侧接蓝晶线 · 投入紫水晶碎片、蓝宝石或玻璃板", "Wire either side · Insert an amethyst shard, sapphire or glass pane"),
    "return_input": ("潜行空手右键取回旧原料", "Sneak and use with an empty hand to recover the old input"),
    "period": ("振荡器 %s 刻", "Oscillator · %s ticks"),
    "pattern": ("亮 %s 刻，灭 %s 刻", "On %s ticks, off %s ticks"),
    "resonance": ("%s · %s · 已匹配 %s/%s", "%s · %s · Matched %s/%s"),
    "collect": ("先空手取走成品", "Collect the output with an empty hand first"),
    "feed": ("手持原料右键投料", "Use a raw material to load the machine"),
    "progress": ("加工中  %s / %s 刻", "Processing  %s / %s ticks"),
    "occupied": ("进料口已满或原料不同", "Input is full or contains another material"),
    "gate_frame": ("横梁两端各接两根原木，最外侧向下延伸两格", "Add two logs on each side and two down at both ends"),
    "gate_blocked": ("通道有阻挡，已收起闸板", "Channel obstructed, gate raised"),
    "gate_open": ("开闸", "Gate open"),
    "gate_close": ("关闸", "Gate closed"),
    "signal_open": ("信号保持开闸", "Held open by signal"),
    "lift_frame": ("检查站台边框、玻璃和中央底座", "Check the rim, glass and crystal base"),
    "another_floor": ("在同一列搭建同向站台", "Build another aligned landing"),
    "too_many": ("每条井道最多 16 层", "Up to 16 stops per shaft"),
    "invalid_floor": ("没有对应楼层", "No matching stop"),
    "this_floor": ("已在目标层", "Already at this stop"),
    "address": ("角点选择第 %s 层", "Corner signals select stop %s"),
    "floor": ("目标 %s 层  ·  高度 %s", "Stop %s  ·  Height %s"),
    "depart": ("前往第 %s 层", "Travelling to stop %s"),
    "blocked_shaft": ("井道或出口被挡", "Shaft or landing blocked"),
    "lift_busy": ("井道正在使用", "Shaft in use")
}
INPUTS = {
    "power/copper_wire": ("绕组铜线", "Winding wire", "sapphirelogic:copper_wire", "c:wires/copper"),
    "mill/grain": ("制粉谷物", "Milling grains", "minecraft:wheat", "c:crops/wheat"),
    "mill/sapphire": ("研磨用蓝宝石", "Milling sapphires", "sapphirelogic:sapphire", "c:gems/sapphire"),
    "mill/reeds": ("制线芦苇", "Fiber reeds", NAMESPACE + ":amber_reed", ""),
    "mill/cobblestone": ("破碎圆石", "Crushing stone", "minecraft:cobblestone", ""),
    "mill/gravel": ("制砂砾石", "Gravel for grinding", "minecraft:gravel", ""),
    "resonator/amethyst": ("谐振晶片原料", "Wafer crystals", "minecraft:amethyst_shard", "c:gems/amethyst"),
    "resonator/sapphire": ("谐振蓝宝石原料", "Sapphires for resonance", "sapphirelogic:sapphire", "c:gems/sapphire"),
    "resonator/glass": ("谐振透镜原料", "Lens glass", "minecraft:glass_pane", "")
}


def copper_forms(name):
    """未氧化、三个氧化阶段和涂蜡版本都能用于结构"""
    names = []
    for wax in ("", "waxed_"):
        for age in ("", "exposed_", "weathered_", "oxidized_"):
            names.append("minecraft:" + wax + age + name)
    return names


def frame_material(pack, name, chinese, english, materials):
    """结构判定只读方块标签，整合包可在同一标签中加入其他材料"""
    pack.write_json(DATA + "tags/block/" + name + ".json", {"replace": False, "values": materials})
    pack.addon.text("tag.block." + NAMESPACE + "." + name, chinese, english)


def inputs(pack):
    """通用标签可以补充原料，未安装其他模组时仍保留基础配方"""
    for name, definition in INPUTS.items():
        chinese, english, base, common = definition
        values = [base]
        if common:
            values.append({"id": "#" + common, "required": False})
        pack.write_json(DATA + "tags/item/" + name + ".json", {"replace": False, "values": values})
        key = "tag.item." + NAMESPACE + "." + name.replace("/", ".")
        pack.addon.text(key, chinese, english)


def register(pack):
    """机型清单同时决定背包预览、放置模型、采集标签和回收物"""
    pack.addon.client.append("dev.sapphirelogic.resonance.tools.engineering.WorksTexture::register")
    pack.addon.text("config.jade.plugin_sapphirelogic.drive", "传动状态", "Drive state")
    pack.addon.text("config.jade.plugin_sapphirelogic.resonator", "晶体节拍", "Crystal pulses")
    finish.textures(pack)
    inputs(pack)
    # 其他模组可以按通用面粉标签识别磨坊产物，原有烘焙配方仍只收本模组小麦粉
    pack.append_tag("c", "item", "flours", NAMESPACE + ":flour")
    pack.append_tag("c", "item", "flours/wheat", NAMESPACE + ":flour")
    pack.addon.text("tag.item.c.flours", "面粉", "Flours")
    pack.addon.text("tag.item.c.flours.wheat", "小麦粉", "Wheat Flour")
    posts = ["#minecraft:logs", "#minecraft:planks"] + BRICKS
    frame_material(pack, "sluice_frame", "闸门框架", "Sluice frame", posts)
    pack.addon.text("block." + NAMESPACE + ".gate_panel", "挡水片", "Sluice Shutter")
    root = "assets/" + NAMESPACE + "/"
    pack.write_json(root + "models/block/gate_panel.json", {
        "textures": {"particle": NAMESPACE + ":block/works/walnut"}, "elements": []
    })
    pack.write_json(root + "blockstates/gate_panel.json", {
        "variants": {"": {"model": NAMESPACE + ":block/gate_panel"}}
    })
    frame_material(pack, "lift_corners", "升降台铜角", "Lift corners", copper_forms("cut_copper"))
    frame_material(pack, "lift_frame", "升降台边框", "Lift frame",
                   ["minecraft:stone", "minecraft:smooth_stone", "minecraft:polished_andesite"] + BRICKS)
    frame_material(pack, "lift_glass", "升降台玻璃", "Lift glass",
                   ["minecraft:glass", "minecraft:blue_stained_glass", "minecraft:light_blue_stained_glass",
                    "minecraft:cyan_stained_glass", "minecraft:tinted_glass"])
    frame_material(pack, "lift_core", "升降台底座", "Lift base", ["minecraft:amethyst_block"])
    pack.addon.text("entity." + NAMESPACE + ".lift_car", "升降吊篮", "Lift Car")
    for key, terms in LABELS.items():
        pack.addon.text("works." + NAMESPACE + "." + key, terms[0], terms[1])
    for name, builder, particle, renderer in MACHINES:
        housings.export(pack, name, builder, particle, renderer)
        mineable(pack, name)
    core.register(pack)
    mineable(pack, core.SEAL)


def mineable(pack, name):
    """门芯和机械共用镐采标签、爆炸判定与方块回收规则"""
    block = NAMESPACE + ":" + name
    pack.append_tag("minecraft", "block", "mineable/pickaxe", block)
    entry = {"type": "minecraft:item", "name": block}
    pack.write_json(DATA + "loot_table/blocks/" + name + ".json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [entry], "condition": {"type": "minecraft:survives_explosion"}}]
    })
