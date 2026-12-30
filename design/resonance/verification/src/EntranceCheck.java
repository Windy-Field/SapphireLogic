package dev.sapphirelogic.resonance.check;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;

/** 从客户端读取实际入口牌，检查新世界和旧存档里的两块标牌都按当前语言显示 */
final class EntranceCheck {
    static final int SPAWN_COLUMN = -3;
    private final int row;
    private final String wake;
    private final String action;
    private volatile boolean checked;
    private boolean matches;

    /** 左牌写开战方法，右牌写场地机关，位置随建筑旋转 */
    EntranceCheck(int row, String wake, String action) {
        this.row = row;
        this.wake = wake;
        this.action = action;
    }

    /** 等两块牌都同步到客户端再检查，不能拿服务端的默认中文代替渲染结果 */
    void read(SiteFrame building) {
        if (checked || building == null) {
            return;
        }
        var game = Minecraft.getInstance();
        BlockPos left = building.at(-4, 3, row);
        BlockPos right = building.at(4, 3, row);
        if (!(game.level.getBlockEntity(left) instanceof SignBlockEntity start)) {
            return;
        }
        if (!(game.level.getBlockEntity(right) instanceof SignBlockEntity controls)) {
            return;
        }
        matches = fits(start, wake) && fits(controls, action);
        checked = true;
    }

    /** 原版会截断过长的行，因此要用客户端当前字体测量实际像素宽度 */
    private boolean fits(SignBlockEntity sign, String group) {
        var game = Minecraft.getInstance();
        var messages = sign.getText(SignTextSlot.FRONT).getMessages(false);
        boolean valid = true;
        for (int index = 0; index < 4; index = index + 1) {
            String key = "sign.sapphirelogic." + group + "." + (index + 1);
            String expected = Component.translatable(key).getString();
            var line = messages.get(index);
            int width = game.font.width(line);
            if (!expected.equals(line.getString()) || width > sign.getMaxTextLineWidth() || expected.equals(key)) {
                valid = false;
            }
            System.out.println("ARENA SIGN " + key + " pixels=" + width + " text=" + line.getString());
        }
        return valid;
    }

    /** 初次加载世界时可以多等几秒，缺失标牌也要按时报告 */
    boolean complete(int tick) {
        return tick >= 90 && (checked || tick >= 180);
    }

    /** 由服务端试验统一统计失败次数 */
    void verify(FieldVisit visit) {
        visit.expect(checked && matches, "入口标牌缺失、翻译不一致或文字太宽");
    }
}
