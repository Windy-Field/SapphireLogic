package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/** 两位创造玩家同刻造访固定展区，独立倒计时、落点和返回指令都不能串号 */
final class PartyPreviewTrial implements TrialPlan {
    private static final String[] ENTRIES = {"land", "enter", "computer"};
    private static final String[] TAGS = {"sl_vale_visit", "sl_tide_visit", "sl_cpu_visit"};
    private static final String[] STORES = {"echo_vale", "tide_station", "tide_computer"};
    private static final int TIMEOUT = 380;
    private static final int REJOIN_TICKS = 35;
    private final MinecraftServer server;
    private final FieldVisit visit;
    private final boolean mixedView;
    private TrialPlayer first;
    private TrialPlayer second;
    private int stage;
    private int began;
    private int returning;
    private int disconnected;
    private UUID account;
    private BlockPos waitingAt;

    /** 本机观察者留在主世界，两名访客各自执行入口函数 */
    PartyPreviewTrial(MinecraftServer server, boolean mixedView) {
        this.server = server;
        this.mixedView = mixedView;
        visit = new FieldVisit(server, false);
    }

    /** 只检查各自坐标和命令存储中的建造记录 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 逐次进入回声谷、潮汐站和演算庭，最后只让第一位回主世界 */
    @Override
    public boolean advance(int tick) {
        if (tick == 60) {
            BlockPos start = visit.player.blockPosition();
            first = new TrialPlayer(server.overworld(), "GuestAda", GameType.CREATIVE, start);
            second = new TrialPlayer(server.overworld(), "GuestBo", GameType.CREATIVE, start.east());
            if (mixedView) {
                second.actor.updateOptions(visit.player.clientInformation());
            }
            System.out.println("PARTY view distance " + first.actor.requestedViewDistance()
                    + " / " + second.actor.requestedViewDistance());
            countdown();
            enter(tick);
        }
        if (tick < 60) {
            return false;
        }
        first.receive();
        second.receive();
        if (returning > 0) {
            if (first.actor.level() == server.overworld() || tick > returning + 340) {
                visit.expect(first.actor.level() == server.overworld(), "第一位未返回主世界");
                visit.expect(second.actor.level() == visit.level, "同伴被一起送走");
                first.close();
                second.close();
                return visit.report();
            }
            return false;
        }
        if (disconnected > 0) {
            resume(tick);
            return false;
        }
        if (tick > began + TIMEOUT) {
            throw new IllegalStateException("入口超时 " + ENTRIES[stage]);
        }
        if (tick - began > 35 && !waiting(first) && !waiting(second)) {
            checkArrival();
            if (stage + 1 < ENTRIES.length) {
                stage = stage + 1;
                enter(tick);
            } else {
                disconnect(tick);
            }
        }
        return false;
    }

    /** 假定两人已分别等待十四秒和一秒，检查同一次倒计时只让前者超时 */
    private void countdown() {
        first.actor.addTag(TAGS[0]);
        first.actor.addTag("sl_entry_left_1");
        second.actor.addTag(TAGS[0]);
        second.actor.addTag("sl_entry_left_14");
        run(first, "resonance/arrival/count");
        run(second, "resonance/arrival/count");
        visit.expect(!waiting(first), "等候最久的玩家没有单独离队");
        visit.expect(waiting(second) && second.actor.entityTags().contains("sl_entry_left_13"), "刚到的玩家被误取消");

        // 旧存档里只有入口标签，第一次检查就要给它补齐时间，已有计时的同伴还能正常倒数
        first.actor.addTag(TAGS[0]);
        run(first, "resonance/echo_vale/wait_1");
        visit.expect(first.actor.entityTags().contains("sl_entry_left_14"), "旧入口没有恢复倒计时");
        visit.expect(second.actor.entityTags().contains("sl_entry_left_12"), "同伴的倒计时被重置");
    }

    /** 让最后一个等候者在下一次入口检查前离线，另一位已进场的玩家留在原地 */
    private void disconnect(int tick) {
        run(first, ENTRIES[stage]);
        visit.expect(waiting(first) && !waiting(second), "单独重访改变了同伴状态");
        waitingAt = first.actor.blockPosition();
        account = first.actor.getUUID();
        disconnected = tick;
        first.close();
    }

    /** 重新载入账号后要能走完原来的入口流程，不能要求玩家再发一次命令 */
    private void resume(int tick) {
        int age = tick - disconnected;
        if (age < REJOIN_TICKS) {
            return;
        }
        if (age == REJOIN_TICKS) {
            String event = "sapphirelogic:resonance/" + STORES[stage] + "/wait_1";
            visit.expect(!server.getScheduledEvents().getEventsIds().contains(event), "离线后旧任务仍在运行");
            first = new TrialPlayer(visit.level, "GuestAda", account, GameType.CREATIVE, waitingAt);
            visit.expect(waiting(first), "没有从玩家存档恢复入口标签");
            return;
        }
        if (age > TIMEOUT) {
            throw new IllegalStateException("重连后仍滞留在候场区");
        }
        if (!waiting(first)) {
            checkArrival();
            visit.expect(first.actor.blockPosition().closerThan(second.actor.blockPosition(), 9), "重连后未回到展区");
            System.out.println("PARTY preview resumed after last visitor disconnected");
            returning = tick;
            run(first, "leave");
        }
    }

    /** 每个入口同时接受两次请求 */
    private void enter(int tick) {
        began = tick;
        run(first, ENTRIES[stage]);
        run(second, ENTRIES[stage]);
        visit.expect(waiting(first) && waiting(second), "入口没有同时登记两位玩家 " + stage);
    }

    /** 只查询这个玩家在当前展区的等待标志 */
    private boolean waiting(TrialPlayer player) {
        return player.actor.entityTags().contains(TAGS[stage]);
    }

    /** 确认建造一次后，两名访客都抵达不同的格子 */
    private void checkArrival() {
        var store = Identifier.parse("sapphirelogic:" + STORES[stage]);
        var built = server.getCommandStorage().get(store);
        visit.expect(built.getBooleanOr("ready", false), "场地没有建好 " + stage);
        visit.expect(first.actor.level() == visit.level && second.actor.level() == visit.level, "访客维度不对");
        visit.expect(!first.actor.blockPosition().equals(second.actor.blockPosition()), "同一入口把两人放在了同一格 " + stage);
        System.out.println("PARTY preview " + ENTRIES[stage] + " first=" + first.actor.position()
                + " second=" + second.actor.position());
    }

    /** 指令只指定当前一位访客，沿用服务端函数原有的创造模式检查 */
    private void run(TrialPlayer player, String function) {
        var source = server.createCommandSourceStack().withEntity(player.actor);
        source = source.withLevel(player.actor.level()).withPosition(player.actor.position());
        server.getCommands().performPrefixedCommand(source, "function sapphirelogic:" + function);
    }
}
