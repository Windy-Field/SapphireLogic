"""演算庭下层的实体十进制电路，只在构建结构时使用"""
from computer.calculator.circuit import Circuit
from computer.calculator.keyboard import keyboard
from computer.calculator.engine import Engine
from computer.calculator.readout import display
from computer.calculator.panel import Panel


def calculator():
    """依次建立按键、运算、译码电路，再检查全部输出都能沿导线找到源头"""
    board = Circuit()
    left, right = keyboard(board)
    board.section = "compare"
    engine = Engine(board, left, right)
    result = engine.build()
    display(board, engine, result)
    board.panel = Panel(board)
    board.check()
    return board
