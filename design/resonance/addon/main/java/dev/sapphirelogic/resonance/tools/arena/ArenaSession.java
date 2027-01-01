package dev.sapphirelogic.resonance.tools.arena;

import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

import java.util.UUID;

/** 一座场地的一次挑战。守卫离开视距不会抹掉名额，战斗结算与实体死亡动画分开记录 */
public final class ArenaSession {
    static final Codec<ArenaSession> CODEC = RecordCodecBuilder.create(ArenaSession::fields);
    private static final String READY = "ready";
    private static final String ACTIVE = "active";
    private static final String WON = "won";
    private static final String RESCUED = "rescued";
    private static final String REMOVED = "removed";
    public final BlockPos center;
    public final UUID owner;
    public final ForgeCycle cycle;
    private final String structure;
    private String state;
    private ArenaRegistry registry;

    /** 新登记的守卫从未开战状态开始 */
    ArenaSession(ArenaSite site, UUID owner) {
        this(site.center, site.kind.structure.toString(), owner, READY, new ForgeCycle());
    }

    /** 读档时保留上一轮的状态和供电期限 */
    private ArenaSession(BlockPos center, String structure, UUID owner, String state, ForgeCycle cycle) {
        this.center = center;
        // 旧场次单独保存了建筑名，读档时同步迁移，保留守卫编号和战斗状态
        this.structure = structure.replace("sapphirelogic:ruins/", "sapphirelogic:");
        this.owner = owner;
        this.state = state;
        this.cycle = cycle;
    }

    /** 旧的场次对象即便仍留在内存中，也不能在管理员重开后继续控制机关 */
    public boolean current() {
        return !closed() && registry.find(center) == this;
    }

    /** 只有原结构与实体编号都一致，才允许恢复正式战斗 */
    public boolean matches(ArenaSite site, UUID id) {
        return center.equals(site.center) && structure.equals(site.kind.structure.toString()) && owner.equals(id);
    }

    /** 战胜与管理员清除都会封存本轮，未知状态也不允许重复结算 */
    public boolean closed() {
        return !READY.equals(state) && !ACTIVE.equals(state) && !rescued();
    }

    /** 接回的零号保留原有场地名额，不能再激活或领取第二份奖励 */
    public boolean rescued() {
        return RESCUED.equals(state);
    }

    /** 先登记和平结局，再由正式场地给参与者发放纪念品 */
    boolean rescue() {
        if (!current() || rescued()) {
            return false;
        }
        state = RESCUED;
        changed();
        return true;
    }

    /** 只在开战或休眠的边界写入，不因血条每刻更新而重复存档 */
    public void active(boolean fighting) {
        String next = READY;
        if (fighting) {
            next = ACTIVE;
        }
        if (current() && !rescued() && !state.equals(next)) {
            state = next;
            changed();
        }
    }

    /** 先封存再给本次有效击败发奖，后续死亡回调不会再次得到许可 */
    public boolean finish(boolean victory) {
        if (!current() || rescued() && victory) {
            return false;
        }
        state = REMOVED;
        if (victory) {
            state = WON;
        }
        // 机柜若还没随守卫一起加载，保留待复位记录，等区块回来再断电
        changed();
        return victory;
    }

    /** 开关、计时和战斗状态都保存在同一份世界记录里 */
    public void changed() {
        registry.track(this);
        registry.setDirty();
    }

    /** 管理员检查时使用已经保存的状态 */
    public String state() {
        return state;
    }

    /** 由所在维度的登记表接收此场次的变更 */
    void connect(ArenaRegistry registry) {
        this.registry = registry;
    }

    /** 结构名和原点固定不变，允许实体在场内移动 */
    private static App<RecordCodecBuilder.Mu<ArenaSession>, ArenaSession> fields(
            RecordCodecBuilder.Instance<ArenaSession> fields) {
        var location = BlockPos.CODEC.fieldOf("center").forGetter(ArenaSession::center);
        var kind = Codec.STRING.fieldOf("structure").forGetter(ArenaSession::structure);
        var owner = UUIDUtil.CODEC.fieldOf("guardian").forGetter(ArenaSession::owner);
        var state = Codec.STRING.fieldOf("state").forGetter(ArenaSession::state);
        var cycle = ForgeCycle.CODEC.fieldOf("cycle").forGetter(ArenaSession::cycle);
        return fields.group(location, kind, owner, state, cycle).apply(fields, ArenaSession::new);
    }

    /** 存档使用建筑原点 */
    private BlockPos center() {
        return center;
    }

    /** 存档使用结构的完整注册名 */
    private String structure() {
        return structure;
    }

    /** 存档只保留守卫的永久编号，不持有实体引用 */
    private UUID owner() {
        return owner;
    }

    /** 保存机柜的轮换和定时状态 */
    private ForgeCycle cycle() {
        return cycle;
    }
}
