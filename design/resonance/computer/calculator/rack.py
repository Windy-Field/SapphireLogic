"""把下层机架的每根导线还原为真实方块，生成前核对所有接头和支架"""
from collections import defaultdict

from computer.calculator.checks import Bench
from computer.calculator import furniture
from computer.calculator.design import calculator
from computer.calculator.panel import WIRE_END
from computer.calculator.planner import draw
from computer.compact import shared_tracks
from computer.continuity import flood, through
from computer.traces import WIRE, CROSSING, wire_state, crossing_state
from computer.netlist import STEPS

SIDES = ("north", "east", "south", "west")
LAMP = "sapphirelogic:sapphire_lamp"
MEMORY = "sapphirelogic:memory_cell"
BUTTON = "sapphirelogic:sapphire_button"
SECTIONS = {
    "keys": "lime_terracotta", "sequencer": "yellow_terracotta",
    "operand": "cyan_terracotta", "addition": "light_blue_concrete",
    "product": "blue_terracotta", "divide": "orange_terracotta",
    "root": "green_terracotta", "angles": "purple_terracotta",
    "answer": "light_blue_terracotta", "symbols": "waxed_oxidized_cut_copper"
}


class Rack:
    """下层只使用主模组已有的方块，工作时不需要命令方块或附加计算器"""

    def __init__(self, folder):
        """蓝晶粉像游戏里一样按相邻位置连通，不允许仅靠线名跨过空格"""
        self.board = calculator()
        self.panel = self.board.panel
        self.paths = defaultdict(set)
        self.positions = {}
        self.network = {}
        self.components = {}
        self.faces = {}
        self.boot = Bench(self.board, 1).state
        layout = draw(self.board, folder / "decimal")
        for line in layout.read_text(encoding="ascii").splitlines():
            fields = line.split()
            pos = tuple(map(int, fields[2:5]))
            name = fields[1]
            if fields[0] == "device":
                self.positions[name] = pos
                self.components[pos] = self.board.parts[name]
                self.faces[name] = fields[5]
            else:
                self.paths[name].add(pos)
                self.network[pos] = name
        shared_tracks(self.board, self.paths)
        for pos, pair in self.board.crossings.items():
            self.network[pos] = pair[0]
        self.inspect()

    def inspect(self):
        """逐条检查按钮、门脚、存储单元与灯，确保模板里能沿实体导线走通"""
        if set(self.paths) != set(self.board.parts):
            raise ValueError("机架缺少信号")
        if len(self.positions) != len(self.components):
            raise ValueError("有元件放在同一格")
        for name, path in self.paths.items():
            if flood(next(iter(path)), path) != path:
                raise ValueError("蓝晶线断开 " + name)
        for point, name in self.panel.tracks.items():
            if self.network.get(point) != name:
                raise ValueError("固定端口没接上 " + str(point))
        for name, part in self.board.parts.items():
            if part.kind == "button":
                self.check_contact(self.panel.buttons[name], name)
            else:
                self.check_pins(part)
        for point, label in self.panel.lamps.items():
            self.check_contact(point, self.board.outputs[label])
        for point, signal in self.network.items():
            self.check_wire(point, signal)

    def verify(self, site):
        """装饰完毕后逐格复查按键、灯、线路、门和存储单元"""
        for pos, signal in self.network.items():
            x, y, z = pos
            above = site.blocks.get((x, y + 1, z), "")
            if above and "glass" not in above and not above.startswith(BUTTON):
                for dx, dz in STEPS.values():
                    if (x + dx, y + 1, z + dz) in self.network:
                        raise ValueError("台阶上方被挡住 " + signal + " " + str(pos) + " " + above)
            expected = WIRE
            if pos in self.board.crossings:
                expected = CROSSING
            if not site.blocks[pos].startswith(expected + "["):
                raise ValueError("蓝晶线被挡住 " + str(pos))
        for pos, part in self.components.items():
            kind = "sapphirelogic:" + part.kind + "_gate"
            if part.kind == "memory":
                kind = MEMORY
            if not site.blocks[pos].startswith(kind + "["):
                raise ValueError("元件被挡住 " + part.name)
        for pos in self.panel.lamps:
            if not site.blocks[pos].startswith(LAMP + "["):
                raise ValueError("显示灯被挡住 " + str(pos))
        for pos in self.panel.buttons.values():
            if not site.blocks[pos].startswith(BUTTON + "["):
                raise ValueError("按键被挡住 " + str(pos))
        print("Decimal rack", len(self.components), "devices,", len(self.network), "traces,",
              len(self.panel.buttons), "buttons,", len(self.panel.lamps), "lamps")

    def check_wire(self, point, signal):
        """当前平面与相邻的两级台阶中，每个方向只能找到一条对应线路"""
        x, y, z = point
        if point in self.components or point in self.panel.lamps:
            raise ValueError("粉线压住元件 " + str(point))
        if (x, y - 1, z) in self.network or (x, y - 1, z) in self.components:
            raise ValueError("粉线没有支撑空间 " + str(point))
        for side, (east, south) in STEPS.items():
            count = 0
            for rise in (0, 1, -1):
                target = (x + east, y + rise, z + south)
                if target in self.network:
                    count = count + 1
                    current = through(self.board, self.network, point, side)
                    other = through(self.board, self.network, target, side)
                    if rise and (point in self.board.crossings or target in self.board.crossings):
                        raise ValueError("盖板接到了斜坡 " + str(point))
                    if other != current or count > 1:
                        raise ValueError("粉线误接 " + str(point) + " " + signal + " " + other)

    def check_contact(self, point, name):
        """指示灯和按钮能接六个方向，所以还要检查上下两面"""
        x, y, z = point
        found = set()
        for east, south in STEPS.values():
            found.add(self.network.get((x + east, y, z + south)))
        found.add(self.network.get((x, y + 1, z)))
        found.add(self.network.get((x, y - 1, z)))
        found.discard(None)
        if found != {name}:
            raise ValueError("按钮或灯接入了额外信号 " + str(point) + " " + str(found))

    def check_pins(self, part):
        """由放置朝向重新算出前、后、左、右，尤其检查存储单元的时钟和复位"""
        x, y, z = self.positions[part.name]
        facing = SIDES.index(self.faces[part.name])
        expected = [part.name, "", "", ""]
        if part.kind == "memory":
            expected[2] = part.inputs[0]
            expected[3] = part.inputs[1]
            expected[1] = part.inputs[2]
        elif part.kind == "not":
            expected[2] = part.inputs[0]
        else:
            expected[3] = part.inputs[0]
            expected[1] = part.inputs[1]
        for side, signal in enumerate(expected):
            direction = SIDES[(facing + side) % 4]
            east, south = STEPS[direction]
            target = (x + east, y, z + south)
            if self.network.get(target, "") != signal:
                raise ValueError("端口误接 " + part.name + " " + direction)

    def install(self, site):
        """先安机架和支撑，再铺粉。初始电平来自整套门在清零后的稳定状态"""
        for pos, part in self.components.items():
            self.support(site, pos, "waxed_cut_copper")
            active = str(bool(self.boot[part.name])).lower()
            face = self.faces[part.name]
            block = "sapphirelogic:" + part.kind + "_gate"
            if part.kind == "memory":
                block = MEMORY
            self.place(site, pos, f"{block}[facing={face},powered={active}]")
        for pos, label in self.panel.lamps.items():
            high = bool(self.boot[self.board.outputs[label]])
            self.place(site, pos, LAMP + "[lit=" + str(high).lower() + "]")
        for pos, name in self.network.items():
            part = self.board.parts[name]
            material = SECTIONS.get(part.section, "smooth_quartz")
            if name == "clear":
                material = "pink_terracotta"
            self.support(site, pos, material)
            self.place(site, pos, self.wire(pos, name))
        for pos, base in self.panel.housing.items():
            self.place(site, pos, base)
        for pos in self.panel.buttons.values():
            self.place(site, pos, BUTTON + "[face=wall,facing=south,powered=false]")
        furniture.install(site, self)

    def wire(self, point, name):
        """粉线按四面分别接线，按钮下方的引线用盖板保护"""
        if point in self.board.crossings:
            return crossing_state(self.board.crossings[point], self.boot)
        covered = point in self.panel.tracks and point[2] >= WIRE_END
        return wire_state(point, self.network, self.components, bool(self.boot[name]), covered)

    def support(self, site, point, material):
        """灯窗的下笔可以托住粉线。下层有爬坡时改用玻璃，避免封住下层的净空"""
        x, y, z = point
        below = (x, y - 1, z)
        if below in self.panel.lamps:
            return
        if (x, y - 2, z) in self.network:
            material = "light_blue_stained_glass"
        self.place(site, below, material)

    def place(self, site, point, state):
        """机架与屋架不能互相覆盖，发生重叠时直接中止构建"""
        if point in site.blocks:
            raise ValueError("机架被遮挡 " + str(point) + " " + site.blocks[point] + " " + state)
        site.put(point[0], point[1], point[2], state)
