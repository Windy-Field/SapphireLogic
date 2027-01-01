package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.tools.signal.SapphireButton;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** 组合版客户端独自核对眼灯和开甲，基础版不用加载任何谐振界类 */
final class PartySignalView {
    private final boolean guest;
    private boolean pressed;
    private boolean tracked;
    private boolean locked;
    private UUID identity;
    private StationSignal question;

    /** 访客到达报台后回电，房主留在场地中央观察 */
    PartySignalView(boolean guest) {
        this.guest = guest;
    }

    /** 只读客户端自己的实体副本，不通过内置服务器查询正确答案 */
    boolean opened(Minecraft game) {
        var room = game.player.getBoundingBox().inflate(55);
        for (Listener boss : game.level.getEntitiesOfClass(Listener.class, room)) {
            if (boss.phase() == Phase.CALL && identity == null && StationSignal.CALLS.contains(boss.question())) {
                identity = boss.getUUID();
                question = boss.question();
                System.out.println("PARTY LINK received " + question + " " + identity + " " + boss.getDisplayName().getString());
            }
            if (!boss.getUUID().equals(identity)) {
                continue;
            }
            checkVolley(boss);
            if (guest && !pressed && boss.phase() == Phase.CALL) {
                answer(game);
            }
            if (boss.phase() == Phase.OPEN && boss.exposed() && boss.getHealth() == Listener.HEALTH) {
                if (tracked && locked && (!guest || pressed)) {
                    System.out.println("PARTY LINK open " + question + " " + identity);
                    return true;
                }
            }
        }
        return false;
    }

    /** 两台客户端都要收到四枚导弹的追踪标志和最后一秒的锁定消息 */
    private void checkVolley(Listener boss) {
        int count = boss.shots.count();
        if (locked || count < 4 || count > 5) {
            return;
        }
        int guided = 0;
        for (int index = 0; index < count; index = index + 1) {
            if (boss.shots.tracking(index)) {
                guided = guided + 1;
            }
        }
        if (guided == 4) {
            tracked = true;
        } else if (tracked && guided == 0) {
            locked = true;
            System.out.println("PARTY LINK locked four guided missiles");
        }
    }

    /** 站在报台旁后正常右键按钮。若客户端没有加载到按钮，不能发出回信 */
    private void answer(Minecraft game) {
        BlockPos feet = game.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, 0, -2), feet.offset(2, 0, 2))) {
            if (game.level.getBlockState(pos).getBlock() instanceof SapphireButton) {
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false);
                game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, hit);
                pressed = true;
                System.out.println("PARTY LINK guest pressed " + pos);
                return;
            }
        }
    }
}
