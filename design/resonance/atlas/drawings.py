"""各建筑的分层施工图和演算庭的交互接线图"""
from buildings import waterworks
from buildings.names import STRUCTURE_NAMES
from buildings.survey import LANDMARKS
from pipeline.manifest import NAMESPACE
from computer.assembly import ORIGIN
from placement import Placement

PARTS = {"sapphire_lever": "蓝晶拉杆", "sapphire_lamp": "蓝晶指示灯", "sapphire_button": "蓝晶按钮",
         "amethyst_oscillator": "紫晶振荡器", "memory_cell": "蓝晶存储单元", "sapphire_dust": "蓝晶粉", "wire_crossing": "双层蓝晶线",
         "and_gate": "与门", "not_gate": "非门", "or_gate": "或门",
         "xor_gate": "异或门", "nor_gate": "或非门", "nand_gate": "与非门", "xnor_gate": "同或门"}
LEVELS = {
    "bell_tower": ("Belfry", [(4, "钟台"), (7, "侧钟"), (16, "屋檐")]),
    "loom_house": ("Workshop", [(1, "地板"), (2, "工作区"), (5, "铜梭轮轴")]),
    "tide_weir": ("Weir", [(0, "水线"), (4, "桥面"), (5, "水尺拉杆")])
}


def registration(name):
    """原版材料补上命名空间，模组器件保留自己的注册名"""
    if ":" in name:
        return name
    return "minecraft:" + name


def stone_title(names, name):
    """模组器件优先使用中文名称，游戏材料沿用资源包的译文"""
    if name.startswith("sapphirelogic:"):
        key = name.split(":")[1]
        return PARTS.get(key, name)
    if name.startswith(NAMESPACE + ":"):
        return names.get(name, name)
    return names.get("block.minecraft." + name, name)


def regional_drawings():
    """自然生成的建筑以局部坐标展示，转向和实际海拔随种子变化"""
    results = []
    for landmark in LANDMARKS:
        site = landmark.build()
        # 施工图只收录提供线索的三处地标，驿站和风向台没有分层图纸
        if site.name not in LEVELS:
            continue
        filename, levels = LEVELS[site.name]
        title = STRUCTURE_NAMES[site.name][0]
        results.append(Drawing(site, filename, title, levels))
    return results


class Drawing:
    """一份图纸负责标题、朝向、常用高度和自己的材料表"""

    def __init__(self, site, filename, title, levels):
        """接收建筑及常用施工层，默认使用建筑自己的原点"""
        self.site = site
        self.filename = filename
        self.title = title
        self.levels = levels
        self.origin = (0, 0, 0)
        self.description = "按未旋转的模板显示局部坐标。野外生成时，朝向和海拔以游戏为准。"

    def annotate(self, plan):
        """图纸记录实际放置的非空气方块总数，不重复计入空旷处"""
        plan["total"] = sum(plan["counts"].values())

    def page(self, template):
        """按最高点和各层的用途替换快捷按钮，保留统一的图纸控件"""
        start = template.index('<div id="shortcuts">')
        end = template.index('<label for="view">')
        top = self.site.bounds()[1][1] + self.origin[1]
        buttons = ['<div id="shortcuts">']
        buttons.append(f'<button data-view="roof" data-level="{top}">总平面</button>')
        for height, label in self.levels:
            buttons.append(f'<button data-view="layer" data-level="{height}">{label}</button>')
        buttons.append("</div>")
        page = template[:start] + "\n".join(buttons) + template[end:]
        page = page.replace("Materials.csv", self.filename + ".csv")
        page = page.replace("回声谷方块分层图", self.title + "方块分层图")
        page = page.replace("逐层施工图", self.title + " · 逐层施工图")
        page = page.replace("上北下南，", self.description + "上北下南，")
        start = page.index("<title>")
        end = page.index("</title>")
        return page[:start] + "<title>" + self.title + " · 谐振界施工图" + page[end:]


class WaterworksDrawing(Drawing):
    """使用教学模板的实际机位和同一份方块清单，不在网页里重画传动轴"""
    TILES = {
        "water_wheel": ("轮", "#98552c"), "drive_shaft": ("轴", "#68422c"),
        "stone_mill": ("磨", "#49605e"), "resonance_kiln": ("晶", "#7244c0"),
        "sapphirelogic:amethyst_oscillator": ("振", "#8a58af"), "smoker": ("烤", "#694430"),
        "sapphire_dynamo": ("发", "#114ba3"), "sapphire_motor": ("电", "#00787c"),
        "resonance_lift": ("升", "#5e4c8a"), "sluice_gate": ("闸", "#16675a")
    }

    def __init__(self, origin):
        """有实测坐标时标出试玩存档的位置，其他情况下以模板甲板为零层"""
        levels = []
        for offset, label in [(0, "甲板"), (1, "水道与下站"), (2, "传动轴"), (3, "水闸"), (13, "上站")]:
            levels.append((offset + origin[1], label))
        super().__init__(waterworks.build(), "Waterworks", "湖畔水工坊", levels)
        self.origin = origin
        self.description = "看传动轴层的「磨」和「烤」，把小麦磨成粉再烤面包。右边从「振」接蓝晶线到「晶」。"
        if origin[1] != 0:
            self.description = "图中使用试玩存档的实际坐标。" + self.description

    def annotate(self, plan):
        """按机型加汉字，图纸缩小或颜色不明显时也能分辨设备"""
        super().annotate(plan)
        plan["cellSize"] = 30
        plan["startLayer"] = self.origin[1] + 2
        for tile in plan["states"]:
            key = tile["name"].removeprefix(NAMESPACE + ":")
            if key in self.TILES:
                symbol, color = self.TILES[key]
                tile["symbol"] = symbol
                tile["color"] = color


