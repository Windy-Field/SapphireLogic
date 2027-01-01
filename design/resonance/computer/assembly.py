"""从实际门脚与走线生成演算庭，运行时不使用命令方块或计算脚本"""
import json
from pathlib import Path

from buildings.court import court
from buildings.vault import store_register
from computer.casework import bezel
from computer.calculator.rack import Rack
from computer.compact import CompactRouter, shared_tracks
from computer.continuity import CHUNK_SIZE, inspect
from computer.layout import design
from computer.panel import controls
from computer.netlist import BINARY, Pixel
from computer.traces import wire_state, crossing_state
from computer.routing import Router, WEST, NORTH, EAST, SOUTH
from computer.symmetry import inspect_front
from computer.testbench import Bench
from pipeline import notices
from pipeline.arrival import Arrival, landing
from pipeline.structure import Structure
from pipeline.tiles import write_tiles
from worldgen.courts import register_court

ORIGIN = (256, 264, 0)
TRACE = "smooth_quartz"
EDGE = "waxed_cut_copper"
GROUPS = {"logic": "polished_blackstone", "memory": "deepslate_tiles", "clock": "polished_tuff",
          "input": "deepslate_bricks", "panel": "dark_prismarine"}


def routes(board, folder):
    """相同的器件位置可复用上次的布线，修改线路规则或接线清单后重新计算"""
    path = folder / "wiring.json"
    files = ("routing.py", "compact.py", "layout.py", "netlist.py", "screen.py", "control.py", "registers.py", "arithmetic.py", "inputs.py")
    revision = []
    for name in files:
        source = Path(__file__).with_name(name)
        revision.append(source.stat().st_mtime_ns)
    if path.exists():
        record = json.loads(path.read_text(encoding="utf-8"))
        if record["revision"] == revision:
            paths = {}
            for name, points in record["paths"].items():
                paths[name] = set(map(tuple, points))
            return paths
    initial = Router(board).route()
    paths = CompactRouter(board, initial).simplify()
    lines = {}
    for name, points in paths.items():
        lines[name] = sorted(points)
    record = {"revision": revision, "paths": lines}
    path.write_text(json.dumps(record, ensure_ascii=False), encoding="utf-8")
    return paths


def zone(x, z):
    """不同功能的区域用不同材质铺底，便于沿线检修"""
    if z < -5:
        return "memory"
    if x < -13:
        return "input"
    if z < 12:
        return "logic"
    if x > 10:
        return "clock"
    return "panel"


def wire_floor(name):
    """时钟、复位、地址与普通数据线各有配色，不参与信号计算"""
    if name in ("commit", "sample", "hold", "cycle", "osc", "return"):
        return "yellow_terracotta"
    if name == "reset":
        return "pink_terracotta"
    if name.startswith(("select", "address", "pc", "inv_pc")):
        return "lime_terracotta"
    if name.startswith(("acc", "flag", "done")):
        return "light_blue_concrete"
    return TRACE


def device_block(device, signals):
    """只使用玩家可以从模组里拿到的门、灯、按钮和拉杆"""
    facing = device.facing
    if device.kind == "lamp":
        lit = str(signals[device.inputs[0]]).lower()
        return "sapphirelogic:sapphire_lamp[lit=" + lit + "]"
    power = str(signals[device.name]).lower()
    if device.kind in BINARY or device.kind == "not":
        name = "sapphirelogic:" + device.kind + "_gate"
        return f"{name}[facing={facing},powered={power}]"
    name = "sapphirelogic:sapphire_" + device.kind
    return f"{name}[face=floor,facing=north,powered={power}]"


def circuitry(site, board, network):
    """搭好每段粉线的表面和过线桥，机器开机时寄存器清零"""
    boot = Bench(board).signals
    for point, device in board.components.items():
        x, y, z = point
        base = EDGE
        if device.kind == "lever":
            # 直接把灯垫在拉杆下面，亮为 1，灭为 0。灯只读信号，不会向旁边供电
            active = str(boot[device.name]).lower()
            base = "sapphirelogic:sapphire_lamp[lit=" + active + "]"
        if not isinstance(device, Pixel):
            site.put(x, y - 1, z, base)
        site.put(x, y, z, device_block(device, boot))
    for point in sorted(network):
        x, y, z = point
        name = network[point]
        below = (x, y - 1, z)
        support = board.components.get(below)
        # 竖笔画中，下方的灯本身就是蓝晶粉的支撑面
        on_lamp = isinstance(support, Pixel) and support.contact == point
        if not on_lamp:
            if below in network or support is not None:
                raise ValueError("支架覆盖了电路 " + str(point))
            site.put(x, y - 1, z, wire_floor(name))
        if point in board.crossings:
            state = crossing_state(board.crossings[point], boot)
        else:
            state = wire_state(point, network, board.components, boot[name])
        site.put(x, y, z, state)
    # 长跨线桥增加间隔支柱，交叉点必须保留净空
    for x, y, z in sorted(network):
        if y < 2 or (x + z) % 5 != 0:
            continue
        if (x, z) in board.clear:
            continue
        for high in range(y - 2, -1, -1):
            if (x, high, z) in site.blocks or (x, high - 1, z) in network:
                break
            site.put(x, high, z, "cyan_stained_glass")


class Machine:
    """模板和逐层接线图共用同一组器件坐标、线路与连通性检查"""

    def __init__(self, folder):
        """在构建目录读取或计算布线，任何短路和断线都会中止组装"""
        if ORIGIN[0] % CHUNK_SIZE != 0 or ORIGIN[2] % CHUNK_SIZE != 0:
            raise ValueError("主板原点必须对准区块边缘，保证锁存器完整")
        self.board = design()
        paths = routes(self.board, folder)
        shared_tracks(self.board, paths)
        self.network = inspect(self.board, paths)
        self.calculator = Rack(folder)

    def structure(self):
        """按地板、电路、面板和回廊的顺序搭建演算庭"""
        site = Structure("tide_court")
        for x in range(WEST - 1, EAST + 2):
            for z in range(NORTH - 1, SOUTH + 2):
                site.put(x, -1, z, GROUPS[zone(x, z)])
        circuitry(site, self.board, self.network)
        controls(site)
        bezel(site)
        inspect_front(site)
        court(site)
        store_register(site)
        self.calculator.install(site)
        return site


def export_machine(pack):
    """只在首次到访时放置实体方块，玩家之后的接线与程序会保留"""
    machine = Machine(pack.folder)
    site = machine.structure()
    register_court(pack, site)
    commands = write_tiles(pack, site, "computer", ORIGIN)
    lower, upper = site.bounds()
    x, y, z = ORIGIN
    corners = (x + lower[0], z + lower[2], x + upper[0], z + upper[2])
    visit = Arrival(pack, "tide_computer", "sl_cpu_visit", f"{x} {y} {z}", corners)
    # 已经建好的旧教学站只有上层，不能把玩家送到尚不存在的下层看台
    floor = "block 256 253 43 minecraft:spruce_planks"
    visit.write("computer", "256.5 294 0.5 0 20", [
        "execute if " + floor + " run " + landing(pack, "lower", 256.5, 254, 43.5, 180, 8),
        "execute unless " + floor + " run " + landing(pack, "upper", 256.5, 265, 43.5, 180, -8),
        "title @s title " + notices.COURT,
        "execute if " + floor + " run tellraw @s " + notices.ARITHMETIC,
        "execute unless " + floor + " run tellraw @s " + notices.ORIGINAL
    ], commands)
