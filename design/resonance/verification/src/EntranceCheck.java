package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.hud.ArenaHints;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** 重访入口时只看一行开战提示，核对原来的两处教学牌都已清理 */
final class EntranceCheck {
    static final int SPAWN_COLUMN = -3;
    private final int row;
    private final String venue;
    private volatile boolean checked;
    private boolean matches;

    /** 旧牌位置用于检查升级后的试玩世界，提示在新旧存档使用相同翻译 */
    EntranceCheck(int row, String venue) {
        this.row = row;
        this.venue = venue;
    }

    /** 等待机身和玩家模式都同步到客户端，再检查实际文字 */
    void read(SiteFrame building) {
        if (checked || building == null) {
            return;
        }
        var game = Minecraft.getInstance();
        if (game.level == null || game.player == null || game.level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        Component hint = ArenaHints.current(game.player);
        if (hint == null) {
            return;
        }
        String key = "arena.sapphirelogic_resonance." + venue;
        String expected = Component.translatable(key).getString();
        matches = !expected.equals(key) && expected.equals(hint.getString());
        for (int column : new int[]{-4, 4}) {
            if (game.level.getBlockEntity(building.at(column, 3, row)) instanceof SignBlockEntity) {
                matches = false;
            }
        }
        System.out.println("ARENA HINT " + venue + " text=" + hint.getString());
        checked = true;
    }

    /** 读档稍有延迟时保留九秒的等待时间 */
    boolean complete(int tick) {
        return tick >= 90 && (checked || tick >= 180);
    }

    /** 由服务端试验统一统计失败次数 */
    void verify(FieldVisit visit) {
        visit.expect(checked && matches, "入口提示不符或旧牌仍在 " + venue);
    }
}
