"""用旧版原生向量完成关节运动，水轮仍只保留外露表面"""
import re
from changes import add_import, drop_import, section


def adapt(name, text):
    """早期客户端使用原版数学库，不额外打包第三方矩阵库"""
    text = text.replace("org.joml.Vector3f", "com.mojang.math.Vector3f")
    if name == "HammerMotion":
        return hammer(text)
    if name == "GrapnelMotion":
        return hook(text)
    if name == "WheelFaces":
        text = add_import(text, "org.spongepowered.asm.mixin.Mutable")
        return text.rstrip()[:-1] + """
    /** 模型烘焙时替换一次面片数组，去掉相邻轮箍重合的内部封口 */
    @Mutable
    @Accessor("polygons")
    void sapphirelogicKeep(ModelPart.Polygon[] faces);
}
"""
    if name == "MachineMesh":
        return wheel(text)
    return text


def hammer(text):
    """以关节自身的 Z、Y、X 轴顺次旋转，肩部倾斜时锤头仍能落到地面"""
    text = drop_import(text, "Quaternionf")
    text = text.replace("Quaternionf", "JointTurn")
    text = text.replace("    private final Vector3f angles = new Vector3f();\n", "")
    text = text.replace("extend(engine.y + origin.y);", "extend(engine.y + origin.y());")
    text = text.replace("rotation.getEulerAnglesZYX(angles);\n        joint.setRotation(angles.x, angles.y, angles.z);",
                        "rotation.apply(joint);")
    return text


def hook(text):
    """让腕座和钩尖使用同一逆变换，处理机身转向和靠近时的避让"""
    text = text.replace("org.joml.Matrix4f", "com.mojang.math.Matrix4f")
    text = add_import(text, "com.mojang.math.Vector4f")
    text = text.replace("return new Matrix4f(frame.last().pose()).invert();", """Matrix4f inverse = frame.last().pose().copy();
        inverse.invert();
        return inverse;""")
    text = section(text, "        Vector3f point = new Vector3f(across", "\n    }",
                   """        Vector4f point = new Vector4f(across, height, along, 1);
        point.transform(inverse);
        Vector3f result = new Vector3f(point);
        result.mul(16);
        return result;""")
    text = re.sub(r"socket.x = socket.x (.*);\n        socket.z = socket.z (.*);",
                  r"float x = socket.x \1;\n        float z = socket.z \2;\n        socket.set(x, socket.y, z);", text)
    text = re.sub(r"\b(socket|front)\.([xyz])\b", r"\1.\2()", text)
    return text.replace("return socket.length();", "return (float) Math.sqrt(socket.dot(socket));")


def wheel(text):
    """旧版立方体默认总有六个面。用未经旋转的法线辨认两侧封口"""
    text = add_import(text, "dev.sapphirelogic.resonance.tools.hud.mixin.WheelFaces")
    text = text.replace("return new ModelPart.Cube(", "var cube = new ModelPart.Cube(")
    text = text.replace("WorksTexture.SIZE, faces);", """WorksTexture.SIZE);
            if (faces == RIM_FACES) {
                WheelFaces mesh = (WheelFaces) (Object) cube;
                ModelPart.Polygon[] visible = new ModelPart.Polygon[faces.size()];
                int index = 0;
                for (var face : mesh.sapphirelogicFaces()) {
                    if (face.normal.x() == 0) {
                        visible[index] = face;
                        index = index + 1;
                    }
                }
                mesh.sapphirelogicKeep(visible);
            }
            return cube;""")
    return text
