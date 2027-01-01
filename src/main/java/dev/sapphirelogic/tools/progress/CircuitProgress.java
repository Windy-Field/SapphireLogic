package dev.sapphirelogic.tools.progress;

import dev.sapphirelogic.tools.logic.GatePlan;
import dev.sapphirelogic.tools.workbench.WorkbenchPlan;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** 只有原版无法直接观察的电路操作才从服务端提交，进度和奖励由原版保存 */
public final class CircuitProgress {
    private static final String NAMESPACE = "sapphirelogic:";
    private static final String ACTION = "action";

    /** 装配成功后分别记录每一种门，重复装配同一种不会增加种类数 */
    public static void assembled(Player player, WorkbenchPlan plan) {
        if (plan instanceof GatePlan) {
            award(player, "first_gate");
            award(player, "all_gates", plan.result);
        }
    }

    /** 单一操作的进度共用同名条件 */
    public static void award(Player player, String name) {
        award(player, name, ACTION);
    }

    /** 每次从当前服务器查找进度，数据包重载或移除进度后也不会引用过期定义 */
    private static void award(Player player, String name, String criterion) {
        if (!(player instanceof ServerPlayer) || player.isSpectator()) {
            return;
        }
        ServerPlayer user = (ServerPlayer) player;
        Identifier id = Identifier.tryParse(NAMESPACE + name);
        var server = user.level().getServer();
        var advancement = server.getAdvancements().get(id);
        if (advancement != null) {
            user.getAdvancements().award(advancement, criterion);
        }
    }
}
