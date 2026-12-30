"""检查生成的建筑、信号和实际写入压缩包的模板"""
import gzip
import json

from buildings.survey import LANDMARKS
from computer.calculator.checks import check as check_calculator
from computer.assembly import Machine, ORIGIN
from computer.traces import WIRE, CROSSING
from computer.inputs import COLUMNS, PROGRAM, ROWS
from computer.netlist import BINARY
from computer.testbench import check_run, check_screen, check_words
from pipeline.manifest import NAMESPACE
from pipeline.tiles import write_tiles
from treasure.survey import SURVEY
from worldgen.courts import EXTENT
from worldgen.distribution import ROADS, SKYLINE, VILLAGE, ISLETS
from worldgen.terrain import REGIONS

ROOT = "data/sapphirelogic/"
INPUTS = {"sapphire_lever", "sapphire_button"}
DISPLAY = "sapphire_lamp"
REQUIRED_WIDTH = 6


def check_template(archive, site, extent=48):
    """直接读取安装包内的模板，确认图纸的改动已随模组打包"""
    path = ROOT + "structure/ruins/" + site.name + ".nbt"
    if gzip.decompress(archive.read(path)) != gzip.decompress(site.encode(extent)):
        raise ValueError("安装包内的模板没有更新 " + path)


def check_resident(site, name):
    """每座建筑只安置一只对应生物，重访由原版实体存档接管"""
    if len(site.occupants) != 1 or site.occupants[0].name != NAMESPACE + ":" + name:
        raise ValueError("建筑里的生物不符 " + site.name)


def check_member(archive, group, name):
    """确认候选区可重复、间距合理且建筑确实参与抽取"""
    path = ROOT + "worldgen/structure_set/ruins/" + group + ".json"
    settings = json.loads(archive.read(path))
    placement = settings["placement"]
    if placement["type"] != "minecraft:random_spread" or "count" in placement:
        raise ValueError("结构数量受到限制 " + name)
    if placement["spacing"] <= placement["separation"]:
        raise ValueError("区块间距不正确 " + name)
    key = "sapphirelogic:ruins/" + name
    for entry in settings["structures"]:
        if entry["structure"] == key and entry["weight"] > 0:
            return
    raise ValueError("结构未参与选址 " + name)


def check_landmarks(archive, materials):
    """核对注册的群系、每座遗迹的生成限定、箱子空间和模板内容"""
    check_member(archive, VILLAGE, VILLAGE)
    source = json.loads(archive.read(ROOT + "dimension/resonance.json"))
    regions = source["generator"]["biome_source"]["biomes"]
    saved = set()
    for entry in regions:
        saved.add(entry["biome"])
    for region in REGIONS:
        if "sapphirelogic:" + region.name not in saved:
            raise ValueError("群系未加入地形生成 " + region.name)
        archive.read(ROOT + "worldgen/biome/" + region.name + ".json")
    rewards = {}
    for chest in SURVEY:
        rewards[chest.path] = chest
    for landmark in LANDMARKS:
        site = landmark.build()
        materials(site)
        name = "ruins/" + site.name
        rule = json.loads(archive.read(ROOT + "worldgen/structure/" + name + ".json"))
        if rule["biomes"] != ["sapphirelogic:" + landmark.region]:
            raise ValueError("地标误入其他群系 " + name)
        check_member(archive, ROADS, site.name)
        template = archive.read(ROOT + "structure/" + name + ".nbt")
        if gzip.decompress(template) != gzip.decompress(site.encode()):
            raise ValueError("压缩包内的地标与设计不符 " + name)
        chest = rewards[site.name]
        x, y, z = chest.point
        if site.block_entities.get(chest.point) != chest.metadata():
            raise ValueError("地标战利品缺失 " + name)
        if "lock" in chest.metadata() or site.blocks.get((x, y + 1, z), "air") != "air":
            raise ValueError("地标的箱子无法直接打开 " + name)


def placements(archive, area):
    """读取指定地点的首次建造函数，逐行取出所有模板名和放置坐标"""
    path = ROOT + "function/resonance/" + area + "/build.mcfunction"
    contents = archive.read(path).decode("utf-8")
    commands = []
    for line in contents.splitlines():
        prefix, separator, arguments = line.partition(" run place template ")
        if separator:
            commands.append("place template " + arguments)
    return commands