class CircuitDrawing(Drawing):
    """每条线附上来源和去向，使用玩家在演算庭看到的世界坐标"""

    def __init__(self, machine, location=None):
        """同一份布线在教学站和试玩存档中有不同的海拔、方向和原点"""
        self.machine = machine
        name = "Computer"
        title = "固定教学站"
        if location is None:
            location = Placement(ORIGIN)
        else:
            name = "CloudCourt"
            title = "云上演算庭"
        self.location = location
        height = location.origin[1]
        levels = [(height - 29, "下层机架"), (height - 18, "等号与零"), (height - 16, "数字键"),
                  (height - 7, "算式灯"), (height, "四位主板"), (height + 6, "上层寄存器"),
                  (height + 12, "译码板"), (height + 20, "停机星"), (height + 25, "上档算珠")]
        site = location.project(machine.structure())
        super().__init__(site, name, title, levels)
        self.origin = location.origin
        self.description = "坐标对应" + title + "。选「只看电路」后点击粉线或门，追踪来源和去向。金色为门，蓝色为粉线。点交叉格可依次查看下层和上层。"

    def annotate(self, plan):
        """在器件与粉线的坐标格上标记线路名和端点，交叉的线按高度区分"""
        super().annotate(plan)
        traces = {}
        lower = CalculatorDrawing(self.machine.calculator, self.location)
        lower.register(traces)
        board = self.machine.board
        for name in board.terminals:
            drivers = board.drivers.get(name, [name])
            labels = []
            for driver in drivers:
                part = board.sources[driver]
                labels.append(board.sections[driver] + " · " + self.location.address(part))
            traces[name] = {"from": " 或 ".join(labels), "to": [], "length": 0}
        for part in board.components.values():
            for source in part.inputs:
                section = board.sections[part.name]
                traces[source]["to"].append(section + " · " + self.location.address(part))
        plan["traces"] = traces
        for cell in plan["cells"]:
            point = self.location.local(cell)
            if point[1] < -1:
                lower.annotate(cell, point)
                continue
            if point in self.machine.network:
                signal = self.machine.network[point]
                cell.append(signal)
                traces[signal]["length"] = traces[signal]["length"] + 1
                if point in board.crossings:
                    upper = board.crossings[point][1]
                    cell.append([upper])
                    traces[upper]["length"] = traces[upper]["length"] + 1
            # 拉杆下的指示灯直接读取本格上方，不另占一根粉线
            if point[1] == -1:
                above = (point[0], 0, point[2])
                control = board.components.get(above)
                if control is not None and control.kind == "lever":
                    cell.append(control.output)
                    traces[control.output]["to"].append(self.location.location("底灯", point))
                    continue
            if point in board.components:
                part = board.components[point]
                signal = part.output
                if part.kind == "lamp":
                    signal = part.inputs[0]
                cell.append(signal)
                cell.append(part.inputs)
        for state in plan["states"]:
            key = state["name"]
            if key.endswith("_gate"):
                state["color"] = "#de8d24"
            elif key == "sapphirelogic:wire_crossing":
                state["color"] = "#0698ae"
                state["symbol"] = "╪"
            elif key == "sapphirelogic:sapphire_dust":
                state["color"] = "#1e70bb"
            elif key.startswith("sapphirelogic:"):
                state["color"] = "#0b7562"


class CalculatorDrawing:
    """把下层接线按操作、存储和显示区域分组，避免与上层同名信号混在一起"""
    GROUPS = {
        "keys": "按键", "left": "左输入", "right": "右输入", "compare": "比较",
        "operand": "输入转换", "addition": "加减法", "product": "乘法", "divide": "除法",
        "root": "开方", "angles": "三角函数", "sequencer": "显示时序", "symbols": "符号",
        "units": "个位", "tens": "十位", "hundreds": "百位与千位", "answer": "读数"
    }

    def __init__(self, rack, location):
        """缓存器件名和坐标，标注几十万格建筑时按位置查表"""
        self.rack = rack
        self.location = location
        self.names = {}
        self.ports = {}
        for name, part in rack.board.parts.items():
            section = self.GROUPS.get(part.section, "译码")
            self.names[name] = "下层 · " + section + " · " + name

    def register(self, traces):
        """分别记录每根线的起点、接收点及铺线所需的粉末数量"""
        panel = self.rack.panel
        positions = self.rack.positions.copy()
        positions.update(panel.buttons)
        for name, point in positions.items():
            address = self.location.location(name, point)
            length = len(self.rack.paths[name])
            traces[self.names[name]] = {"from": address, "to": [], "length": length}
        for name, part in self.rack.board.parts.items():
            point = positions[name]
            pins = []
            for source in part.inputs:
                if source:
                    pins.append(self.names[source])
                    traces[self.names[source]]["to"].append(self.location.location(name, point))
            self.ports[point] = [self.names[name], pins]
        for point, label in panel.lamps.items():
            signal = self.rack.board.outputs[label]
            traces[self.names[signal]]["to"].append(self.location.location(label, point))
            self.ports[point] = [self.names[signal]]

    def annotate(self, cell, point):
        """每个交叉点存两条线，点相同的位置能依次切换"""
        if point in self.rack.network:
            cell.append(self.names[self.rack.network[point]])
            if point in self.rack.board.crossings:
                upper = self.rack.board.crossings[point][1]
                cell.append([self.names[upper]])
        elif point in self.ports:
            cell.extend(self.ports[point])
