"""读取测试服务器输出。保留游戏刻次序、朝向、绝对坐标和两项预约的原始次序"""
from collections import Counter
import csv
from pathlib import Path
import xml.etree.ElementTree as xml

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[2]
RESULTS = PROJECT / "build" / "signal-lab"
VERSIONS = ("26.4", "1.21.1", "1.20.1", "1.19.4", "1.19.2", "1.18.2")
DIRECTIONS = ("north", "east", "south", "west")
COORDINATES = 256
QUICK_COORDINATES = 5


def read_table(path):
    """以服务器输出的表头作为字段名，避免把时间戳和读数混在一起"""
    with path.open(encoding="utf-8", newline="") as file:
        return list(csv.DictReader(file))


def position(row):
    """记录的是夹具锚点，方块相对坐标见各个测试类"""
    return int(row["x"]), int(row["y"]), int(row["z"])


class Run:
    """一次完整的服务器测试。用相同的世界朝向和坐标来给不同实验配对"""

    def __init__(self, path, version, quick=False):
        """先核实测试是否完成，再加载数据。缺少任意一格就不能发布报告"""
        self.folder = path / version
        self.version = version
        self.size = COORDINATES
        if quick:
            self.size = QUICK_COORDINATES
        self.boards = {}
        self.orders = {}
        self.frames = {}
        self.chunks = {}
        self.rows = 0
        self.matched = 0
        self.load_signals()
        self.load_queue()
        self.validate()

    def load_signals(self):
        """把同一个场景和位置的不同测点归在一起。每个字符代表一个实际游戏刻"""
        with (self.folder / "signals.csv").open(encoding="utf-8", newline="") as file:
            for row in csv.DictReader(file):
                case = row["scenario"]
                front = row["front"]
                if front not in DIRECTIONS or row["version"] != self.version:
                    raise ValueError("版本或方向与记录不符 " + str(row))
                pos = position(row)
                circuits = self.boards.setdefault(case, {})
                traces = circuits.setdefault((front, pos), {})
                coverage = self.chunks.setdefault(case, {})
                coverage[(front, pos)] = int(row["chunks"])
                probe = row["probe"]
                if probe in traces:
                    raise ValueError("测点重复 " + str(row))
                samples = row["samples"]
                length = self.frames.setdefault(case, len(samples))
                if not samples or len(samples) != length or set(samples) - set("0123456789abcdef"):
                    raise ValueError("不完整的采样 " + str(row))
                traces[probe] = samples
                self.rows = self.rows + 1

    def load_queue(self):
        """对照原版到期刻、优先级和子序号，保留没有同时排队的样本"""
        for row in read_table(self.folder / "queue.csv"):
            case = row["scenario"]
            key = row["front"], position(row)
            if row["version"] != self.version or key not in self.boards[case]:
                raise ValueError("队列和波形找不到对应关系")
            pair = row["pair"], int(row["tick"])
            order = row["order"]
            if order in ("first", "second"):
                if row["firstDue"] != row["secondDue"] or row["firstPriority"] != row["secondPriority"]:
                    raise ValueError("到期刻或优先级不同，不能比较子序号")
                earlier = int(row["firstIndex"]) < int(row["secondIndex"])
                if earlier != (order == "first"):
                    raise ValueError("子序号和记录的顺序不同")
            records = self.orders.setdefault(case, {}).setdefault(key, {})
            if pair in records:
                raise ValueError("重复队列记录 " + str(pair))
            records[pair] = order
            self.matched = self.matched + 1

    def validate(self):
        """检查服务器报告和完成标记，确认每个原点都测过四个方向"""
        completion = (self.folder / "complete.txt").read_text(encoding="utf-8").split()
        count = self.size * len(DIRECTIONS) * len(self.boards)
        if completion[:3] != [self.version, str(count), str(self.rows)]:
            raise ValueError("测试没有完整结束 " + self.version)
        self.count = count
        self.ticks = int(completion[3])
        document = xml.parse(self.folder / "report.xml")
        recorded = False
        for test in document.findall(".//testcase"):
            if test.get("name", "").endswith("signals"):
                recorded = True
        if not recorded or document.findall(".//failure") or document.findall(".//error"):
            raise ValueError("Fabric 测试报告不完整 " + self.version)
        for name, records in self.boards.items():
            reference = set()
            probes = None
            for front in DIRECTIONS:
                locations = set()
                residues = set()
                for key, traces in records.items():
                    if key[0] != front:
                        continue
                    coords = key[1]
                    locations.add(coords)
                    residues.add((coords[0] % 16, coords[2] % 16))
                    if probes is None:
                        probes = set(traces)
                    if probes != set(traces):
                        raise ValueError("缺少测点 " + name)
                if len(locations) != self.size or len(residues) != self.size:
                    raise ValueError("区块内位置没有覆盖完整 " + name)
                if reference and reference != locations:
                    raise ValueError("旋转时原点发生改变 " + name)
                reference = locations

    def patterns(self, name, probe, front):
        """统计一个方向下不同波形出现的次数"""
        counts = Counter()
        for key, traces in self.boards[name].items():
            if key[0] == front:
                counts[traces[probe]] = counts[traces[probe]] + 1
        return counts

    def check(self, condition, name, key):
        """让本应一致的基准测试明确报错，不能让诊断性差异掩盖测试夹具故障"""
        if not condition:
            raise ValueError(f"{self.version} {name} 的基准不符 {key}")
