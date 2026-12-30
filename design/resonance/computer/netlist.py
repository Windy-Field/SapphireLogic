"""把门电路、输入和显示灯记录成一张接线清单，坐标以机器中心为原点"""

# 方块朝向表示信号的输出方向。北是负 Z
STEPS = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
BINARY = ("and", "nand", "or", "nor", "xor", "xnor")


class Component:
    """保存单个器件的空间位置、朝向、输入名和输出名"""

    def __init__(self, kind, name, x, z, facing, inputs, height=0):
        """输入名称用来寻找上一个器件的输出"""
        self.kind = kind
        self.name = name
        self.output = name
        self.x = x
        self.y = height
        self.z = z
        self.facing = facing
        self.inputs = inputs

    def pins(self):
        """按模组实际的触点规则列出每一格相邻粉线"""
        east, south = STEPS[self.facing]
        front = (self.x + east, self.y, self.z + south)
        if self.kind == "lamp":
            return [(self.inputs[0], front)]
        result = [(self.output, front)]
        if self.kind == "not":
            back = (self.x - east, self.y, self.z - south)
            result.append((self.inputs[0], back))
        if self.kind in BINARY:
            left = (self.x + south, self.y, self.z - east)
            right = (self.x - south, self.y, self.z + east)
            result.append((self.inputs[0], left))
            result.append((self.inputs[1], right))
        return result


class Pixel(Component):
    """数码屏的灯可以从后方、上方或下方读取同一根蓝晶线"""

    def __init__(self, name, position, signal, contact):
        """接收灯的位置和紧邻它的接线坐标，拒绝隔空供电"""
        x, y, z = position
        distance = abs(x - contact[0]) + abs(y - contact[1]) + abs(z - contact[2])
        if distance != 1:
            raise ValueError("像素必须紧贴粉线 " + name)
        super().__init__("lamp", name, x, z, "north", [signal], y)
        self.contact = contact

    def pins(self):
        """返回本灯所在笔画的信号和实际供电点"""
        return [(self.inputs[0], self.contact)]


class Board:
    """接线图只描述实体方块和连线，不在游戏运行过程中执行任何操作"""

    def __init__(self):
        """统一收集所有区域的方块和接线端"""
        self.components = {}
        self.sources = {}
        self.terminals = {}
        self.drivers = {}
        self.fixed = {}
        self.crossings = {}
        self.settings = {}
        self.clear = set()
        self.reserved_space = set()
        self.sections = {}
        self.section = "通用"

    def install(self, title, build):
        """登记功能区的名称，调用该区自己的装配方法"""
        self.section = title
        build(self)

    def gate(self, kind, name, x, z, facing, first, second=None, height=0):
        """加入一只逻辑门，返回这只门的信号名"""
        inputs = [first]
        if second is not None:
            inputs.append(second)
        if kind == "not":
            if len(inputs) != 1:
                raise ValueError("非门应当只有一个输入")
        elif kind not in BINARY or len(inputs) != 2:
            raise ValueError("未知逻辑门或输入数不符 " + name)
        self.add(Component(kind, name, x, z, facing, inputs, height))
        return name

    def bus(self, name, drivers):
        """多个门共用一根蓝晶线。有一个门通电，整根线就通电"""
        if name in self.sources or name in self.drivers or len(drivers) < 2:
            raise ValueError("总线名称或输出端数量有误 " + name)
        self.drivers[name] = list(drivers)
        for driver in drivers:
            device = self.sources[driver]
            if device.output != driver:
                raise ValueError("同一只门不能驱动两根独立总线 " + driver)
            device.output = name
        return name

    def track(self, name, points):
        """保留人工设计的连续线段，让寻路器只连接线段以外的分支"""
        if name in self.fixed:
            raise ValueError("重复布置固定线路 " + name)
        self.fixed[name] = set(points)

    def switch(self, kind, name, x, z, direction, on=False):
        """创建操作台的输入，默认使用未按下的按钮或断开的拉杆"""
        self.settings[name] = on
        self.add(Component(kind, name, x, z, direction, []))

    def lamp(self, name, x, z, direction, signal):
        """显示灯只读取一根独立信号线"""
        self.add(Component("lamp", name, x, z, direction, [signal]))

    def aisle(self, west, north, east, south):
        """操作位和走道上方不能横穿架空线"""
        for x in range(west, east + 1):
            for z in range(north, south + 1):
                self.clear.add((x, z))

    def add(self, device):
        """阻止两个器件重叠或不同信号意外使用相同名字"""
        point = (device.x, device.y, device.z)
        if point in self.components:
            raise ValueError("两个器件重叠 " + str(point))
        self.components[point] = device
        self.sections[device.name] = self.section
        if device.kind != "lamp":
            if device.name in self.sources:
                raise ValueError("重复信号名 " + device.name)
            self.sources[device.name] = device

    def connect(self):
        """输出端始终列在第一位，随后是所有需要读取这个信号的输入端"""
        for name, device in self.sources.items():
            first = device.pins()[0]
            if device.output not in self.terminals:
                self.terminals[device.output] = []
            self.terminals[device.output].append(first[1])
        for device in self.components.values():
            for name, pin in device.pins():
                if name not in self.terminals:
                    raise ValueError("没有找到信号源 " + name)
                if pin not in self.terminals[name]:
                    self.terminals[name].append(pin)
        used = set()
        for device in self.components.values():
            used.update(device.inputs)
        for name in self.terminals:
            if name not in used:
                raise ValueError("没有接收方 " + name)
