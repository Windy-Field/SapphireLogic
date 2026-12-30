"""只检查左右镜像的外观，数字、文字、开关种类和幕后走线各自独立"""
from computer.inputs import LAMP_ROW, KEY_LABEL_ROW, CONTROL_ROW
from computer.screen import FACE, CROWN

LAMP = "sapphirelogic:sapphire_lamp"


def inspect_front(site):
    """比较两块数码窗的灯位、深度、铜框和下方六盏灯的间距"""
    for y in range(5, CROWN + 4):
        for x in range(1, 14):
            check_pair(site, x, y, FACE)
            check_pair(site, x, y, FACE + 1)
            for side in (-1, 1):
                hidden = site.blocks.get((side * x, y, FACE - 1), "")
                if hidden.startswith(LAMP):
                    check_pair(site, x, y, FACE - 1)
    for x in range(1, 9):
        for y in range(4):
            check_pair(site, x, y, LAMP_ROW)
            check_pair(site, x, y, LAMP_ROW + 1)
    for x in (3, 6):
        z = KEY_LABEL_ROW
        if x == 6:
            z = CONTROL_ROW
        check_pair(site, x, 0, z)


def inspect_frame(frame):
    """回廊、灯塔、算盘和地标成对放置。顶部四个数字的笔画各不相同"""
    for x, y, z in frame.blocks:
        if x == 0 or y < 0:
            continue
        if 33 <= y <= 37 and z == -39 and abs(x) in (5, 6, 7, 17, 18, 19):
            continue
        check_pair(frame, abs(x), y, z)


def check_pair(site, x, y, z):
    """比较镜面两边的方块，忽略灯的亮灭状态并翻转楼梯朝向"""
    left = site.blocks.get((-x, y, z), "")
    right = site.blocks.get((x, y, z), "")
    if left.startswith(LAMP) and right.startswith(LAMP):
        return
    if "facing=east" in left:
        left = left.replace("facing=east", "facing=west")
    elif "facing=west" in left:
        left = left.replace("facing=west", "facing=east")
    if left != right:
        raise ValueError(f"外观不对称，检查横坐标 ±{x}、高度 {y}、纵坐标 {z} 附近的 {left} 和 {right}")
