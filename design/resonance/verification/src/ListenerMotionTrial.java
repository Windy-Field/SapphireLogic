package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.RescueHook;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 用真实站台拍摄起身、转向、发射、移动、解锁和合甲，演员不修改机器的动作 */
final class ListenerMotionTrial implements TrialPlan {
    private final FieldVisit visit;
    private final boolean recording = Boolean.getBoolean("court.film");
    private Camera camera;
    private volatile int image;
    private int clip;

    /** 只有录制回放时降低测试服时速，照片模式保持正常速度 */
    ListenerMotionTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 服务器选择一张关键帧后，客户端只保存一次 */
    @Override
    public int photo(int tick, int previous) {
        if (image > previous) {
            return image;
        }
        return 0;
    }

    /** 按动作分段，转场时停止记录 */
    @Override
    public int film(int tick) {
        return clip;
    }

    /** 先把站台周围的区块加载完，确认拍摄结束后恢复正常游戏速度 */
    @Override
    public boolean advance(int tick) {
        if (tick == 15) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("time of sapphirelogic:resonance set 2400");
            var search = new SiteSearch(visit.level, "last_station");
            camera = new Camera(visit, search, search.find(0, 0));
        }
        if (tick > 15) {
            camera.inspect(tick);
            if (camera.complete) {
                visit.command("tick rate 20");
                return visit.report();
            }
        }
        if (tick > 950) {
            throw new IllegalStateException("动作没有正常完成");
        }
        return false;
    }

    /** 摄影机的实际位置和朝向跟随建筑旋转，换种子也能检查两边的收报情况 */
    private final class Camera extends Expedition {
        private final StationLayout layout;
        private Listener boss;
        private boolean opened;
        private boolean complete;
        private int side;

        /** 先从中心加载四座塔的远景 */
        Camera(FieldVisit visit, SiteSearch search, ChunkPos start) {
            super(visit, search, start, 3);
            layout = new StationLayout(origin, turn);
            view(0, 28, 21, 0, 10, 0);
        }

        /** 开场等待视野稳定，靠真实的紫水晶碎片唤醒机器 */
        @Override
        void inspect(int tick) {
            if (tick == 92) {
                view(0, 16, 54, 0, 14, 0);
            }
            if (tick == 176) {
                image = tick;
            }
            if (tick == 182) {
                view(0, 0, 11, 0, 4, 0);
            }
            if (tick == 212) {
                if (recording) {
                    visit.command("tick rate 7");
                }
                clip = 1;
            }
            if (tick == 227) {
                activate();
            }
            if (boss == null) {
                return;
            }
            int age = boss.poseTicks();
            if (boss.phase() == Phase.WAKE && age == 25) {
                image = tick;
            }
            if (boss.phase() == Phase.CALL) {
                call(tick, age);
            }
            if (boss.phase() == Phase.RECEIVE && age == 16) {
                if (side == 0) {
                    view(10, 2, 4, 0, 4, -1);
                } else {
                    view(side * 9, 2, -7, side * 6, 4, 2);
                }
            }
            if (boss.phase() == Phase.RECEIVE && age == 56) {
                clip = 3;
            }
            if (boss.phase() == Phase.APPROACH && age % 7 == 3) {
                image = tick;
            }
            if (boss.phase() == Phase.OPEN) {
                open(tick, age);
            }
            if (boss.phase() == Phase.DODGE) {
                if (!opened) {
                    throw new IllegalStateException("发报后没有开甲");
                }
                finish(tick, age);
            }
        }

        /** 创造模式方便选择视角，发报和收报仍经过真实方块 */
        private void activate() {
            boss = visit.level.getEntitiesOfClass(Listener.class, room()).getFirst();
            visit.command("gamemode creative");
            var player = visit.player;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            player.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        /** 先从入口看点划，再从上方记录离开发射口的弹体 */
        private void call(int tick, int age) {
            if (age == 52) {
                image = tick;
            }
            if (age == 61) {
                clip = 0;
                view(11, 7, -6, 0, 3, 0);
            }
            if (age == 73) {
                clip = 2;
            }
            if (age == 80 || age == 120 || age == 153) {
                image = tick;
            }
            if (age == 173) {
                clip = 0;
                int column = StationLayout.column(boss.question());
                side = Integer.signum(column);
                int row = StationLayout.buttonRow(boss.question());
                int inner = column - side;
                if (side == 0) {
                    inner = 1;
                }
                view(inner, StationLayout.RISE, row + 1, column, StationLayout.RISE, row);
            }
            if (age == 182) {
                var point = layout.button(boss.question());
                var hit = new BlockHitResult(Vec3.atCenterOf(point), Direction.UP, point, false);
                var player = visit.player;
                player.gameMode.useItemOn(player, visit.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            }
        }

        /** 开甲过程中只观察，不出手，所有画面都应保持满血 */
        private void open(int tick, int age) {
            opened = true;
            visit.expect(boss.getHealth() == Listener.HEALTH, "选对后机器自行扣血");
            if (age == 3 || age == 7 || age == 13 || age == 28 || age == 50 || age == 94) {
                image = tick;
            }
            if (age == 57) {
                clip = 0;
                if (side == 0) {
                    view(0, 6, -11, 0, 5, -2);
                } else {
                    view(side * 18, StationLayout.RISE, 1, side * 10, StationLayout.RISE, 3);
                }
            }
            if (age == 82) {
                clip = 4;
            }
            if (age == 99) {
                clip = 0;
                if (side == 0) {
                    view(10, 2, 4, 0, 4, 0);
                } else {
                    view(side * 10, 2, -7, side * 7, 4, 2);
                }
            }
        }

        /** 收甲后再拍摄退到中央的完整步态 */
        private void finish(int tick, int age) {
            if (age == 1) {
                clip = 5;
            }
            if (age == 5 || age == 13 || age == 29 || age == 47) {
                image = tick;
            }
            // 退回中央后从站台正面观察两腕，避免侧面的那只钩爪飞出画面
            if (age == 31) {
                clip = 0;
                view(0, 1, 14, 1, 3, 0);
            }
            if (age == RescueHook.AIM - RescueHook.WINDUP - 4) {
                clip = 8;
            }
            if (age == RescueHook.AIM + 8 || age == RescueHook.AIM + 13 || age == RescueHook.STRIKE - 4) {
                image = tick;
            }
            if (age > RescueHook.STRIKE + RescueHook.REEL_TICKS + 6) {
                visit.expect(boss.getHealth() == Listener.HEALTH, "未攻击发生扣血");
                visit.expect(boss.completedRounds() == 0, "未攻击提前推进");
                clip = 0;
                complete = true;
            }
        }
    }
}
