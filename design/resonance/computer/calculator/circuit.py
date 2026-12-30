"""只列出现有蓝晶器件和它们的接头，所有运算都由生成的方块完成"""
from computer.netlist import BINARY

# 空信号表示这个输入端留空，不能在端口旁再铺一条碰巧有电的线路
LOW = ""
BITS = 4
DIGITS = 2
RESULT_DIGITS = 4


class Part:
    """一只门、一个存储单元或一个按钮，输入顺序对应器件实际的触点"""

    def __init__(self, name, kind, section, inputs):
        """先记录逻辑连接，具体坐标和方向由布线器选择"""
        self.name = name
        self.kind = kind
        self.section = section
        self.inputs = inputs


class Circuit:
    """按区域登记元件，未连接的端口在最后一次性核对"""

    def __init__(self):
        """默认从按键编码开始，所有功能区在同一张接线表上接线"""
        self.parts = {}
        self.section = "keys"
        self.outputs = {}
        self.crossings = {}
        self.panel = None
        self.sequence = 0
        self.shared = {}

    def add(self, name, kind, inputs):
        """元件名也用作输出线名，便于从灯窗追溯到相应的逻辑门"""
        if not name:
            self.sequence = self.sequence + 1
            name = self.section + "_" + kind + str(self.sequence)
        if name in self.parts:
            raise ValueError("器件重名 " + name)
        self.parts[name] = Part(name, kind, self.section, inputs)
        return name

    def button(self, name):
        """所有按键都使用蓝晶按钮的原版脉冲宽度"""
        return self.add(name, "button", [])

    def memory(self, name, source, clock, reset):
        """按数据、时钟、复位的次序连接一块独立的蓝晶存储单元"""
        return self.add(name, "memory", [source, clock, reset])

    def group(self, prefix, count):
        """为需要反馈到自身的寄存器预先命名，最低位排在最前面"""
        result = []
        for index in range(count):
            result.append(prefix + str(index))
        return result

    def store(self, names, sources, clock, reset):
        """同一组的各位共用时钟和复位，但数据线互相独立"""
        if len(names) != len(sources):
            raise ValueError("寄存器输入位数不符")
        for index, name in enumerate(names):
            self.memory(name, sources[index], clock, reset)

    def gate(self, kind, first, second=LOW):
        """相同的输入可以共用一只门，延时链和指名的探测点另行布置"""
        if kind != "not" and kind not in BINARY:
            raise ValueError("门类型不在装配台中 " + kind)
        pair = tuple(sorted((first, second)))
        key = (kind, pair)
        if key not in self.shared:
            pins = [first, second]
            if kind == "not":
                pins = [first]
            self.shared[key] = self.add("", kind, pins)
        return self.shared[key]

    def invert(self, signal):
        """取反，未接线的非门可作为恒高端"""
        return self.gate("not", signal)

    def both(self, left, right):
        """与门接到空输入时可以省去整只门"""
        if not left or not right:
            return LOW
        if left == right:
            return left
        return self.gate("and", left, right)

    def either(self, left, right):
        """或门只有一个有效输入时直连该输入"""
        if not left or left == right:
            return right
        if not right:
            return left
        return self.gate("or", left, right)

    def different(self, left, right):
        """两位相异时输出高电平"""
        if left == right:
            return LOW
        if not left or not right:
            return self.either(left, right)
        return self.gate("xor", left, right)

    def any(self, signals):
        """将相邻两路逐层合并，八个输入只需三级或门"""
        layer = list(signals)
        if not layer:
            return LOW
        while len(layer) > 1:
            reduced = []
            for index in range(0, len(layer), 2):
                signal = layer[index]
                if index + 1 < len(layer):
                    signal = self.either(signal, layer[index + 1])
                reduced.append(signal)
            layer = reduced
        return layer[0]

    def choose(self, switch, on, off):
        """二选一开关由一个非门、两个与门和一个或门搭成"""
        if on == off:
            return on
        first = self.both(switch, on)
        second = self.both(self.invert(switch), off)
        return self.either(first, second)

    def select(self, switch, on, off):
        """用同一根选择线切换整组数据"""
        if len(on) != len(off):
            raise ValueError("选择器两端位宽不同")
        result = []
        for index in range(len(on)):
            result.append(self.choose(switch, on[index], off[index]))
        return result

    def mask(self, enable, word):
        """未选中的位统一拉低"""
        result = []
        for signal in word:
            result.append(self.both(enable, signal))
        return result

    def delay(self, signal, ticks):
        """偶数只非门串联，保持原电平并推迟指定游戏刻数"""
        if ticks % 2:
            raise ValueError("非门延时需要偶数级")
        for index in range(ticks):
            signal = self.add("", "not", [signal])
        return signal

    def edge(self, signal, delay):
        """用原输入和延后取反的输入截取上升沿，按住不重复送数"""
        previous = self.delay(signal, delay)
        return self.both(signal, self.invert(previous))

    def check(self):
        """从实际灯位倒查驱动端，拒绝悬空信号和没有用途的器件"""
        todo = list(self.outputs.values())
        used = set()
        while todo:
            signal = todo.pop()
            if not signal or signal in used:
                continue
            if signal not in self.parts:
                raise ValueError("缺少驱动器件 " + signal)
            used.add(signal)
            todo.extend(self.parts[signal].inputs)
        unused = set(self.parts) - used
        if unused:
            raise ValueError("没有接入显示或控制的器件 " + str(sorted(unused)))
