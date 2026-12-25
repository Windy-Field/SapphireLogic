package dev.sapphirelogic.tools.workbench;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** 先在副本上补齐一份配方的缺口，所有原料都足够时才由服务端写回 */
public final class WorkbenchFill {
    private final Map<Integer, ItemStack> changes = new LinkedHashMap<>();
    private Component problem;

    /** 客户端预览和服务端实际操作共用检查规则，不使用查看器提供的数量 */
    public WorkbenchFill(WorkbenchMenu menu, int plan, Player player) {
        if (plan < 0 || plan >= menu.planCount() || player.isSpectator() || player.containerMenu != menu) {
            problem = Component.translatable("sapphirelogic.fill.invalid");
            return;
        }
        if (!menu.canSelect()) {
            problem = Component.translatable("sapphirelogic.bench.locked");
            return;
        }
        for (int slot = 0; slot < menu.inputCount(); slot = slot + 1) {
            ItemStack cost = menu.cost(plan, slot);
            problem = prepareSlot(menu, player, slot, cost);
            if (problem != null) {
                changes.clear();
                return;
            }
        }
    }

    /** 返回第一项未满足的条件，空值表示本次请求可以执行 */
    public Component problem() {
        return problem;
    }

    /** 仅供已经校验过玩家身份、窗口和距离的服务端菜单调用 */
    boolean apply(WorkbenchMenu menu) {
        if (problem != null) {
            return false;
        }
        for (Map.Entry<Integer, ItemStack> change : changes.entrySet()) {
            Slot slot = menu.getSlot(change.getKey());
            slot.set(change.getValue());
        }
        return true;
    }

    /** 已放好的材料计入需求，多放的材料保留原位 */
    private Component prepareSlot(WorkbenchMenu menu, Player player, int slot, ItemStack cost) {
        Slot destination = menu.getSlot(slot);
        ItemStack existing = destination.getItem();
        if (!destination.mayPlace(cost) || cost.getCount() > destination.getMaxStackSize(cost)) {
            return Component.translatable("sapphirelogic.fill.invalid");
        }
        if (!existing.isEmpty() && !existing.is(cost.getItem())) {
            return Component.translatable("sapphirelogic.fill.occupied");
        }
        int missing = cost.getCount() - existing.getCount();
        if (missing <= 0) {
            return null;
        }
        if (!existing.isEmpty() && !WorkbenchMenu.canStack(existing, cost)) {
            return Component.translatable("sapphirelogic.fill.occupied");
        }

        // 背包紧跟原料槽和成品槽，包含快捷栏，不碰副手、护甲和鼠标上的物品
        int first = menu.inputCount() + 1;
        for (int source = first; source < menu.slots.size() && missing > 0; source = source + 1) {
            Slot inventory = menu.getSlot(source);
            if (!inventory.mayPickup(player)) {
                continue;
            }
            ItemStack available = changes.getOrDefault(source, inventory.getItem());
            if (available.isEmpty() || !WorkbenchMenu.canStack(available, cost)) {
                continue;
            }
            int amount = Math.min(missing, available.getCount());
            ItemStack remainder = available.copy();
            remainder.shrink(amount);
            if (remainder.isEmpty()) {
                remainder = ItemStack.EMPTY;
            }
            changes.put(source, remainder);
            missing = missing - amount;
        }
        if (missing > 0) {
            return Component.translatable("sapphirelogic.fill.missing", cost.getHoverName(), missing);
        }
        changes.put(slot, cost);
        return null;
    }
}
