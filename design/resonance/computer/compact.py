"""在已分开的线网里重新寻找平直路线，只有四个平面端口配齐时才使用绝缘盖板"""

from computer.netlist import STEPS
from computer.routing import Router, clearance, distance
from computer.continuity import neighbor

# 平地直线优先，转弯、上台阶和安装盖板依次计入布线成本
LENGTH = 10
BEND = 10
SLOPE = 15
PLATE = 12
LIMIT = 12000


def cost(path):
    """比较粉线长度、高差和转弯，同一段斜坡只计一次"""
    score = len(path) * LENGTH
    for point in path:
        axes = set()
        for direction, step in STEPS.items():
            end = neighbor(point, direction, path)
            if end is not None:
                axes.add(abs(step[0]))
                if end[1] > point[1]:
                    score = score + SLOPE
        if len(axes) == 2:
            score = score + BEND
    return score


def shared_tracks(board, paths):
    """从实际布线恢复交叉点，让南北线走下层，东西线走上层"""
    cells = {}
    for name in sorted(paths):
        for point in paths[name]:
            if point in cells:
                if point not in board.crossings:
                    lower = cells[point]
                    upper = name
                    if "north" not in ends(paths[lower], point):
                        lower, upper = upper, lower
                    board.crossings[point] = (lower, upper)
                elif name not in board.crossings[point]:
                    raise ValueError("同一格不能铺第三层 " + str(point))
            cells[point] = name
    for point, pair in board.crossings.items():
        lower, upper = pair
        if point not in paths[lower] or point not in paths[upper]:
            raise ValueError("少了一层粉线 " + str(point))
        first = ends(paths[lower], point)
        second = ends(paths[upper], point)
        if first != {"north", "south"} or second != {"east", "west"}:
            raise ValueError("交叉点没有四个独立的端口 " + str(point))


def ends(path, point):
    """交叉点必须在平地上，不能接到同一侧的上层或下层台阶"""
    ports = set()
    for side in STEPS:
        other = neighbor(point, side, path)
        if other is not None:
            if other[1] != point[1]:
                return set()
            ports.add(side)
    return ports


class CompactRouter(Router):
    """只优化布线，不移动器件。原线路始终能作为没有更好方案时的备选"""

    def __init__(self, board, paths):
        """锁定寄存器中的反馈、现有交叉口和元件脚，只整理可以移动的支线"""
        super().__init__(board)
        self.cells = {}
        self.locked = set()
        self.limit = LIMIT
        self.pins = set()
        for pins in board.terminals.values():
            self.pins.update(pins)
        for pair in board.crossings.values():
            self.locked.update(pair)
        for name, path in paths.items():
            self.add(name, path)
            for point in path:
                self.cells[point] = name

    def simplify(self):
        """先整理最长的线路，跨接成功后保留两条线路的相对位置"""
        order = sorted(self.paths)
        order.sort(key=self.length, reverse=True)
        for name in order:
            if name in self.locked or self.length(name) < 4:
                continue
            old = self.paths[name]
            self.remove(name)
            for cell in old:
                del self.cells[cell]
            replacement = self.connect(name)
            if replacement is not None and self.improves(old, replacement):
                old = replacement
                for cell in replacement:
                    if cell in self.cells:
                        self.locked.add(self.cells[cell])
                        self.locked.add(name)
            self.add(name, old)
            for cell in old:
                self.cells[cell] = name
        return self.paths

    def length(self, name):
        """按原有粉线格数排序"""
        return len(self.paths[name])

    def improves(self, old, path):
        """新路线必须更便宜，且不能在之后的分支中意外接入原来的下层"""
        if len(path) > len(old) + 2:
            return False
        extra = 0
        for point in path:
            x, y, z = point
            if (x, y + 1, z) in path or (x, y + 2, z) in path:
                return False
            if point in self.cells:
                existing = self.paths[self.cells[point]]
                ports = ends(path, point)
                if len(ports) != 2 or len(ports.union(ends(existing, point))) != 4:
                    return False
                extra = extra + PLATE
        return cost(path) + extra < cost(old)

    def advance(self, point, movement, name, keep_out, ceiling, turn, preferred):
        """跨线时一次跨四步，只有两侧保持同高且没有其他分支才采用"""
        east, rise, south = movement
        x, y, z = point
        target = (x + east, y + rise, z + south)
        if not self.available(target, name, keep_out, ceiling):
            return None
        price = LENGTH + abs(rise) * SLOPE
        if turn:
            price = price + BEND
        if not self.owners.get(target):
            return target, (), price
        if rise != 0:
            return None
        route = self.cross(point, east, south, name, keep_out, ceiling)
        if not route:
            return None
        price = price + 3 * LENGTH + PLATE
        return route[-1], route[:-1], price

    def estimate(self, point, end):
        """整理时优先考虑在同一层找到较短的替代线"""
        return 12 * distance(point, end) + 10 * abs(point[1] - end[1])

    def cross(self, start, east, south, name, keep_out, ceiling):
        """只跨过一段没有旁路的直线，落点四周也要留出净空"""
        x, y, z = start
        center = (x + 2 * east, y, z + 2 * south)
        if center not in self.cells or center in self.pins or center in self.contacts:
            return ()
        path = self.paths[self.cells[center]]
        if (center[0] - south, y, center[2] - east) not in path:
            return ()
        if (center[0] + south, y, center[2] + east) not in path:
            return ()
        if len(ends(path, center)) != 2:
            return ()
        route = []
        for step in range(1, 5):
            point = (x + step * east, y, z + step * south)
            if not self.available(point, name, keep_out, ceiling):
                return ()
            if step == 4 and self.owners.get(point):
                return ()
            if step in (1, 3):
                for other in clearance(point):
                    if other != center and other in self.cells:
                        return ()
            route.append(point)
        return tuple(route)
