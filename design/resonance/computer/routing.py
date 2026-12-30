"""为现有蓝晶粉寻找台阶路线。只在生成结构时使用，不加入游戏的信号逻辑"""
import heapq
from collections import defaultdict

from computer.netlist import STEPS, Pixel

WEST = -40
EAST = 39
NORTH = -32
SOUTH = 43
TOP = 16
MAX_PASSES = 30
LENGTH = 10
BEND = 20
SLOPE = 19
INITIAL_PENALTY = 46


def distance(first, last):
    """蓝晶粉上台阶时会同时向前一格"""
    east = abs(first[0] - last[0])
    south = abs(first[2] - last[2])
    rise = abs(first[1] - last[1])
    return max(east + south, rise)


def clearance(point):
    """两条线不能在同层或相邻台阶上靠边，交叉时还要留出支撑块和空气"""
    x, y, z = point
    region = []
    for step in range(-2, 3):
        region.append((x, y + step, z))
    for east, south in STEPS.values():
        for rise in (-1, 0, 1):
            region.append((x + east, y + rise, z + south))
    return region


def steps():
    """直行、上升和下降都只能沿东西南北四个方向"""
    result = []
    for east, south in STEPS.values():
        for climb in (0, 1, -1):
            result.append((east, climb, south))
    return result


MOVES = steps()


