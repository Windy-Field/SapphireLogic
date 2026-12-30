"""机器的静态机壳和背包预览，世界中的轮、磨盘和悬晶交给独立渲染器"""
from machine.finish import FINISHES
from machine.resources import ASSETS, DIRECTIONS, FACES
from pipeline.manifest import NAMESPACE


class Housing:
    """用十六分之一格作为单位，未指定贴图坐标的面由游戏按位置取样"""

    def __init__(self):
        """收集几何体和实际使用的材料"""
        self.elements = []
        self.names = set()

    def box(self, material, left, bottom, front, right, top, back):
        """添加一个有厚度的零件，拒绝反向盒子和未知材质"""
        if material not in FINISHES:
            raise ValueError("机壳材质没有登记 " + material)
        if left >= right or bottom >= top or front >= back:
            raise ValueError("零件没有厚度 " + material)
        self.names.add(material)
        faces = {}
        for side in FACES:
            faces[side] = {"texture": "#" + material}
        piece = {"from": [left, bottom, front], "to": [right, top, back], "faces": faces}
        self.elements.append(piece)
        return piece

    def face(self, material, x, y, z, width, height, thickness):
        """固定在机身正面的小零件按中心点对齐"""
        self.box(material, x - width / 2, y - height / 2, z,
                 x + width / 2, y + height / 2, z + thickness)

    def save(self, pack, name, particle):
        """只声明已使用的纹理，便于资源包替换局部材料"""
        path = NAMESPACE + ":block/works/"
        textures = {"particle": path + particle}
        for material in sorted(self.names):
            textures[material] = path + material
        pack.write_json(ASSETS + "models/block/works/" + name + ".json", {
            "parent": "minecraft:block/block", "textures": textures, "elements": self.elements
        })
        return path + name


def supports(model, stage, preview):
    """传动轴两端固定金属环，背包图再补可见的实心转轴"""
    for depth in (0.1, 12.9):
        model.box("iron", 3, 3, depth, 13, 4.6, depth + 3)
        model.box("iron", 3, 11.4, depth, 13, 13, depth + 3)
        for x in (3, 11.4):
            model.box("copper", x, 4.6, depth, x + 1.6, 11.4, depth + 3)
        for x in (3.3, 11.6):
            model.box("brass", x, 13, depth + 0.52, x + 1, 13.2, depth + 2.4)
    if preview:
        model.box("walnut", 5.5, 5.5, 0, 10.5, 10.5, 16)
        for depth in (3.8, 10.9):
            model.box("copper", 5.14, 5.14, depth, 10.86, 10.86, depth + 1.3)


def wheel(model, stage, preview):
    """世界只放轴承，背包里用缩小的八角轮显示水斗和辐条"""
    if not preview:
        model.box("iron", 5, 5, 14.7, 11, 11, 15.75)
        return
    for depth in (4.5, 10):
        for angle in (0, 45):
            for y in (0.6, 14.1):
                bar = model.box("walnut", 5.1, y, depth, 10.9, y + 1.3, depth + 1.45)
                bar["rotation"] = rotation(angle)
            for x in (0.6, 14.1):
                bar = model.box("oak", x, 5.1, depth, x + 1.3, 10.9, depth + 1.45)
                bar["rotation"] = rotation(angle)
    for angle in (0, 45):
        spoke = model.box("oak", 7.49, 1.6, 6.8, 8.51, 14.4, 9.2)
        spoke["rotation"] = rotation(angle + 22.5)
        spoke = model.box("oak", 1.6, 7.49, 6.8, 14.4, 8.51, 9.2)
        spoke["rotation"] = rotation(angle + 22.5)
        for endpoint in (0.33, 14.23):
            bar = model.box("edge", 7.1, endpoint, 4, 8.9, endpoint + 1.44, 12)
            bar["rotation"] = rotation(angle)
            bar = model.box("edge", endpoint, 7.1, 4, endpoint + 1.44, 8.9, 12)
            bar["rotation"] = rotation(angle)
    model.box("copper", 5.9, 5.9, 3, 10.1, 10.1, 13)
    model.box("patina", 6.4, 6.4, 2.67, 9.6, 9.6, 13.33)
    model.box("glass", 7, 7, 2.5, 9, 9, 13.5)


