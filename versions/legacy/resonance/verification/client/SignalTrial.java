package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.tools.machine.TapeCode;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 通过原版玩家交互和物理蓝钮完成一场战斗，过程中只读取正式守卫的状态 */
final class SignalTrial {
    private static final boolean RESCUE = Boolean.getBoolean("sapphirelogic.expeditionRescue");
    private static final int BLANK_LAST_HOLE = 0b10111100;
    private static final int ANSWER_TICK = 22;
    private static final int STRIKE_TICK = 28;
    private static final int PARTIAL_DAMAGE = 7;
    private static final int LIMIT = 11000;
    private final Listener boss;
    private final ServerLevel level;
    private final ServerPlayer player;
    private final StationLayout deck;
    private Phase previous;
    private int elapsed;
    private int calls;
    private int openings;
    private int layers;
    private int finishing;
    private int sent;
    private float expected = Listener.HEALTH;

    /** 在已确认自然绑定的站台使用紫水晶碎片唤醒报务员 */
    SignalTrial(Listener boss, ServerLevel level, ServerPlayer player) {
        this.boss = boss;
        this.level = level;
        this.player = player;
        deck = new StationLayout(boss.binding().center(), boss.binding().rotation());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
        player.interactOn(boss, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        closed();
    }

    /** 每刻从当前行为判断玩家下一步，直到正式进度到账 */
    boolean advance() {
        elapsed = elapsed + 1;
        if (elapsed > LIMIT) {
            throw new IllegalStateException("报务员战斗超时 " + boss.phase() + " 已完成 " + layers);
        }
        if (finishing > 0) {
            finishing = finishing + 1;
            if (finishing > 60) {
                reward();
                return true;
            }
            return false;
        }
        Phase phase = boss.phase();
        int age = boss.poseTicks();
        if (phase != previous) {
            entered(phase);
        }
        if (phase == Phase.CALL && age == ANSWER_TICK && calls > 1) {
            answer(calls == 2);
        }
        if (phase == Phase.DODGE && age == 15) {
            closed();
        }
        if (phase == Phase.OPEN && age == STRIKE_TICK && openings > 1) {
            strike();
        }
        if (phase == Phase.DISTRESS) {
            emergency(age);
        }
        return false;
    }

    /** 第一次超时，第二次错报，第三次不开火，第四次只打七点 */
    private void entered(Phase phase) {
        if (boss.getHealth() != expected) {
            throw new IllegalStateException("报台自动扣血或错误重置 " + expected + " / " + boss.getHealth());
        }
        if (phase == Phase.SLEEP && elapsed > 10) {
            throw new IllegalStateException("场内战斗意外停止");
        }
        if (phase == Phase.CALL) {
            calls = calls + 1;
        }
        if (phase == Phase.OPEN) {
            openings = openings + 1;
            if (calls != openings + 2 || boss.completedRounds() != layers) {
                throw new IllegalStateException("询问与应答错位 " + calls + " / " + openings);
            }
            if (calls == 5 && boss.remainingDamage() != Listener.ROUND_DAMAGE - PARTIAL_DAMAGE) {
                throw new IllegalStateException("重试时没有保留本轮剩余伤害");
            }
            approach();
        }
        if (phase == Phase.DISTRESS) {
            if (layers != Listener.ROUNDS || !boss.exposed() || boss.question() != StationSignal.SOS
                    || boss.getMaxHealth() != Listener.SOS_HEALTH || boss.getHealth() != Listener.SOS_HEALTH) {
                throw new IllegalStateException("SOS 转场异常 " + layers + " " + boss.getHealth());
            }
            System.out.println("PORT DISTRESS " + layers + " rounds " + calls + " calls " + boss.getHealth());
        }
        if (phase == Phase.REPLY && (sent == 0 || elapsed - sent < StationSignal.FRAME)) {
            throw new IllegalStateException("收到不完整的回执");
        }
        if (phase == Phase.RESCUED) {
            if (!RESCUE || !boss.isAlive() || !boss.binding().session().rescued()) {
                throw new IllegalStateException("救援状态没有登记");
            }
            finishing = 1;
        }
        if (phase == Phase.CALL || phase == Phase.OPEN) {
            System.out.println("PORT SIGNAL " + phase + " " + boss.question() + " health=" + boss.getHealth());
        }
        previous = phase;
    }

    /** 超时、错报和合甲后不能被近战或魔法打穿 */
    private void closed() {
        var attack = player.damageSources().playerAttack(player);
        if (boss.hurt(attack, 500) || boss.hurt(player.damageSources().magic(), 500) || boss.getHealth() != expected) {
            throw new IllegalStateException("闭甲阶段可以扣血");
        }
    }

    /** 到达相应报台后按实际蓝钮，信号由场内接线传给守卫 */
    private void answer(boolean wrong) {
        StationSignal signal = boss.question();
        if (wrong) {
            if (signal == StationSignal.D) {
                signal = StationSignal.R;
            } else {
                signal = StationSignal.D;
            }
        }
        int column = StationLayout.column(signal);
        int inner = column - Integer.signum(column);
        if (column == 0) {
            inner = 1;
        }
        stand(deck.upper(inner, StationLayout.buttonRow(signal) + 1));
        var button = deck.button(signal);
        var hit = new BlockHitResult(Vec3.atCenterOf(button), Direction.UP, button, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        if (!deck.pressed(level, signal)) {
            throw new IllegalStateException("报台按钮无法使用 " + button);
        }
    }

    /** 抵达当前站点的近战位置，保留正常视线与距离检查 */
    private void approach() {
        int east = deck.east(boss.blockPosition());
        int row = deck.forward(boss.blockPosition());
        if (boss.question() == StationSignal.R) {
            stand(deck.upper(0, StationLayout.CENTER_EDGE));
        } else {
            stand(deck.upper(Integer.signum(east) * StationLayout.BALCONY, row));
        }
    }

    /** 通过服务器正常传送玩家，保留碰撞箱并朝向核心 */
    private void stand(BlockPos block) {
        Vec3 point = Vec3.atBottomCenterOf(block);
        Vec3 toward = boss.position().subtract(point);
        float yaw = (float) Math.toDegrees(Math.atan2(-toward.x, toward.z));
        player.teleportTo(level, point.x, point.y, point.z, yaw, 18);
    }

    /** 每轮给出超额近战伤害，检查伤害上限和最后一轮的溢出处理 */
    private void strike() {
        if (!boss.exposed() || boss.hurt(player.damageSources().magic(), 999)) {
            throw new IllegalStateException("开甲伤害类型异常");
        }
        float amount = 999;
        float loss = boss.remainingDamage();
        if (calls == 4) {
            amount = PARTIAL_DAMAGE;
            loss = PARTIAL_DAMAGE;
        } else {
            layers = layers + 1;
        }
        if (!boss.hurt(player.damageSources().playerAttack(player), amount)) {
            throw new IllegalStateException("合法近战未命中 " + player.position() + " " + boss.position());
        }
        expected = expected - loss;
        if (boss.getHealth() != expected || boss.completedRounds() != layers) {
            throw new IllegalStateException("伤害上限或轮次不符 " + boss.getHealth() + " " + layers);
        }
    }

    /** SOS 期间用超过一轮额度的魔法攻击，再结算正常击败路线 */
    private void emergency(int age) {
        if (age == 45) {
            float before = boss.getHealth();
            if (!boss.hurt(player.damageSources().magic(), 32) || before - boss.getHealth() <= Listener.ROUND_DAMAGE) {
                throw new IllegalStateException("SOS 仍有限伤或攻击类型限制");
            }
        }
        if (RESCUE) {
            expected = boss.getHealth();
            if (age == 90) {
                loadTape();
            }
            if (age == 280) {
                reply();
            }
        } else if (age == 95) {
            boss.hurt(player.damageSources().playerAttack(player), 500);
            if (boss.isAlive()) {
                throw new IllegalStateException("SOS 不能正常击败");
            }
            finishing = 1;
        }
    }

    /** 取出名册中真实生成的纸带，先原样播放一次，确认旧版的物品数据也能读出 A */
    private void loadTape() {
        stand(deck.at(1, StationLayout.OFFICE_ROW + 1));
        var chest = (ChestBlockEntity) level.getBlockEntity(deck.at(2, StationLayout.OFFICE_ROW));
        var reader = (ReaderEntity) level.getBlockEntity(deck.at(-2, StationLayout.OFFICE_ROW));
        for (int slot = 0; slot < chest.getContainerSize(); slot = slot + 1) {
            var tape = chest.getItem(slot);
            if (!tape.is(ReaderModule.STRIP)) {
                continue;
            }
            if (TapeCode.read(tape) != BLANK_LAST_HOLE) {
                throw new IllegalStateException("原始纸带孔位错误");
            }
            reader.setItem(0, chest.removeItem(slot, 1));
            reader.press(ReaderMenu.PLAY, player);
            System.out.println("PORT RECEIPT A");
            return;
        }
        throw new IllegalStateException("值班室未生成纸带");
    }

    /** 只补最后一个孔，由读带机和场内真实线路传出 R */
    private void reply() {
        stand(deck.at(-1, StationLayout.OFFICE_ROW + 1));
        var reader = (ReaderEntity) level.getBlockEntity(deck.at(-2, StationLayout.OFFICE_ROW));
        reader.press(ReaderMenu.RESET, player);
        if (!reader.press(TapeCode.LENGTH - 1, player) || TapeCode.read(reader.getItem(0)) != StationSignal.R.pattern()) {
            throw new IllegalStateException("补孔后不能发出 R");
        }
        sent = elapsed;
        reader.press(ReaderMenu.PLAY, player);
        System.out.println("PORT RECEIPT R");
    }

    /** 击败和接回两条路线都必须拿到同一个紫色进度 */
    private void reward() {
        var id = ResourceLocation.tryParse("sapphirelogic:listener");
        var goal = level.getServer().getAdvancements().get(id);
        if (goal == null || !player.getAdvancements().getOrStartProgress(goal).isDone()) {
            throw new IllegalStateException("没有取得报务员进度");
        }
        String counts = " rounds=" + layers + " calls=" + calls + " ticks=" + elapsed;
        System.out.println("PORT BATTLE OK rescue=" + RESCUE + counts);
    }
}
