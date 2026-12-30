"""上下两层主板共用同一套粉线形状与盖板电平"""
from computer.continuity import neighbor
from computer.netlist import STEPS

WIRE = "sapphirelogic:sapphire_dust"
CROSSING = "sapphirelogic:wire_crossing"


def wire_state(point, network, components, active, covered=False):
    """在模板中也记录爬坡和转弯方向，避免首次加载时粉线只有一个点"""
    x, y, z = point
    options = ["powered=" + str(active).lower()]
    if covered:
        options.append("covered=true")
    for side, step in STEPS.items():
        adjacent = neighbor(point, side, network)
        value = "none"
        if adjacent is not None:
            value = "side"
            if adjacent[1] > y:
                value = "up"
        elif (x + step[0], y, z + step[1]) in components:
            value = "side"
        options.append(side + "=" + value)
    return WIRE + "[" + ",".join(options) + "]"


def crossing_state(pair, signals):
    """两台主板都让南北线走下层，东西线走上层"""
    lower, upper = pair
    power = 0
    if signals[upper]:
        power = 15
    active = str(bool(signals[lower])).lower()
    return f"{CROSSING}[lower=north_south,top=sapphire,powered={active},power={power}]"