def check_computer(archive, logic):
    """检查原版包不带计算机，模组包的每个片段都能由首次抵达函数放置"""
    files = set(archive.namelist())
    folder = ROOT + "structure/computer/"
    entry = ROOT + "function/resonance/computer"
    pieces = set()
    for path in files:
        if path.startswith(folder) and path.endswith(".nbt"):
            pieces.add(path)
    if bool(pieces) != logic or (entry + ".mcfunction" in files) != logic:
        raise ValueError("演算庭和版本不匹配")
    for kind in ("structure", "worldgen/template_pool", "worldgen/structure"):
        suffix = ".json"
        if kind == "structure":
            suffix = ".nbt"
        path = ROOT + kind + "/ruins/tide_court" + suffix
        if (path in files) != logic:
            raise ValueError("自然演算庭文件与版本不匹配 " + path)
    if not logic:
        return []
    commands = placements(archive, "tide_computer")
    placed = set()
    for command in commands:
        name = command.split()[2].removeprefix("sapphirelogic:")
        key = ROOT + "structure/" + name + ".nbt"
        if key in placed:
            raise ValueError("重复放置模板 " + key)
        placed.add(key)
    if placed != pieces:
        raise ValueError("演算庭模板与放置清单不一致")
    return commands


def check_physical_parts(machine, site, forbidden):
    """禁止控制命令和额外计算器件，核对每根粉线和程序拉杆的初始状态"""
    allowed = set(INPUTS)
    allowed.add(DISPLAY)
    allowed.add("sapphire_dust")
    allowed.add("wire_crossing")
    allowed.add("memory_cell")
    for gate in BINARY + ("not",):
        allowed.add(gate + "_gate")
    for point, state in site.blocks.items():
        name = state.partition("[")[0]
        if name.startswith("sapphirelogic:"):
            if name.split(":")[1] not in allowed:
                raise ValueError("出现额外的电路器件 " + state)
        elif name in forbidden or name.endswith("_ore") or "command_block" in name:
            raise ValueError("不应使用的方块 " + state)
        if name in (WIRE, CROSSING) and point not in machine.network and point not in machine.calculator.network:
            raise ValueError("存在额外粉线 " + str(point))
    for point in machine.network:
        expected = WIRE
        if point in machine.board.crossings:
            expected = CROSSING
        if site.blocks.get(point, "").partition("[")[0] != expected:
            raise ValueError("粉线被覆盖 " + str(point))
    machine.calculator.verify(site)
    if len(PROGRAM) != len(ROWS) or len(COLUMNS) != REQUIRED_WIDTH:
        raise ValueError("程序区尺寸与六位指令格式不符")
    for row in range(len(ROWS)):
        if len(PROGRAM[row]) != REQUIRED_WIDTH or set(PROGRAM[row]) - {"0", "1"}:
            raise ValueError("程序行格式不正确")
        for column in range(len(COLUMNS)):
            x = COLUMNS[column]
            z = ROWS[row] + 2
            active = str(PROGRAM[row][column] == "1").lower()
            if "powered=" + active not in site.blocks[(x, 0, z)]:
                raise ValueError("程序拉杆状态不正确")
            if "lit=" + active not in site.blocks[(x, -1, z)]:
                raise ValueError("程序底灯与拉杆不一致")


def check_machine(pack, archives, forbidden):
    """两份结构共用同一块实际主板，逐格检查后再和打包的模板比较"""
    check_run()
    check_screen()
    check_words()
    check_calculator()
    machine = Machine(pack.folder)
    site = machine.structure()
    check_physical_parts(machine, site, forbidden)
    commands = write_tiles(pack, site, "computer", ORIGIN)
    model = gzip.decompress(site.encode(EXTENT))
    for archive in archives:
        saved = archive.read(ROOT + "structure/ruins/tide_court.nbt")
        if gzip.decompress(saved) != model:
            raise ValueError("自然生成的主板不同于教学版")
        check_member(archive, SKYLINE, "tide_court")
        check_member(archive, SKYLINE, "tide_station")
        check_member(archive, ISLETS, "archive")
        actual = check_computer(archive, True)
        if actual != commands:
            raise ValueError("演算庭模板放置坐标错误")
        for name, template in pack.files.items():
            if name.startswith(ROOT + "structure/computer/"):
                stored = archive.read(name)
                if gzip.decompress(stored) != gzip.decompress(template):
                    raise ValueError("接线图和模板不同步 " + name)
