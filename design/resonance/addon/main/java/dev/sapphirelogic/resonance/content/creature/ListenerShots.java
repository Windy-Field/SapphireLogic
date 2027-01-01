package dev.sapphirelogic.resonance.content.creature;

import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** 同一组导弹只记录一次炮口和时钟，追踪时增量同步有变化的落点 */
public final class ListenerShots {
    private final SynchedEntityData data;
    private final Fields fields;

    /** 飞行状态绑定当前实体，重连或切换到另一座站台时不会读到上一组落点 */
    ListenerShots(SynchedEntityData data, Fields fields) {
        this.data = data;
        this.fields = fields;
    }

    /** 先记录发射瞬间的炮口位置和全部目的地，最后才公布有效数量 */
    public void launch(Vec3 origin, List<BlockPos> marks, long now, int damage, boolean line, int tracking) {
        BlockPos base = BlockPos.containing(origin);
        data.set(fields.block, base);
        data.set(fields.offset, origin.subtract(Vec3.atLowerCornerOf(base)).toVector3f());
        data.set(fields.start, now);
        data.set(fields.strength, damage);
        data.set(fields.dash, line);
        guide(marks, tracking);
        data.set(fields.count, marks.size());
    }

    /** 原版实体同步只发送发生改变的字段，固定弹不会随目标移动重复发包 */
    public void guide(List<BlockPos> marks, int tracking) {
        data.set(fields.tracking, tracking);
        for (int index = 0; index < marks.size(); index = index + 1) {
            data.set(fields.targets.get(index), marks.get(index));
        }
    }

    /** 目标失效或进入最后一秒时，追踪标线立即换成固定标线 */
    public boolean tracking(int index) {
        if (index < 0 || index >= count() || index >= ListenerVolley.MAX_GUIDED) {
            return false;
        }
        int pair = index / ListenerVolley.GUIDED_COUNT;
        int bit = 1 << pair;
        return (data.get(fields.tracking) & bit) != 0;
    }

    /** 结算、退场或放弃时撤销全部标记 */
    public void clear() {
        data.set(fields.tracking, 0);
        data.set(fields.count, 0);
    }

    /** 返回当前齐射包含的落点数 */
    public int count() {
        return data.get(fields.count);
    }

    /** 返回这一组起飞时的游戏刻 */
    public long start() {
        return data.get(fields.start);
    }

    /** 在途攻击保留起飞时的威力，即使飞行中跨过第十轮也不改变 */
    public int strength() {
        return data.get(fields.strength);
    }

    /** 长划沿一条直线轰击，短点散落在瞄准点附近 */
    public boolean isDash() {
        return data.get(fields.dash);
    }

    /** 恢复精确的发射点，不从玩家头顶或目标落点倒推 */
    public Vec3 origin() {
        var local = data.get(fields.offset);
        Vec3 corner = Vec3.atLowerCornerOf(data.get(fields.block));
        return corner.add(local.x(), local.y(), local.z());
    }

    /** 按同一组内的编号读取实际服务器落点 */
    public BlockPos target(int index) {
        return data.get(fields.targets.get(index));
    }

    /** 这一组编号只分配一次，实际弹数和落点保存在每台实体自己的数据中 */
    static final class Fields {
        private final EntityDataAccessor<Long> start;
        private final EntityDataAccessor<Integer> count;
        private final EntityDataAccessor<Integer> strength;
        private final EntityDataAccessor<Boolean> dash;
        private final EntityDataAccessor<Integer> tracking;
        private final EntityDataAccessor<BlockPos> block;
        private final EntityDataAccessor<org.joml.Vector3fc> offset;
        private final List<EntityDataAccessor<BlockPos>> targets = new ArrayList<>();

        /** 从实体类初始化时分配编号，保留小数偏移避免远离世界原点后弹道跳动 */
        Fields() {
            start = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.LONG);
            count = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
            strength = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
            dash = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.BOOLEAN);
            tracking = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.INT);
            block = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.BLOCK_POS);
            offset = SynchedEntityData.defineId(Listener.class, EntityDataSerializers.VECTOR3);
            for (int index = 0; index < ListenerVolley.MAX_COUNT; index = index + 1) {
                targets.add(SynchedEntityData.defineId(Listener.class, EntityDataSerializers.BLOCK_POS));
            }
        }

        /** 每个实体拥有各自的发射记录，初始没有在途爆破弹 */
        void define(SynchedEntityData.Builder data) {
            data.define(start, 0L);
            data.define(count, 0);
            data.define(strength, 0);
            data.define(dash, false);
            data.define(tracking, 0);
            data.define(block, BlockPos.ZERO);
            data.define(offset, new Vector3f());
            for (var target : targets) {
                data.define(target, BlockPos.ZERO);
            }
        }
    }
}