def mill_wheel(model, stage, preview):
    """大轮的背包外圈多一道铜箍，方便在小尺寸物品栏里和普通轮区分"""
    wheel(model, stage, preview)
    if preview:
        for angle in (0, 45):
            for y in (0.78, 13.74):
                rim = model.box("patina", 5.21, y, 3.87, 10.79, y + 1.48, 4.51)
                rim["rotation"] = rotation(angle)
            for x in (0.78, 13.74):
                rim = model.box("patina", x, 5.21, 3.87, x + 1.48, 10.79, 4.51)
                rim["rotation"] = rotation(angle)
            for point in (0.34, 14.22):
                strap = model.box("brass", 7.45, point, 3.61, 8.55, point + 1.38, 12.21)
                strap["rotation"] = rotation(angle + 22.5)
                strap = model.box("brass", point, 7.45, 3.61, point + 1.38, 8.55, 12.21)
                strap["rotation"] = rotation(angle + 22.5)


def rotation(angle):
    """轮缘和水斗绕同一条水平轴线旋转"""
    return {"origin": [8, 8, 8], "axis": "z", "angle": angle}


def frame(model, top):
    """石磨的底脚、框条与侧面轴承共用一副底架"""
    model.box("iron", 0, 0, 0, 16, 1.8, 16)
    model.box("copper", 0.2, 1.8, 0.2, 15.8, 2.6, 15.8)
    for x in (0.3, 13.7):
        for z in (0.3, 13.7):
            model.box("shadow", x, 2.6, z, x + 2, top, z + 2)
            model.box("brass", x + 0.38, top - 1.6, z - 0.08, x + 1.62, top - 0.47, z + 2.08)
    for x in (0.1, 14.6):
        model.box("copper", x, 4.4, 4.4, x + 1.3, 11.6, 11.6)
    for x in (0, 15.46):
        model.box("rim", x, 5.05, 5.05, x + 0.54, 10.95, 10.95)


def mill(model, stage, preview):
    """沉木磨架托起浅灰石盘，正面收料口下有窄小铜槽"""
    frame(model, 10.7)
    model.box("walnut", 0.75, 2.6, 0.95, 15.25, 8.85, 15.05)
    model.box("sea", 0.5, 8.85, 0.5, 15.5, 9.65, 15.5)
    model.box("grit", 0.33, 9.65, 0.33, 15.67, 10.81, 15.67)
    model.box("iron", 4, 2.71, 0.61, 12, 6.08, 1)
    model.box("edge", 3.5, 2.55, 0.1, 12.5, 3.15, 1.5)
    model.face("brass", 8, 7.55, 0.73, 2.7, 1.1, 0.3)
    if preview:
        model.box("stone", 2, 10.81, 2, 14, 14.8, 14)
        model.box("copper", 6.47, 14.8, 6.47, 9.53, 15.97, 9.53)
        model.face("brass", 8, 4.4, 0.25, 4, 1, 0.5)


