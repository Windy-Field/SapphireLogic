package dev.sapphirelogic.resonance.content.creature;

import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** 把锤臂的空间旋转转换成旧版模型的三个局部转角 */
final class JointTurn {
    private Quaternion rotation = Quaternion.ONE.copy();

    /** 与模型的骨骼变换保持同样的旋转顺序 */
    void rotationZYX(float roll, float yaw, float pitch) {
        rotation = Vector3f.ZP.rotation(roll);
        rotateY(yaw);
        rotateX(pitch);
    }

    /** 把肩轴位置换算到当前机身的坐标系 */
    void transform(Vector3f offset) {
        offset.transform(rotation);
    }

    /** 回到父关节未旋转时的方向 */
    void invert() {
        rotation.conj();
    }

    /** 组合父关节和子关节的旋转 */
    void mul(JointTurn next) {
        rotation.mul(next.rotation);
    }

    /** 复制姿势，避免转动肘部时一起改变肩甲 */
    void set(JointTurn source) {
        rotation = source.rotation.copy();
    }

    /** 朝机身内侧收起前臂 */
    void rotateY(float angle) {
        rotation.mul(Vector3f.YP.rotation(angle));
    }

    /** 沿肘关节抬起或落下重锤 */
    void rotateX(float angle) {
        rotation.mul(Vector3f.XP.rotation(angle));
    }

    /** 从单位四元数取回 Z、Y、X 顺序的欧拉角。限制反正弦的输入，消除浮点舍入误差 */
    void apply(ModelPart joint) {
        float x = rotation.i();
        float y = rotation.j();
        float z = rotation.k();
        float w = rotation.r();
        float sine = Mth.clamp(2 * (w * y - z * x), -1, 1);
        joint.xRot = (float) Math.atan2(2 * (w * x + y * z), 1 - 2 * (x * x + y * y));
        joint.yRot = (float) Math.asin(sine);
        joint.zRot = (float) Math.atan2(2 * (w * z + x * y), 1 - 2 * (y * y + z * z));
    }
}
