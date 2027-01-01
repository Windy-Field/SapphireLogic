package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** 每台报务员的左右钩、目标玩家和放开时刻。客户端只读取自己的实体同步表 */
public final class ListenerHooks {
    private final Listener owner;
    private final SynchedEntityData data;
    private final Fields fields;

    /** 字段编号可共用，位置和收绳状态必须取自本机 */
    ListenerHooks(Listener owner, Fields fields) {
        this.owner = owner;
        this.data = owner.getEntityData();
        this.fields = fields;
    }

    /** 左右腕各自锁定一个世界位置，只同步相对机身的短距离，远处也有足够精度 */
    public void lock(Vec3 left, Vec3 right) {
        data.set(fields.left, left.subtract(owner.position()).toVector3f());
        data.set(fields.right, right.subtract(owner.position()).toVector3f());
    }

    /** 只有抓住人的那一侧延时收绳，另一侧按原定时刻返回 */
    public void grip(int side, int playerId) {
        data.set(fields.side, side);
        data.set(fields.player, playerId);
        data.set(fields.release, RescueHook.STRIKE + RescueHook.HOLD_TICKS);
    }

    /** 断开时把最后的接触点交给客户端，让收绳动作从那里开始 */
    public void release(int age, Vec3 lastContact) {
        var offset = lastContact.subtract(owner.position()).toVector3f();
        if (gripSide() == RescueHook.LEFT) {
            data.set(fields.left, offset);
        } else {
            data.set(fields.right, offset);
        }
        data.set(fields.release, age);
        data.set(fields.player, -1);
    }

    /** 开始新一轮前清除上一轮的坐标和目标编号 */
    public void clear() {
        data.set(fields.left, new Vector3f());
        data.set(fields.right, new Vector3f());
        data.set(fields.player, -1);
        data.set(fields.side, 0);
        data.set(fields.release, RescueHook.STRIKE);
    }

    /** 取出指定腕部的落点，供机身模型和可见范围共同使用 */
    public Vec3 offset(int side) {
        var offset = data.get(fields.right);
        if (side == RescueHook.LEFT) {
            offset = data.get(fields.left);
        }
        return new Vec3(offset.x(), offset.y(), offset.z());
    }

    /** 哪只爪抓住了目标，零表示都没抓住 */
    public int gripSide() {
        return data.get(fields.side);
    }

    /** 客户端通过原版同步的玩家位置跟随目标，不需要逐刻发送整条钢缆 */
    public int heldPlayer() {
        return data.get(fields.player);
    }

    /** 命中和挣脱都使用同一个锁甲阶段时钟 */
    public int releaseAt() {
        return data.get(fields.release);
    }

    /** 一次登记双钩所用的网络字段，所有报务员按相同次序读取 */
    static final class Fields {
        private final EntityDataAccessor<Vector3fc> left =
                SynchedEntityData.defineId(Listener.class, EntityDataSerializers.VECTOR3);
        private final EntityDataAccessor<Vector3fc> right =
                SynchedEntityData.defineId(Listener.class, EntityDataSerializers.VECTOR3);
        private final EntityDataAccessor<Integer> player =
                SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
        private final EntityDataAccessor<Integer> side =
                SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
        private final EntityDataAccessor<Integer> release =
                SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);

        /** 两侧先收回腕座，未抓住玩家时不保存目标编号 */
        void define(SynchedEntityData.Builder data) {
            data.define(left, new Vector3f());
            data.define(right, new Vector3f());
            data.define(player, -1);
            data.define(side, 0);
            data.define(release, RescueHook.STRIKE);
        }
    }
}
