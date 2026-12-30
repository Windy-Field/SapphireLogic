"""对照游戏的四向连接规则，逐根检查实际粉线与门脚"""
from collections import Counter, deque

from computer.netlist import STEPS, Pixel

CHUNK_SIZE = 16


def neighbor(point, direction, wires):
    """同层优先，其次是上一级或下一级。各层之间额外留有净空"""
    x, y, z = point
    east, south = STEPS[direction]
    for step in (0, 1, -1):
        next_point = (x + east, y + step, z + south)
        if next_point in wires:
            return next_point
    return None


def through(board, wires, point, direction):
    """交叉点下层沿南北接线。上层向东西的接头只读对应的行选信号"""
    if point in board.crossings and direction in ("east", "west"):
        return board.crossings[point][1]
    return wires[point]


def inspect(board, paths):
    """检查每根线连接了全部声明的驱动端和输入端，任何一段都不能误入其他网络"""
    wires = {}
    if set(paths) != set(board.terminals):
        raise ValueError("实际线路与接线清单不一致")
    for name, path in paths.items():
        for point in path:
            if point in board.crossings:
                lower, upper = board.crossings[point]
                if name not in (lower, upper) or point not in paths[lower] or point not in paths[upper]:
                    raise ValueError("交叉点未按图接通 " + str(point))
                wires[point] = lower
            else:
                if point in wires or point in board.components:
                    raise ValueError("线路重叠 " + str(point))
                wires[point] = name
    for point, name in wires.items():
        x, y, z = point
        for height in (1, 2):
            if (x, y + height, z) in wires:
                raise ValueError("线路没有净空 " + str(point))
        for direction in STEPS:
            next_point = neighbor(point, direction, wires)
            if point in board.crossings and (next_point is None or next_point[1] != y):
                raise ValueError("交叉点必须接到同一平面的四段粉线 " + str(point))
            if next_point is not None:
                source = through(board, wires, point, direction)
                target = through(board, wires, next_point, direction)
                if source != target:
                    raise ValueError("两根粉线相接 " + source + " " + target + " " + str(point))
    for name, terminals in board.terminals.items():
        path = flood(terminals[0], paths[name])
        if path != set(paths[name]) or not set(terminals).issubset(path):
            raise ValueError("线路未接通 " + name)
    for device in board.components.values():
        if isinstance(device, Pixel):
            check_pixel(device, wires)
            continue
        pins = {}
        for name, pos in device.pins():
            pins[pos] = name
        for east, south in STEPS.values():
            neighbor_pos = (device.x + east, device.y, device.z + south)
            if wires.get(neighbor_pos) != pins.get(neighbor_pos):
                raise ValueError("器件侧面串线 " + device.name)
    check_feedback(board, paths)
    print("Connected", len(paths), "nets,", len(wires), "positions,", len(board.crossings), "crossings")
    print("Layers", Counter(point_height(wires)))
    return wires


def chunk(point):
    """主板原点落在区块边缘，负坐标也要向下取整"""
    return point[0] // CHUNK_SIZE, point[2] // CHUNK_SIZE


def rotated(point, turns):
    """原版拼图绕区块的西北角旋转。模板原点位于区块边界，整区块平移不影响判断"""
    x, y, z = point
    for turn in range(turns):
        original_x = x
        x = -z
        z = original_x
    return x, y, z


def check_feedback(board, paths):
    """在四种结构旋转下分别拿掉相邻区块，验证每一对锁存器都能在本区块闭合"""
    for name, gate in board.sources.items():
        if gate.kind != "nor":
            continue
        for input_name in gate.inputs:
            if input_name not in board.sources:
                continue
            reverse = board.sources[input_name]
            if reverse.kind != "nor" or name not in reverse.inputs:
                continue
            for turns in range(4):
                local_feedback(gate, reverse, paths[name], turns)


def local_feedback(gate, reverse, path, turns):
    """只保留与输出门同区块的线段，连通性仍可用未旋转的局部坐标检查"""
    home = chunk(rotated((gate.x, gate.y, gate.z), turns))
    if home != chunk(rotated((reverse.x, reverse.y, reverse.z), turns)):
        raise ValueError("同一锁存器的两只门跨区块 " + gate.name)
    inside = {}
    for point in path:
        if chunk(rotated(point, turns)) == home:
            inside[point] = gate.name
    start = gate.pins()[0][1]
    if start not in inside:
        raise ValueError("锁存器的输出端伸到相邻区块 " + gate.name)
    connected = flood(start, inside)
    for signal, pin in reverse.pins():
        if signal == gate.name and pin not in connected:
            raise ValueError("锁存器反馈线绕出了本区块 " + gate.name)


def check_pixel(lamp, wires):
    """像素不能通过第二个侧面误读相邻数字的信号"""
    x = lamp.x
    y = lamp.y
    z = lamp.z
    if wires.get(lamp.contact) != lamp.inputs[0]:
        raise ValueError("像素没有接好 " + lamp.name)
    neighbors = [(x, y + 1, z), (x, y - 1, z)]
    for east, south in STEPS.values():
        neighbors.append((x + east, y, z + south))
    for point in neighbors:
        if point != lamp.contact and point in wires:
            raise ValueError("像素接入了额外的线 " + lamp.name)


def point_height(wires):
    """汇总架空高度，检查有没有异常高的过线桥"""
    levels = []
    for point in wires:
        levels.append(point[1])
    return levels


def flood(start, wires):
    """沿粉线逐格搜索可以抵达的位置"""
    seen = {start}
    queue = deque([start])
    while queue:
        point = queue.popleft()
        for side in STEPS:
            found = neighbor(point, side, wires)
            if found is not None and found not in seen:
                seen.add(found)
                queue.append(found)
    return seen
