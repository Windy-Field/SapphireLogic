package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;

/** 第一次只补一个断点开战并带电存档，第二次重新打开副本核对剩余供电时间和轮换 */
final class ForgeTimerTrial implements TrialPlan {
    private static final int EXPECTED_DURATION = 200;
    private final FieldVisit visit;
    private final boolean resume;
    private Floor floor;

    /** 两次检查使用同一座穹顶锻场，原来的试玩世界不被覆盖 */
    ForgeTimerTrial(MinecraftServer server, boolean resume) {
        visit = new FieldVisit(server, false);
        this.resume = resume;
    }

    /** 记录控制柜上方的铜灯，方便与地面实际电平核对 */
    @Override
    public int photo(int tick, int previous) {
        if ((tick == 80 || tick == 220) && previous < tick) {
            return tick;
        }
        return 0;
    }

    /** 仅在测试用的存档副本中让骑士苏醒 */
    @Override
    public boolean advance(int tick) {
        if (tick == 25) {
            var search = new SiteSearch(visit.level, "induction_forge");
            floor = new Floor(visit, search, search.forge(false), resume);
        }
        if (floor != null) {
            floor.inspect(tick);
        }
        if (resume && tick == 245 || !resume && tick == 90) {
            return visit.report();
        }
        return false;
    }

    /** 实际场地会旋转，仍从柜子正面进行全部操作 */
    private static final class Floor extends ForgeFloor {
        private final boolean resume;
        private ForgeMeter meter;
        private CopperKnight knight;

        /** 复用正常战斗中的断点定位、瞄准和按钮检测 */
        Floor(FieldVisit visit, SiteSearch search, ChunkPos position, boolean resume) {
            super(visit, search, position);
            this.resume = resume;
        }

        /** 生存玩家首次开战无需预先揭盖或修好另两路 */
        @Override
        void inspect(int tick) {
            if (tick == 40) {
                knight = visit.level.getEntitiesOfClass(CopperKnight.class, room()).getFirst();
                visit.expect(knight.binding().official(), "读档后丢失骑士归属");
                if (!resume) {
                    visit.expect(knight.phase() == Phase.SLEEP, "修线前已经醒来");
                    view(0, 2, -16, 0, 2, -19);
                    place(gap(0), "sapphire_dust");
                }
                meter = new ForgeMeter(this, 1);
            }
            if (tick == 57) {
                if (resume) {
                    meter.verify(0);
                    meter.ready(true, false, true);
                } else {
                    visit.expect(knight.phase() == Phase.SLEEP, "只放粉没有按按钮就开战了");
                }
                panel(0, true);
            }
            if (tick == 78) {
                meter.verify(0);
                meter.ready(true, false, true);
                visit.expect(knight.phase() != Phase.SLEEP, "单路通电后骑士没有醒来");
                var session = knight.binding().session();
                boolean legacy = bounds.getYSpan() == 28;
                visit.expect(session.cycle.legacyPending() == legacy, "计时板与旧版服务端倒计时混用");
                System.out.println("FORGE TIMER legacy=" + legacy + " scheduled=" + session.cycle.legacyPending());
                visit.command("gamemode creative");
            }
            if (resume) {
                checkExpiry(tick);
            }
        }

        /** 如果读档或再按一次能刷新倒计时，在这里就还能测出电平 */
        private void checkExpiry(int tick) {
            if (tick == EXPECTED_DURATION + 5) {
                meter.verify(ForgeMeter.OFF);
                meter.ready(true, false, true);
                panel(0, true);
            }
            if (tick == 225) {
                meter.verify(ForgeMeter.OFF);
                place(gap(-14), "sapphire_dust");
                panel(-14, true);
                meter = new ForgeMeter(this, 2);
            }
            if (tick == 242) {
                meter.verify(-14);
                meter.ready(false, false, true);
            }
        }
    }
}