def resonator(model, stage, preview):
    """铜叉托住悬晶，两侧蓝色接线口和正面的取料槽互不遮挡"""
    model.box("iron", 0, 0, 0, 16, 2, 16)
    model.box("rim", 0.3, 2, 0.3, 15.7, 3.25, 15.7)
    model.box("copper", 1, 3.25, 1, 15, 3.85, 15)
    model.box("midnight", 2, 3.85, 2, 14, 4.25, 14)
    model.box("brass", 5, 4.25, 5, 11, 4.7, 11)
    light = "sapphire"
    if stage >= 2:
        light = "aqua"
    model.box(light, 6, 4.7, 6, 10, 4.95, 10)
    model.face("shadow", 8, 1.8, -0.06, 7.5, 1.9, 0.6)
    model.face(light, 8, 1.8, -0.12, 5.5, 0.72, 0.5)
    for left in (0, 14):
        model.box("brass", left, 1.2, 5, left + 2, 4.6, 11)
        model.box(light, left - 0.05, 1.75, 6, left + 2.05, 4.8, 10)
    for left in (1, 13):
        model.box("copper", left, 4.25, 6.5, left + 2, 12.4, 9.5)
        model.box("patina", left - 0.25, 5.25, 6.25, left + 2.25, 6.7, 9.75)
        model.box("brass", left - 0.25, 11.25, 6.25, left + 2.25, 12.8, 9.75)
        model.face(light, left + 1, 9, 6.35, 0.85, 3, 0.32)
    for left in (2, 11.5):
        model.box("copper", left, 12, 7, left + 2.5, 13.6, 9)
    if preview:
        # 背包里不执行方块实体渲染，单独放一颗静止的切面晶体
        model.box("violet", 5.5, 8, 6, 10.5, 12.5, 10)
        model.box("amethyst", 6.5, 6.5, 6.5, 9.5, 14, 9.5)
        model.box("lilac", 7.2, 6, 7.2, 8.8, 15, 8.8)
        model.face("lilac", 7, 10, 5.8, 1, 4, 0.6)


def sluice(model, stage, preview):
    """木制箱梁夹住铜轴，底部蓝条标明通水方向"""
    model.box("shadow", 0, 0, 2, 16, 16, 15)
    model.box("oak", 1, 1, 1.86, 15, 15, 2.3)
    for x in (0, 13.8):
        model.box("copper", x, 0.4, 0.5, x + 2.2, 15.6, 15.5)
        for y in (2.5, 13.4):
            model.face("brass", x + 1.1, y, 0.25, 1.05, 1.05, 0.53)
    model.box("sea", 2.2, 12.66, 0.88, 13.8, 14.44, 15.2)
    model.box("sea", 2.2, 1.5, 0.9, 13.8, 3.22, 15.2)
    light = "iron"
    if stage >= 2:
        light = "glass"
    model.face(light, 8, 2.3, 0.67, 5.5, 0.83, 0.3)
    if preview:
        model.box("walnut", 1.95, 5, 0.13, 14.05, 11, 2)
        for x in (3, 7, 11):
            model.box("brass", x, 4.55, 0.03, x + 2, 11.45, 1)


def lift(model, stage, preview):
    """前缘卷筒对着井道，顶面的蓝晶箭头始终指向吊篮一侧"""
    model.box("iron", 0, 0, 5.5, 16, 16, 16)
    model.box("iron", 0, 0, 0, 16, 4.6, 5.5)
    model.box("iron", 0, 10.82, 0, 16, 16, 5.5)
    model.box("sea", 1, 12, -0.15, 15, 15, 1)
    for x in (0.24, 13.5):
        model.box("copper", x, 0.25, -0.34, x + 2.26, 15.75, 1.1)
    model.box("walnut", 2.56, 2.1, -0.26, 13.44, 4.28, 0.2)
    for edge in (1, 13):
        model.box("patina", edge, 16, 1, edge + 2, 16.08, 15)
    model.box("brass", 3, 16, 13, 13, 16.07, 15)
    color = "glass"
    if stage == 0:
        color = "copper"
    model.box(color, 7, 16, 2, 9, 16.09, 12)
    for x in (5, 9):
        model.box(color, x, 16, 4, x + 2, 16.09, 6)
    for x in (3, 11):
        model.box(color, x, 16, 6, x + 2, 16.09, 8)
    if preview:
        model.box("oak", 3, 5.3, -0.4, 13, 10.1, 1)
        for x in (3, 11):
            model.box("brass", x, 4.9, -0.6, x + 2, 10.4, 0.18)


