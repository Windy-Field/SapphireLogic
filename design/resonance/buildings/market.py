"""村民工作站和床。首次建村和旧存档补建共用同一组坐标"""
from pipeline.arrival import function
from pipeline.structure import Structure

STORAGE = "sapphirelogic:echo_vale"


def furniture():
    """东岸磨坊与西岸鹿舍都在床边留一格可供起身的通道"""
    site = Structure("shops")
    site.put(22, 68, -11, "composter")
    site.put(-18, 68, -18, "smithing_table")
    site.put(-15, 68, 9, "bell[attachment=floor,facing=south]")
    bed(site, 24, -16, "yellow")
    bed(site, -15, -20, "cyan")
    return site


def bed(site, x, z, color, height=68):
    """先放床头再放床尾，床的两部分朝向一致"""
    name = color + "_bed"
    site.put(x, height, z - 1, name + "[part=head,facing=north]")
    site.put(x, height, z, name + "[part=foot,facing=north]")


def add_furniture(village):
    """模板内只使用空位，不覆盖炉灶、箱子和过道"""
    for point, block in furniture().blocks.items():
        if village.blocks.get(point, "air") != "air":
            raise ValueError("家具与村屋重叠 " + str(point))
        x, y, z = point
        village.put(x, y, z, block)


def setup_market(pack):
    """旧村落只尝试填充仍为空的家具位置，避免重建整座村庄"""
    commands = ["function sapphirelogic:resonance/echo_vale/altar"]
    commands.append("execute if data storage " + STORAGE + " market_ready run return fail")
    for point, block in furniture().blocks.items():
        x, y, z = point
        if "_bed[" in block:
            if "part=head" in block:
                place_bed(pack, commands, x, y, z, block)
        else:
            commands.append(f"execute if block {x} {y} {z} minecraft:air run setblock {x} {y} {z} minecraft:{block} keep")
    commands.append("data modify storage " + STORAGE + " market_ready set value 1b")
    function(pack, "echo_vale/furnish", commands)


def place_bed(pack, commands, x, y, z, head):
    """床头和床尾必须同时空闲，用一个双格模板保持两个床块完整"""
    name = "vale_beds/" + head.partition("[")[0]
    unit = Structure(name)
    unit.put(0, 0, 0, head)
    unit.put(0, 0, 1, head.replace("part=head", "part=foot"))
    pack.files["data/sapphirelogic/structure/" + name + ".nbt"] = unit.encode()
    clear = f"if block {x} {y} {z} minecraft:air if block {x} {y} {z + 1} minecraft:air"
    commands.append(f"execute {clear} run place template sapphirelogic:{name} {x} {y} {z}")