class Router:
    """优先铺短线，长线可走高架。若两条线争用同一格，则单独给它们重新寻路"""

    def __init__(self, board):
        """先锁定所有器件与必经的输入输出点"""
        self.board = board
        self.forbidden = set()
        self.reserved = {}
        self.paths = {}
        self.owners = defaultdict(set)
        self.history = defaultdict(int)
        self.penalty = INITIAL_PENALTY
        self.limit = 0
        self.contacts = {}
        self.reserve_components()

    def reserve_components(self):
        """让线路只靠近它应当连接的触点，并防止操作台上方被挡住"""
        terminals = {}
        margins = defaultdict(set)
        for name, points in self.board.terminals.items():
            for point in points:
                if point in self.board.components:
                    raise ValueError("触点被占用 " + str(point))
                terminals[point] = name
                for neighbor in clearance(point):
                    margins[neighbor].add(name)
        reserved_tracks = set()
        for name, points in self.board.fixed.items():
            for point in points:
                if point in self.board.components:
                    raise ValueError("固定线路被元件占用 " + str(point))
                reserved_tracks.add(point)
                for neighbor in clearance(point):
                    margins[neighbor].add(name)
        # 固定的十字线允许在中心和四个直接接头处相邻，外部走线仍要留出净空
        for point, pair in self.board.crossings.items():
            x, y, z = point
            self.contacts[point] = set(pair)
            for east, south in STEPS.values():
                contact = (x + east, y, z + south)
                self.contacts[contact] = set(pair)
        for point, names in margins.items():
            if point in self.contacts and names == self.contacts[point]:
                # 只让预先铺在这一格的线路从这里引出分支
                self.reserved[point] = ""
                for name in sorted(names):
                    if point in self.board.fixed[name]:
                        self.reserved[point] = name
            elif len(names) == 1:
                self.reserved[point] = next(iter(names))
            else:
                self.forbidden.add(point)
        self.forbidden.update(self.board.reserved_space)
        for position, device in self.board.components.items():
            x, y, z = position
            if isinstance(device, Pixel):
                self.reserve_lamp(device)
                continue
            for height in range(y - 2, y + 4):
                self.forbidden.add((x, height, z))
            for east, south in STEPS.values():
                beside = (x + east, y, z + south)
                if beside not in terminals:
                    self.forbidden.add(beside)
        for x, z in self.board.clear:
            height = 5
            if -9 <= x <= 9 and z >= 33:
                height = TOP + 1
            for y in range(1, height):
                self.forbidden.add((x, y, z))
            # 编程行、东西步道和按钮前方不能穿过额外的地线
            if (x < -10 or z == 33 or z >= 39) and (x, 0, z) not in reserved_tracks:
                self.forbidden.add((x, 0, z))
        # 控制台前方只保留平地。在拉杆和按钮的右边放置操作说明
        for device in self.board.components.values():
            if device.kind == "button" or device.kind == "lever":
                self.forbidden.add((device.x + 1, 0, device.z))
            if device.kind == "lamp" and not isinstance(device, Pixel):
                self.forbidden.add((device.x, 4, device.z))
        for point in reserved_tracks:
            if point in self.forbidden:
                raise ValueError("固定线路干涉 " + str(point))
        for point, name in terminals.items():
            if point in self.forbidden:
                raise ValueError("相邻的触点发生短接 " + name + " " + str(point))

    def reserve_lamp(self, lamp):
        """数码屏的粉线在灯后方接入，禁止另一股信号从其他五个面串入"""
        x = lamp.x
        y = lamp.y
        z = lamp.z
        self.forbidden.add((x, y, z))
        sides = [(x, y + 1, z), (x, y - 1, z)]
        for east, south in STEPS.values():
            sides.append((x + east, y, z + south))
        for point in sides:
            if point != lamp.contact:
                self.forbidden.add(point)

    def route(self):
        """重复处理拥挤的位置，直到所有网络之间都有足够间距"""
        queue = list(self.board.terminals)
        queue.sort(key=self.span)
        for attempt in range(MAX_PASSES):
            for name in queue:
                self.remove(name)
                path = self.connect(name)
                if path is None:
                    raise RuntimeError("接线失败 " + name)
                self.add(name, path)
            crowded = self.conflicts()
            print("Route pass", attempt + 1, "conflicts", len(crowded), flush=True)
            if not crowded:
                return self.paths
            queue = sorted(crowded)
            queue.sort(key=self.span, reverse=True)
            self.penalty = self.penalty + 14
        raise RuntimeError("未能分离这些信号 " + str(queue))

    def span(self, name):
        """按源点到最远用电端的距离排列待布线路"""
        points = self.board.terminals[name]
        result = 0
        for point in points:
            result = max(result, distance(points[0], point))
        return result

    def add(self, name, path):
        """记录线路和不能再铺其他信号的邻格"""
        self.paths[name] = path
        for point in path:
            for space in clearance(point):
                self.owners[space].add(name)

    def remove(self, name):
        """只移走当前重排的线路，不改变器件位置"""
        if name not in self.paths:
            return
        for point in self.paths.pop(name):
            for space in clearance(point):
                self.owners[space].discard(name)

    def conflicts(self):
        """给发生串线的格子增加代价，让下一轮绕开它们"""
        crowded = set()
        for name, path in self.paths.items():
            for point in path:
                owners = self.owners[point]
                # 环形爬坡有时会回到同一立柱，也要检查这条线自身的净空
                x, y, z = point
                overlaps = (x, y + 1, z) in path or (x, y + 2, z) in path
                if not overlaps and self.contacts.get(point) == owners:
                    continue
                if len(owners) > 1 or overlaps:
                    crowded.update(owners)
                    self.history[point] = self.history[point] + 35
        return crowded

    def connect(self, name):
        """用短分支把各个输入端逐一接到同一棵线网上"""
        pins = self.board.terminals[name]
        joined = {pins[0]}
        if name in self.board.fixed:
            joined = set(self.board.fixed[name])
        remaining = []
        for point in pins:
            if point not in joined:
                remaining.append(point)
        keep_out = set()
        for x, y, z in set(pins).union(joined):
            for rise in (-2, -1, 1, 2):
                keep_out.add((x, y + rise, z))
        while remaining:
            start, end = nearest_pair(remaining, joined)
            path = self.trace(name, start, end, joined, keep_out)
            if path is None:
                return None
            for x, y, z in path:
                joined.add((x, y, z))
                for height in (-2, -1, 1, 2):
                    keep_out.add((x, y + height, z))
            remaining.remove(start)
        return joined

    def trace(self, name, start, end, joined, keep_out):
        """寻找接回主线的路线，只允许通往灯窗的支线超过主板高度"""
        preferred = min(start[1], end[1])
        ceiling = max(TOP, start[1], end[1])
        costs = {start: 0}
        previous = {}
        queue = [(0, 0, start, 0, 0)]
        while queue:
            if self.limit and len(costs) >= self.limit:
                return None
            estimate, cost, point, last_x, last_z = heapq.heappop(queue)
            if cost > costs[point]:
                continue
            if point in joined:
                return unwind(previous, point)
            for movement in MOVES:
                east, rise, south = movement
                # 原地折返上坡会把支架放到前一段线上，必须改在下一格转弯
                if east == -last_x and south == -last_z:
                    continue
                turn = last_x != east or last_z != south
                step = self.advance(point, movement, name, keep_out, ceiling, turn, preferred)
                if step is None:
                    continue
                target, middle, price = step
                score = cost + price
                if score >= costs.get(target, 10000000):
                    continue
                costs[target] = score
                previous[target] = (point, middle)
                priority = score + self.estimate(target, end)
                heapq.heappush(queue, (priority, score, target, east, south))
        return None

    def advance(self, point, movement, name, keep_out, ceiling, turn, preferred):
        """初次布线可以暂时经过拥挤处，后续轮次再逐渐提高经过这里的代价"""
        east, rise, south = movement
        x, y, z = point
        target = (x + east, y + rise, z + south)
        if not self.available(target, name, keep_out, ceiling):
            return None
        price = LENGTH + abs(target[1] - preferred) + SLOPE * abs(rise)
        if turn:
            price = price + BEND
        if self.owners.get(target):
            price = price + self.penalty
        price = price + self.history.get(target, 0)
        return target, (), price

    def available(self, point, name, keep_out, ceiling):
        """线路不能越界、压住元件或占用其他线路的接头"""
        x, y, z = point
        if not WEST <= x <= EAST or not NORTH <= z <= SOUTH or not 0 <= y <= ceiling:
            return False
        if point in self.forbidden or point in keep_out:
            return False
        return self.reserved.get(point, name) == name

    def estimate(self, point, end):
        """优先选择指向终点且爬坡较少的方向"""
        return 14 * distance(point, end) + SLOPE * abs(point[1] - end[1])


def nearest_pair(remaining, joined):
    """坐标作为相同距离下的次序标准，重复生成时保持走线一致"""
    best = None
    for start in remaining:
        for end in joined:
            candidate = (distance(start, end), start, end)
            if best is None or candidate < best:
                best = candidate
    return best[1], best[2]


def unwind(previous, last):
    """沿来路找出需要铺设的粉线，补齐跨接时略过的三格"""
    path = [last]
    while last in previous:
        parent, middle = previous[last]
        path.extend(reversed(middle))
        path.append(parent)
        last = parent
    return path
