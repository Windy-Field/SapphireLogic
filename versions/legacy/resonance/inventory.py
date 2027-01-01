"""给旧版背包中的机械模型预先烘焙直角旋转"""
LEGAL = (-45, -22.5, 0, 22.5, 45)
NEXT_FACE = {"east": "up", "up": "west", "west": "down", "down": "east"}


def quarter_turn(element, origin):
    """把长方体在模型坐标中绕 Z 轴逆时针转九十度，面上的材料跟随旋转"""
    left, bottom, front = element["from"]
    right, top, back = element["to"]
    center_x, center_y, depth = origin
    element["from"] = [round(center_x - (top - center_y), 6), round(center_y + left - center_x, 6), front]
    element["to"] = [round(center_x - (bottom - center_y), 6), round(center_y + right - center_x, 6), back]
    faces = {}
    for name, face in element["faces"].items():
        faces[NEXT_FACE.get(name, name)] = face
    element["faces"] = faces


def machine(model):
    """完整的直角转入坐标，剩余角度用旧版允许的角度。电机的两片斜叶保持左右对称"""
    for element in model.get("elements", []):
        rotation = element.get("rotation")
        if not rotation or rotation["angle"] in LEGAL:
            continue
        if rotation["axis"] != "z":
            raise ValueError("旧版背包模型需要补充旋转轴 " + rotation["axis"])
        angle = rotation["angle"] % 360
        while angle > 45:
            quarter_turn(element, rotation["origin"])
            angle = angle - 90
        angle = round(angle / 22.5) * 22.5
        if angle == 0:
            element.pop("rotation")
        else:
            rotation["angle"] = angle
    return model
