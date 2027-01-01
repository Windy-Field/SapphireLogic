package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/** 裸装生存玩家分别测试原地承伤、锁定后躲避、进值班室和移动后承伤 */
final class ListenerBlastTrial implements TrialPlan {
    private final FieldVisit visit;
    private TestDeck platform;
    private volatile int frame;

    /** 使用新测试存档，改动只留在该次测试的站台副本中 */
    ListenerBlastTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
    }

    /** 记录弹体飞行、命中和玩家离开预警圈的画面 */
    @Override
    public int photo(int tick, int previous) {
        if (frame > previous) {
            return frame;
        }
        return 0;
    }

    /** 完整测试以服务器实际结算为准，不依赖画面帧率 */
    @Override
    public boolean advance(int tick) {
        if (tick == 14) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("gamerule minecraft:natural_health_regeneration false");
            visit.command("time of sapphirelogic:resonance set 3500");
            SiteSearch sites = new SiteSearch(visit.level, "last_station");
            platform = new TestDeck(visit, sites, sites.find(0, 0));
        }
        if (tick >= 100) {
            platform.inspect(tick);
            if (platform.done) {
                return visit.report();
            }
        }
        if (tick > 1100) {
            throw new IllegalStateException("爆炸试验没有完成");
        }
        return false;
    }

    /** 在第一处锁定点旁边放置易碎方块、真实容器和未点燃的 TNT */
    private final class TestDeck extends Expedition {
        private final Map<BlockPos, BlockState> sample = new HashMap<>();
        private final StationLayout deck;
        private final VolleyCheck volley;
        private final int lock = ListenerVolley.trackingTicks(ListenerVolley.FLIGHT);
        private final ServerPlayer player;
        private Listener boss;
        private BlockPos box;
        private int count;
        private long launch = -1;
        private float health;
        private boolean waiting;
        private boolean done;

        /** 使用原生结构的实际旋转方向，确保测试物都在保护范围内 */
        TestDeck(FieldVisit visit, SiteSearch search, ChunkPos chunk) {
            super(visit, search, chunk, 3);
            player = visit.player;
            deck = new StationLayout(origin, turn);
            volley = new VolleyCheck(visit);
            view(0, 0, 6, 0, 4, 0);
        }

        /** 按自然发射时机采样，每一刻都核实服务器发给玩家的落点 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                prepare();
                return;
            }
            if (boss.shots.count() > 0) {
                if (launch != boss.shots.start()) {
                    begin();
                }
                long age = visit.level.getGameTime() - launch;
                volley.inspect(boss);
                moveTarget(age);
                if (age == ListenerVolley.FLIGHT - 1) {
                    health = player.getHealth();
                }
                if (age == 6 || age == lock + 2 || age == 20 || age == ListenerVolley.FLIGHT - 4) {
                    frame = tick;
                }
            } else if (waiting) {
                checkImpact(tick);
            }
        }

        /** 在追踪期内横移，再恰好在锁定边界转身，检查两枚弹和其他弹是否各守其位 */
        private void moveTarget(long age) {
            if (age == 1 && count == 2) {
                view(2, 0, 4, 0, 2, 0);
            }
            if (age == 1 && count == 3) {
                view(0, 0, StationLayout.OFFICE_ROW, 0, 4, 0);
            }
            if (age == 1 && count == 4) {
                view(5, 0, 1, 0, 2, 0);
            }
            if (count == 3 && age == 4) {
                visit.expect(!boss.shots.tracking(0), "进入值班室仍被追踪");
                view(3, 0, 3, 0, 2, 0);
            }
            if (count == 3 && age == 7) {
                visit.expect(!boss.shots.tracking(0), "离开值班室又被同一组追踪");
                view(0, 0, StationLayout.OFFICE_ROW, 0, 4, 0);
            }
            if (age == lock - 1 && (count == 2 || count == 4)) {
                visit.expect(boss.shots.tracking(0), "过早停止追踪");
                visit.expect(boss.shots.target(0).equals(player.blockPosition()), "追踪弹没有瞄准移动后的玩家");
                visit.expect(volley.moved(boss, 0), "第一枚追踪弹没有移动");
                visit.expect(volley.moved(boss, 1), "第二枚追踪弹没有移动");
                System.out.println("LISTENER track " + count + " age=" + age + " first=" + boss.shots.target(0)
                        + " second=" + boss.shots.target(1) + " fixed=" + (boss.shots.count() - 2));
                if (count == 2) {
                    // 下一次服务器更新就是锁定时刻，不能把已经逃离的玩家拉回预警区
                    view(-13, 0, 7, 0, 1, 0);
                }
            }
            if (age == lock && count == 2) {
                visit.expect(boss.shots.target(0).equals(deck.at(2, 4)), "锁定边界仍修正了落点");
            }
        }

        /** 无装备、无抗性，杜绝护甲与难度造成的测量差异 */
        private void prepare() {
            var residents = visit.level.getEntitiesOfClass(Listener.class, room());
            if (residents.size() != 1 || !residents.getFirst().binding().official()) {
                return;
            }
            boss = residents.getFirst();
            visit.command("gamemode survival");
            player.getInventory().clearContent();
            player.removeAllEffects();
            player.setHealth(20);
            view(0, 0, 6, 0, 4, 0);
            place(1, 6, Blocks.GLASS);
            place(-1, 6, Blocks.TNT);
            place(0, 7, Blocks.CHEST);
            box = deck.at(0, 7);
            var container = (ChestBlockEntity) visit.level.getBlockEntity(box);
            container.setItem(0, new ItemStack(Items.PAPER, 11));
        }

        /** 更新测试存档，记住放置完成后的真实方块状态 */
        private void place(int east, int south, Block block) {
            BlockPos pos = deck.at(east, south);
            visit.level.setBlockAndUpdate(pos, block.defaultBlockState());
            sample.put(pos, visit.level.getBlockState(pos));
        }

        /** 比较发射与上一轮之间的游戏刻数 */
        private void begin() {
            if (launch >= 0) {
                long interval = boss.shots.start() - launch;
                visit.expect(interval >= 120 && interval <= 160, "间隔错误 " + interval);
            }
            count = count + 1;
            launch = boss.shots.start();
            waiting = true;
            visit.expect(boss.shots.tracking(0) && boss.shots.tracking(1), "起飞时没有两枚追踪弹");
            if (count == 1) {
                visit.expect(boss.shots.target(0).equals(player.blockPosition()), "首发没有锁定玩家原位");
            }
            visit.expect(boss.shots.count() >= 2 && boss.shots.count() <= 3, "前期齐射数量异常");
            System.out.println("LISTENER launch " + count + " at=" + launch + " from=" + boss.shots.origin()
                    + " target=" + boss.shots.target(0) + " count=" + boss.shots.count());
        }

        /** 核实伤害、时间、箱内物品、可燃物和装饰方块，任一项改变都报告错误 */
        private void checkImpact(int tick) {
            waiting = false;
            long elapsed = visit.level.getGameTime() - launch;
            float loss = health - player.getHealth();
            float expected = 0;
            if (count == 1 || count == 4) {
                expected = ListenerVolley.FIRST_DAMAGE;
            }
            visit.expect(elapsed == ListenerVolley.FLIGHT, "落地时间异常 " + elapsed);
            visit.expect(loss == expected, "齐射预期伤害 " + expected + " 实际 " + loss);
            for (BlockPos pos : sample.keySet()) {
                visit.expect(visit.level.getBlockState(pos) == sample.get(pos), "爆炸改变了方块 " + pos);
                visit.expect(visit.level.isEmptyBlock(pos.above()), "爆心上方出现火焰");
            }
            var chest = (ChestBlockEntity) visit.level.getBlockEntity(box);
            visit.expect(chest.getItem(0).getCount() == 11, "容器物品变化");
            visit.expect(visit.level.getEntitiesOfClass(PrimedTnt.class, room()).isEmpty(), "引爆了场内 TNT");
            System.out.println("LISTENER impact " + count + " elapsed=" + elapsed + " loss=" + loss);
            frame = tick;
            if (count == 4) {
                done = true;
            } else {
                player.setHealth(20);
                view(0, 0, 6, 0, 4, 0);
            }
        }
    }
}
