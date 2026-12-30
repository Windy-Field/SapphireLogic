"""把实体器件清单交给构建期的布线器，完成后只保留坐标和蓝晶粉"""
from hashlib import sha256
import os
from pathlib import Path
import subprocess

from computer.calculator.panel import FACE, WINDOWS

SOURCE = Path(__file__).resolve().parents[2]
ROUTER = SOURCE / "generator/java/dev/sapphirelogic/resonance/tools/routing"
CLASS_NAME = "dev.sapphirelogic.resonance.tools.routing.BoardRouter"
SEED = 830
SHELVES = (-29, -24, -19, -14, -9, -4)
CENTERS = {
    "angles": (37, -9, -30),
    "keys": (0, -25, 24), "left": (-22, -12, -2), "right": (22, -12, -2),
    "compare": (7, -12, -22), "sequencer": (32, -16, -10),
    "product": (-41, -16, -28), "divide": (12, -18, -40), "root": (42, -16, 15),
    "addition": (26, -16, -12), "units": (-13, -20, -26),
    "tens": (-21, -19, -20), "hundreds": (-32, -19, -12),
    "operand": (9, -16, -29), "answer": (-12, -22, -10), "symbols": (0, -8, 1)
}


def center(section):
    """数码窗旁放译码门，其余区域尽量围着对应的运算器布线"""
    if section in WINDOWS:
        east, base = WINDOWS[section]
        return east, base + 4, 1
    if section.startswith("show"):
        return center("out" + section[-1])
    return CENTERS[section]


def coordinates(point):
    """清单和输出文件都采用游戏坐标顺序"""
    return " ".join(map(str, point))


def specification(board):
    """键盘、走廊、屏面和旧的寄存匣保持净空，屏下留出按键信号的通道"""
    panel = board.panel
    rows = [
        "area -77 -30 -61 77 -3 59 0",
        "area -25 -23 9 25 -3 59 -1",
        "area -25 -23 24 25 -19 29 0",
        "area -25 -30 30 25 -3 59 -1",
        "area -2 -5 -45 2 -3 -39 -1"
    ]
    for x, y, z in panel.lamps:
        if z == FACE - 1:
            rows.append(f"area {x} {y} {z - 1} {x} {y} {z - 1} -1")
    for y in SHELVES:
        for z in range(-56, 57, 7):
            for x in range(-72, 73, 6):
                if z > 0 and abs(x) < 29:
                    continue
                # 两排灯的引线向后分散，先给笔画最密的一段留出走线空间
                if z == 0 and abs(x) <= 18 and y >= -19:
                    continue
                if y >= -7 and -48 <= z <= -36 and abs(x) < 6:
                    continue
                rows.append(f"seat {x} {y} {z}")
    for name in board.parts:
        rows.append("line " + name)
    for point, signal in panel.tracks.items():
        rows.append("track " + signal + " " + coordinates(point))
        east, high, south = point
        # 四排按键各走一层，两侧先拐弯，中间两根线再向左右引出
        if south == 30:
            turn = 25 + abs(east)
            for depth in range(29, turn - 1, -1):
                rows.append(f"track {signal} {east} {high} {depth}")
            if east:
                step = 1
                if east < 0:
                    step = -1
                for offset in range(1, abs(east) + 1):
                    column = east + offset * step
                    rows.append(f"track {signal} {column} {high} {turn}")
        # 符号灯紧挨着，最中间的导线先平直地向后引出，再分开寻路
        if south == FACE - 1 and abs(east) <= 4 and high >= -11:
            run = 1
            if abs(east) == 2:
                run = 3
            if east == 0:
                run = 6
            for step in range(1, run + 1):
                rows.append(f"track {signal} {east} {high} {south - step}")
    for part in board.parts.values():
        if part.kind == "button":
            continue
        inputs = []
        for source in part.inputs:
            if source:
                inputs.append(source)
            else:
                inputs.append("-")
        position = coordinates(center(part.section))
        rows.append(f"device {part.name} {part.kind} {position} " + " ".join(inputs))
    return "\n".join(rows) + "\n"


def java(name):
    """优先沿用启动 Gradle 的开发工具包"""
    home = os.environ.get("JAVA_HOME")
    if home:
        return str(Path(home) / "bin" / name)
    return name


def draw(board, folder, seed=SEED):
    """接线表、布线规则和机架尺寸都没变时复用上次的实际走线"""
    folder.mkdir(parents=True, exist_ok=True)
    source = specification(board)
    revision = sha256(source.encode("utf-8"))
    sources = sorted(ROUTER.glob("*.java"))
    for file in sources:
        revision.update(file.read_bytes())
    revision.update(str(seed).encode("ascii"))
    code = revision.hexdigest()
    previous = folder / "revision.txt"
    output = folder / "layout.txt"
    if output.exists() and previous.exists() and previous.read_text(encoding="ascii") == code:
        return output
    manifest = folder / "circuit.txt"
    manifest.write_text(source, encoding="ascii")
    classes = folder / "classes"
    classes.mkdir(exist_ok=True)
    compile_router = [java("javac"), "-encoding", "UTF-8", "-d", str(classes)]
    compile_router.extend(map(str, sources))
    subprocess.run(compile_router, check=True)
    job = [java("java"), "-Xmx1400m", "-cp", str(classes), CLASS_NAME]
    job.extend([str(manifest), str(output), str(seed)])
    subprocess.run(job, check=True)
    previous.write_text(code, encoding="ascii")
    return output
