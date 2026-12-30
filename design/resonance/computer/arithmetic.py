"""一套四位逐位进位加法器，同时支持装入、加、异或和减法"""
from computer.inputs import BITS

FIRST_COLUMN = 3
COLUMN_GAP = 10


def arithmetic(board):
    """从最低位开始接进位线，最后一位的进位与减法标志共同决定进借位灯"""
    board.gate("or", "use_acc", -5, 8, "north", "op_hi", "op_lo")
    board.gate("and", "subtract", -5, 2, "north", "op_hi", "op_lo")
    carry = "subtract"
    for weight in reversed(BITS):
        column = BITS.index(weight)
        x = FIRST_COLUMN + COLUMN_GAP * column
        carry = adder(board, x, str(weight), carry)
    board.gate("xor", "next_flag", -5, -3, "north", carry, "subtract")


def adder(board, x, bit, carry):
    """相同的单元横向排列，每组只接收一个进位并向下一组给出一个进位"""
    # 装入时关闭旧结果。减法将操作数逐位取反，再由最低位加一
    left = board.gate("and", "left" + bit, x - 2, 10, "north", "use_acc", "acc" + bit)
    right = board.gate("xor", "right" + bit, x + 2, 10, "north", "data" + bit, "subtract")
    partial = board.gate("xor", "partial" + bit, x, 5, "north", left, right)
    board.gate("xor", "next_acc" + bit, x - 3, -4, "north", partial, carry)
    direct = board.gate("and", "generate" + bit, x + 3, 2, "west", left, right)
    passed = board.gate("and", "passed" + bit, x - 3, 2, "east", partial, carry)
    combined = board.bus("total" + bit, [direct, passed])
    # 只有加减法使用进位，装入和异或在每一位都独立运算
    return board.gate("and", "carry" + bit, x + 3, -4, "west", combined, "op_lo")
