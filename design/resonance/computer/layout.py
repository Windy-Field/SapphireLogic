"""四位累加器计算机。机架上的每个功能区独立生成，最后统一检查跨区接线"""
from computer.arithmetic import arithmetic
from computer.control import clock
from computer.registers import registers
from computer.inputs import counter, operator_panel, program_memory
from computer.netlist import Board
from computer.screen import connect_display

# 施工图和接线检查使用同一份分区。可在这里增加新的计算单元
MODULES = (
    ("面板", operator_panel),
    ("程序", program_memory),
    ("选行", counter),
    ("运算", arithmetic),
    ("寄存器", registers),
    ("时钟", clock),
    ("译码", connect_display)
)


def design():
    """安装全部模块。信号用名称连接，模块之间不需要知道彼此的坐标"""
    board = Board()
    for title, build in MODULES:
        board.install(title, build)
    board.connect()
    return board