def electric_case(model, stage, rim):
    """深色机壳的背面嵌入铜插座，机顶留出与两侧转轴垂直的控制点"""
    frame(model, 14.5)
    model.box("midnight", 0.9, 2.61, 2.34, 15.1, 14.5, 14.32)
    model.box(rim, 0.35, 14.5, 0.35, 15.65, 15.64, 15.65)
    model.box("iron", 1.98, 15.64, 1.98, 14.02, 15.83, 14.02)
    model.box("copper", 5, 15.83, 5, 11, 15.94, 11)
    crystal = "sapphire"
    if stage == 2:
        crystal = "aqua"
    model.box(crystal, 6, 15.94, 6, 10, 16, 10)
    for x in (3, 11.8):
        model.box("brass", x, 15.83, 3, x + 1.2, 15.95, 13)
    model.box("iron", 2, 2.64, 14.32, 14, 14.4, 15.08)
    model.box("copper", 3, 3.5, 15.08, 13, 13.5, 15.6)
    model.box("shadow", 4, 4.5, 15.6, 12, 12.5, 15.85)
    for x in (5.15, 9.15):
        model.box("brass", x, 6, 15.85, x + 1.7, 11, 16)
    for x in (2.35, 12.55):
        model.box("iron", x, 3, 0.8, x + 1.1, 14, 2.7)
    for y in (2.73, 13.26):
        model.box(rim, 3.47, y, 0.48, 12.53, y + 1.11, 2.59)
    model.face("midnight", 8, 8.56, 2.05, 10.5, 10.5, 0.38)


def dynamo(model, stage, preview):
    """铜色外圈、四组绕线、中央蓝晶和机顶朝外的送电记号"""
    electric_case(model, stage, "copper")
    for x, z in ((7, 12.3), (6, 11.3), (8, 11.3)):
        model.box("aqua", x, 15.83, z, x + 2, 15.96, z + 1)
    if preview:
        for angle in (0, 90, 180, 270):
            turn = {"origin": [8, 8.5, 0], "axis": "z", "angle": angle}
            bar = model.box("copper", 6, 11.4, 0.52, 10, 13.16, 1.72)
            bar["rotation"] = turn
            band = model.box("brass", 7.5, 11.25, 0.36, 8.5, 13.32, 0.82)
            band["rotation"] = turn
        model.face("sapphire", 8, 8.5, 0.44, 5.25, 5.25, 1.48)
        model.face("aqua", 8, 8.5, 0.23, 3.4, 3.4, 0.36)
        model.face("ice", 8.7, 9, 0.1, 1.23, 1.24, 0.22)


def motor(model, stage, preview):
    """蓝绿色外壳与横向铜翼区别于发电机，机顶箭头指向晶芯"""
    electric_case(model, stage, "patina")
    for x, z in ((7, 11.3), (6, 12.3), (8, 12.3)):
        model.box("aqua", x, 15.83, z, x + 2, 15.96, z + 1)
    if preview:
        for angle in (0, 60, 120):
            bar = model.box("patina", 7.25, 3.9, 0.91, 8.75, 13.1, 1.83)
            bar["rotation"] = {"origin": [8, 8.5, 0], "axis": "z", "angle": angle}
        model.face("brass", 8, 8.5, 0.44, 4.5, 4.5, 1.48)
        model.face("glass", 8, 8.5, 0.22, 2.7, 2.7, 0.39)


def export(pack, name, builder, particle, renderer):
    """三个机壳阶段复用反转时的外观，真正的转向由客户端转速曲线决定"""
    pack.addon.client.append("dev.sapphirelogic.resonance.content.engineering." + renderer + "::register")
    variants = {}
    for stage in range(3):
        model = Housing()
        builder(model, stage, False)
        model_id = model.save(pack, name + "_" + str(stage), particle)
        for facing, rotation_y in DIRECTIONS.items():
            state = {"model": model_id, "y": rotation_y}
            variants[f"facing={facing},stage={stage}"] = state
            if stage == 2:
                variants[f"facing={facing},stage=3"] = state
    pack.write_json(ASSETS + "blockstates/" + name + ".json", {"variants": variants})
    preview = Housing()
    builder(preview, 2, True)
    model_id = preview.save(pack, name + "_item", particle)
    pack.write_json(ASSETS + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": model_id}})
