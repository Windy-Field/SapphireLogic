package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.content.machine.ReaderEntity;
import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.content.machine.ReaderMenu;
import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.combat.ListenerVolley;
import dev.sapphirelogic.resonance.tools.combat.StationLayout;
import dev.sapphirelogic.resonance.tools.combat.StationSignal;
import dev.sapphirelogic.tools.machine.TapeCode;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 在自然生成的末班站实测十八轮，未应答、答错和未出手的窗口都不能推进 */
final class ListenerTrial implements TrialPlan {
    private static final int LIMIT = 11000;
    private final FieldVisit visit;
    private final boolean rescue;
    private final boolean quick;
    private final boolean recording = Boolean.getBoolean("court.film");
    private volatile int clip;
    private Vec3 lensPosition;
    private Vec3 lensFocus;
    private boolean filmingEyes;
    private final MinecraftServer server;
    private Platform station;
    private volatile int shot;

    /** 通过测试名选择回信或击破，不修改实际首领的回合和时限 */
    ListenerTrial(MinecraftServer server, String plan) {
        this.server = server;
        visit = new FieldVisit(server, false);
        rescue = plan.contains("Rescue");
        quick = plan.contains("Sprint");
        EditionTrial.check(visit);
    }

    /** 摄影请求只在第一次遇到对应动作时提交 */
    @Override
    public int photo(int tick, int previous) {
        if (recording) {
            var options = Minecraft.getInstance().options;
            CameraType camera = CameraType.FIRST_PERSON;
            if (clip == 7) {
                camera = CameraType.THIRD_PERSON_BACK;
            }
            eyesCamera(Minecraft.getInstance());
            if (options.getCameraType() != camera) {
                options.setCameraType(camera);
            }
        }
        if (shot > previous) {
            return shot;
        }
        return 0;
    }

    /** 客户端相机位于玩家和机器之间，爆破烟尘留在身后，便于连续核对九个点划 */
    private void eyesCamera(Minecraft game) {
        if (clip == 6 && !filmingEyes) {
            Vec3 offset = lensFocus.subtract(lensPosition);
            float yaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
            float pitch = (float) Math.toDegrees(Math.atan2(-offset.y, offset.horizontalDistance()));
            ArmorStand lens = new ArmorStand(game.level, lensPosition.x, lensPosition.y, lensPosition.z);
            lens.snapTo(lensPosition.add(0, -lens.getEyeHeight(), 0), yaw, pitch);
            lens.setYHeadRot(yaw);
            lens.yHeadRotO = yaw;
            lens.setOldPosAndRot();
            game.setCameraEntity(lens);
            filmingEyes = true;
        }
        if (filmingEyes && clip != 6) {
            game.setCameraEntity(game.player);
            filmingEyes = false;
        }
    }

    /** 只记录已经按标准流程进入的第二阶段 */
    @Override
    public int film(int tick) {
        return clip;
    }

    /** 先定位再等实体加入，避免把地形生成时间算进问答计时 */
    @Override
    public boolean advance(int tick) {
        if (tick == 16) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("time of sapphirelogic:resonance set 2000");
            var search = new SiteSearch(visit.level, "last_station");
            ChunkPos start = search.find(0, 0);
            station = new Platform(visit, search, start);
            station.view(30, 31, 40, 0, 10, 0);
        }
        if (tick == 70) {
            shot = tick;
        }
        if (tick == 94) {
            station.view(0, 0, 9, 0, 4, 0);
        }
        if (tick > 120) {
            station.inspect(tick);
            if (station.finished) {
                return visit.report();
            }
        }
        if (tick > LIMIT) {
            throw new IllegalStateException("末班站试验超时");
        }
        return false;
    }

    /** 按实际结构的旋转方向操作按钮，保留逐刻波形和齐射记录 */
    private final class Platform extends Expedition {
        private final ServerLevel level;
        private final ServerPlayer player;
        private final StationLayout layout;
        private final VolleyCheck volley;
        private final Map<BlockPos, Block> surroundings = new HashMap<>();
        private Listener boss;
        private Phase previous;
        private int attempts;
        private int opened;
        private int successful;
        private int dodges;
        private int askedAt;
        private int retreatAt;
        private int openedAt;
        private int distressAt;
        private int repliedAt;
        private int distressCalls;
        private long firstEmergencyShot = -1;
        private int dots;
        private int dashes;
        private int distressShots;
        private int symbol;
        private StationSignal sequence = StationSignal.SILENT;
        private long lastLaunch = -1;
        private int shots;
        private int early;
        private int late;
        private boolean finished;
        private int completedAt;
        private final StringBuilder waveform = new StringBuilder();
        private StationSignal transmitting;
        private BlockPos barrier;
        private boolean detour;

        /** 模板中守卫的脚在地基上方三格 */
        Platform(FieldVisit visit, SiteSearch search, ChunkPos chunk) {
            super(visit, search, chunk, 3);
            level = visit.level;
            player = visit.player;
            layout = new StationLayout(origin, turn);
            volley = new VolleyCheck(visit);
        }

        /** 每一刻读取场地真实状态，不直接写入首领生命和动作 */
        @Override
        void inspect(int tick) {
            if (boss == null) {
                locate(tick);
                return;
            }
            if (tick > 180 && boss.phase() == Phase.SLEEP) {
                throw new IllegalStateException("试验玩家离开了交战范围 " + player.position());
            }
            if (boss.phase() == Phase.DISTRESS && previous != Phase.DISTRESS) {
                enter(tick);
            }
            checkShells(tick);
            if (transmitting != null) {
                recordSignal();
            }
            if (previous != boss.phase()) {
                enter(tick);
            }
            int age = boss.poseTicks();
            if (previous == Phase.CALL && age == 22) {
                if (attempts == 1) {
                    shot = tick;
                } else {
                    answer(attempts == 2);
                }
            }
            if (previous == Phase.OPEN) {
                attack(tick, age);
            }
            if (previous == Phase.DODGE && age == 17) {
                checkClosed();
                if (dodges == 1) {
                    int left = -StationLayout.DESK;
                    view(left + 1, StationLayout.RISE, 3, left, StationLayout.RISE, 2);
                    press(layout.button(StationSignal.D));
                }
            }
            if (previous == Phase.DISTRESS) {
                emergency(tick, age);
            }
            if (previous == Phase.APPROACH) {
                if (age == 10) {
                    checkClosed();
                }
                if (attempts >= 5 && !detour && boss.question() != StationSignal.R) {
                    obstruction(age);
                }
            }
            if (completedAt > 0 && tick - completedAt > 212) {
                finishTrial();
            }
        }

        /** 先让机器选择直路，再加一根临时测试柱，要求整副机身都能绕到柱子另一侧 */
        private void obstruction(int age) {
            if (age == 2) {
                int side = Integer.signum(StationLayout.column(boss.question()));
                barrier = layout.at(5 * side, StationLayout.BERTH_ROW);
                for (int rise = 0; rise < 3; rise = rise + 1) {
                    visit.expect(level.isEmptyBlock(barrier.above(rise)), "测试柱覆盖了原有设备");
                    level.setBlockAndUpdate(barrier.above(rise), Blocks.STONE.defaultBlockState());
                }
            }
            if (barrier != null) {
                int row = layout.forward(boss.blockPosition());
                if (Math.abs(row - StationLayout.BERTH_ROW) >= 4) {
                    detour = true;
                }
                visit.expect(level.getBlockState(barrier).is(Blocks.STONE), "机器破坏了挡路的立柱");
            }
        }

        /** 找到唯一登记的守卫，使用紫水晶碎片唤醒 */
        private void locate(int tick) {
            List<Listener> residents = level.getEntitiesOfClass(Listener.class, room());
            if (residents.isEmpty() || !residents.getFirst().binding().official()) {
                if (tick > 520) {
                    throw new IllegalStateException("未找到正式报务员 " + residents.size() + " " + origin);
                }
                return;
            }
            visit.expect(residents.size() == 1, "一个场地出现多名报务员");
            boss = residents.getFirst();
            visit.expect(boss.blockPosition().equals(origin), "守卫出生点错误");
            visit.expect(boss.getHealth() == Listener.HEALTH, "初始生命错误 " + boss.getHealth());
            visit.command("gamemode creative");
            visit.checkProgress("listener", false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
            player.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            checkClosed();
        }

        /** 统计分支和上限。第一次超时、第二次错报、第三次开甲但不攻击 */
        private void enter(int tick) {
            Phase current = boss.phase();
            if (previous == Phase.DODGE) {
                visit.expect(tick - retreatAt == Listener.DODGE_TICKS, "躲避期提前结束");
            }
            if (current == Phase.CALL) {
                symbol = 0;
                sequence = boss.question();
                visit.expect(StationSignal.CALLS.contains(sequence), "没有选定报台");
                attempts = attempts + 1;
                askedAt = tick;
                visit.expect(boss.completedRounds() == successful, "非攻击推进了回合");
                if (attempts > Listener.ROUNDS + 4) {
                    throw new IllegalStateException("回合停在 " + successful);
                }
            }
            if (current == Phase.DODGE) {
                retreatAt = tick - boss.poseTicks();
                dodges = dodges + 1;
                visit.expect(boss.question() == StationSignal.SILENT, "锁甲期间仍在发问");
                visit.expect(previous != Phase.DISTRESS, "自动求救不应退回躲避阶段");
                if (attempts == 1) {
                    visit.expect(tick - askedAt == Listener.CALL_TICKS, "答题截止时间有误");
                }
                if (previous == Phase.RECEIVE && attempts > 2) {
                    throw new IllegalStateException("报台实际波形不匹配 " + waveform);
                }
                if (previous == Phase.APPROACH) {
                    throw new IllegalStateException("机体未能到达报台 " + boss.position());
                }
                if (attempts == 4) {
                    visit.expect(boss.completedRounds() == 0, "七点伤害提前完成第一轮");
                    visit.expect(boss.remainingDamage() == 8, "漏打的八点没有保留");
                }
                if (attempts == 3) {
                    int window = Listener.OPENING + Listener.OPEN_TICKS;
                    visit.expect(tick - openedAt == window, "暴露时长有误");
                    visit.expect(boss.getHealth() == Listener.HEALTH, "选对但没有近战也扣血");
                    if (quick) {
                        server.tickRateManager().requestGameToSprint(5400);
                    }
                }
            }
            if (current == Phase.OPEN) {
                if (barrier != null) {
                    visit.expect(detour, "没有绕过临时障碍");
                    System.out.println("LISTENER detour=" + detour + " barrier=" + barrier);
                    for (int rise = 0; rise < 3; rise = rise + 1) {
                        level.removeBlock(barrier.above(rise), false);
                    }
                    barrier = null;
                }
                openedAt = tick;
                opened = opened + 1;
                visit.expect(boss.completedRounds() == successful, "站台回电主动造成了伤害");
                float budget = Listener.ROUND_DAMAGE;
                if (attempts == 5) {
                    budget = 8;
                }
                visit.expect(boss.remainingDamage() == budget, "开甲时本轮额度异常 " + boss.remainingDamage());
                if (attempts <= 2) {
                    throw new IllegalStateException("超时或错误呼号开甲");
                }
            }
            if (current == Phase.DISTRESS) {
                visit.expect(successful == Listener.ROUNDS, "未完成十八轮就进入求救");
                distressAt = tick - boss.poseTicks();
                distressCalls = distressCalls + 1;
                sequence = StationSignal.SOS;
                symbol = 0;
                visit.expect(boss.getHealth() == 120 && boss.getMaxHealth() == 120, "求救开始并非满血 120");
                visit.expect(boss.exposed() && boss.healthSegments() == 1, "第二阶段没有自动解除锁甲");
                if (recording) {
                    visit.command("tick rate 7");
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 440, 0, false, false));
                }
                emergencyCamera();
                clip = 6;
                shot = tick;
            }
            if (current == Phase.REPLY) {
                visit.expect(tick - repliedAt >= StationSignal.FRAME, "把前一张纸带的尾部拼进了回执");
                System.out.println("LISTENER receipt ticks=" + (tick - repliedAt));
            }
            if (current == Phase.RESCUED || current == Phase.DEFEAT) {
                completedAt = tick;
                shot = tick;
            }
            previous = current;
            System.out.println("LISTENER phase=" + current + " tick=" + tick + " hp=" + boss.getHealth()
                    + " ask=" + boss.question() + " pos=" + boss.position());
        }

        /** 测试玩家亲自操作同号或异号的物理按钮 */
        private void answer(boolean wrong) {
            StationSignal signal = boss.question();
            if (wrong) {
                if (signal == StationSignal.D) {
                    signal = StationSignal.R;
                } else {
                    signal = StationSignal.D;
                }
            }
            transmitting = signal;
            waveform.setLength(0);
            int east = StationLayout.column(signal);
            int inner = east - Integer.signum(east);
            if (east == 0) {
                inner = 1;
            }
            int row = StationLayout.buttonRow(signal);
            view(inner, StationLayout.RISE, row + 1, east, StationLayout.RISE, row);
            press(layout.button(signal));
        }

        /** 使用服务器实际的方块交互入口，额外经过场地保护校验 */
        private void press(BlockPos point) {
            ItemStack empty = ItemStack.EMPTY;
            player.setItemInHand(InteractionHand.MAIN_HAND, empty);
            var hit = new BlockHitResult(Vec3.atCenterOf(point), Direction.UP, point, false);
            player.gameMode.useItemOn(player, level, empty, InteractionHand.MAIN_HAND, hit);
            boolean pressed = level.getBlockState(point).getValue(BlockStateProperties.POWERED);
            visit.expect(pressed, "蓝钮没有被按下 " + point);
        }

        /** 按实际输出线的电平逐刻记录信号，不读取八格样板 */
        private void recordSignal() {
            if (layout.powered(level, transmitting)) {
                waveform.append('1');
            } else {
                waveform.append('0');
            }
            if (waveform.length() == StationWave.RECORD) {
                StationWave.verify(visit, transmitting, waveform.toString());
                System.out.println("LISTENER waveform " + transmitting + " " + waveform);
                transmitting = null;
            }
        }

        /** 锁甲时逐类尝试近战、魔法、爆炸和绕过普通无敌的伤害 */
        private void checkClosed() {
            float before = boss.getHealth();
            boss.setHealth(0);
            visit.expect(!boss.hurtServer(level, player.damageSources().playerAttack(player), 500), "闭甲时近战命中");
            visit.expect(!boss.hurtServer(level, player.damageSources().magic(), 500), "魔法绕过锁甲");
            visit.expect(!boss.hurtServer(level, player.damageSources().explosion(player, player), 500), "爆炸绕过锁甲");
            visit.expect(!boss.hurtServer(level, player.damageSources().genericKill(), 500), "通用伤害绕过锁甲");
            visit.expect(before == boss.getHealth(), "闭甲期间生命发生变化");
        }

        /** 依次试不出手、七点轻击、超额重击，最后用原版下界合金剑两次近战打满每一轮 */
        private void attack(int tick, int age) {
            if (age == 1) {
                checkClosed();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
                int east = layout.east(boss.blockPosition());
                int row = layout.forward(boss.blockPosition());
                if (boss.question() == StationSignal.R) {
                    view(0, StationLayout.RISE, StationLayout.CENTER_EDGE, east, 5, row);
                } else if (opened == 1) {
                    int ledge = Integer.signum(east) * (StationLayout.BALCONY + 1);
                    view(ledge, StationLayout.RISE, -2, east, 5, row);
                } else {
                    int edge = Integer.signum(east) * StationLayout.BALCONY;
                    view(edge, StationLayout.RISE, row, east, 4, row);
                }
            }
            if (age == 20 && opened == 1) {
                shot = tick;
            }
            if (opened == 1 || age != 28 && age != 48) {
                return;
            }
            float before = boss.getHealth();
            float remaining = boss.remainingDamage();
            var melee = player.damageSources().playerAttack(player);
            visit.expect(!boss.hurtServer(level, player.damageSources().magic(), 999), "开甲期间魔法破甲");
            if (attempts == 4) {
                if (age == 28) {
                    boss.hurtServer(level, melee, 7);
                    visit.expect(before - boss.getHealth() == 7, "轻击伤害被补满");
                }
                return;
            }
            if (successful == 0) {
                boss.hurtServer(level, melee, 999);
                visit.expect(before - boss.getHealth() == 8, "跨窗口累计超过十五点");
            } else if (successful == Listener.ROUNDS - 1) {
                boss.hurtServer(level, melee, 999);
                visit.expect(boss.getHealth() == 120 && boss.phase() == Phase.DISTRESS, "溢出伤害进入求救阶段");
            } else {
                player.attack(boss);
            }
            float loss = before - boss.getHealth();
            if (loss <= 0) {
                throw new IllegalStateException("有效近战未打中 " + player.position() + " " + boss.position());
            }
            visit.expect(loss <= remaining, "超过本轮剩余伤害上限");
            if (loss < remaining) {
                visit.expect(age == 28 && boss.exposed(), "轻击后过早合甲");
                return;
            }
            successful = successful + 1;
            if (successful < Listener.ROUNDS) {
                visit.expect(!boss.hurtServer(level, melee, 999), "同一轮重复扣血");
            }
        }

        /** 机位留在较远的高台，前后眼窗都能看清楚 */
        private void emergencyCamera() {
            int east = layout.east(boss.blockPosition());
            int row = layout.forward(boss.blockPosition());
            lensFocus = Vec3.atCenterOf(at(east, 4, row));
            if (east == 0) {
                lensPosition = Vec3.atCenterOf(at(0, 7, -12));
                view(0, 7, -16, 0, 5, row);
            } else {
                int side = Integer.signum(east);
                lensPosition = Vec3.atCenterOf(at(side * 20, 7, row));
                view(side * 25, 7, row, east, 5, row);
            }
        }

        /** 保持求救超过旧时限，测试正常伤害、过量伤害和独立的救援回执 */
        private void emergency(int tick, int age) {
            visit.expect(boss.exposed() && boss.question() == StationSignal.SOS, "求救时核心关闭");
            if (age == 1 || age == 3 || age == 9 || age == 39 || age == 75 || age == 180 || age == 183) {
                shot = tick;
            }
            if (age == 196 && recording) {
                clip = 0;
                view(8, 8, 7, 0, 4, -1);
            }
            if (age == 212 && recording) {
                clip = 7;
            }
            if (age == 316 && recording) {
                clip = 0;
                player.removeEffect(MobEffects.INVISIBILITY);
                visit.command("tick rate 20");
            }
            if (age == 218) {
                var arrow = new Arrow(level, player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
                damage(player.damageSources().arrow(arrow, player), 23);
            }
            if (age == 240) {
                damage(player.damageSources().magic(), 19);
            }
            if (age == 262) {
                damage(player.damageSources().explosion(player, player), 17);
            }
            if (age == 288) {
                damage(player.damageSources().playerAttack(player), 25);
            }
            if (age == 318) {
                view(1, StationLayout.RISE, -11, 0, StationLayout.RISE, -12);
                press(layout.button(StationSignal.R));
            }
            if (age == 435) {
                visit.expect(!boss.binding().session().rescued(), "中站按钮冒充了值班室回信");
                if (rescue) {
                    loadTape();
                }
            }
            if (age == 644) {
                visit.expect(tick - distressAt > 600, "求救意外重启");
                visit.expect(boss.getHealth() == 36, "求救阶段额外损失生命");
                if (rescue) {
                    repliedAt = tick;
                    reply();
                } else {
                    boss.hurtServer(level, player.damageSources().magic(), 250);
                    visit.expect(!boss.isAlive(), "求救时仍有伤害上限");
                }
            }
            if (age > 810) {
                throw new IllegalStateException("正确的回执没有接回零号");
            }
        }

        /** 每种伤害分开测试，排除原版短暂无敌时间的影响 */
        private void damage(DamageSource source, float amount) {
            float before = boss.getHealth();
            boolean accepted = boss.hurtServer(level, source, amount);
            float loss = before - boss.getHealth();
            visit.expect(accepted && loss == amount, "求救阶段拒绝或限制 " + source + " 实际 " + loss);
            System.out.println("LISTENER emergency damage=" + loss + " type=" + source);
        }

        /** 从本场真实生成的名册箱中取出 A 纸带，原样播放必须无效 */
        private void loadTape() {
            view(1, 0, StationLayout.OFFICE_ROW + 1, 2, 0, StationLayout.OFFICE_ROW);
            var chest = (ChestBlockEntity) level.getBlockEntity(layout.at(2, StationLayout.OFFICE_ROW));
            var reader = (ReaderEntity) level.getBlockEntity(layout.at(-2, StationLayout.OFFICE_ROW));
            for (int slot = 0; slot < chest.getContainerSize(); slot = slot + 1) {
                var item = chest.getItem(slot);
                if (item.is(ReaderModule.STRIP)) {
                    visit.expect(TapeCode.read(item) == 0b10111100, "名册内的 A 纸带不是四拍长划");
                    reader.setItem(0, chest.removeItem(slot, 1));
                    reader.press(ReaderMenu.PLAY, player);
                    return;
                }
            }
            throw new IllegalStateException("末班站名册缺少 A 纸带");
        }

        /** 停机后只补第八孔，经真实粉线送出短长短 */
        private void reply() {
            view(-1, 0, StationLayout.OFFICE_ROW + 1, -2, 0, StationLayout.OFFICE_ROW);
            var reader = (ReaderEntity) level.getBlockEntity(layout.at(-2, StationLayout.OFFICE_ROW));
            reader.press(ReaderMenu.RESET, player);
            visit.expect(reader.press(7, player), "第八孔不能打孔");
            visit.expect(TapeCode.read(reader.getItem(0)) == StationSignal.R.pattern(), "第八孔未转成 R");
            reader.press(ReaderMenu.PLAY, player);
        }

        /** 每次起飞核对来源、间隔、落点和数量，爆后读取原方块 */
        private void checkShells(int tick) {
            long flightTime = level.getGameTime() - firstEmergencyShot;
            if (firstEmergencyShot >= 0 && (flightTime == 13
                    || flightTime == ListenerVolley.FLIGHT + 2 || flightTime == ListenerVolley.FLIGHT + 5)) {
                shot = tick;
            }
            if (boss.shots.count() == 0) {
                for (BlockPos pos : surroundings.keySet()) {
                    visit.expect(level.getBlockState(pos).getBlock() == surroundings.get(pos), "爆炸改动了 " + pos);
                }
                surroundings.clear();
                return;
            }
            volley.inspect(boss);
            long start = boss.shots.start();
            if (lastLaunch == start) {
                long flight = level.getGameTime() - start;
                if (shots == 1 && (flight == 10 || flight == ListenerVolley.FLIGHT - 8)) {
                    shot = tick;
                }
                return;
            }
            if (lastLaunch > 0) {
                long gap = start - lastLaunch;
                visit.expect(gap >= 120 && gap <= 160, "齐射间隔 " + gap);
            }
            lastLaunch = start;
            shots = shots + 1;
            if (shots == 1) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                view(-10, 8, 7, 0, 4, 3);
            }
            int count = boss.shots.count();
            if (boss.completedRounds() < 9) {
                early = early + 1;
                visit.expect(boss.shots.strength() == 8, "前期威力错误");
                visit.expect(count >= 2 && count <= 3, "前期落点数量 " + count);
            } else {
                late = late + 1;
                visit.expect(boss.shots.strength() == 12, "后期威力错误");
                visit.expect(count >= 3 && count <= 5, "后期落点数量 " + count);
            }
            checkPattern(count);
            Vec3 muzzle = boss.shots.origin();
            visit.expect(muzzle.distanceTo(boss.position().add(0, ListenerVolley.MUZZLE_HEIGHT, 0)) < 0.4, "起飞位置不在机身");
            for (int index = 0; index < count; index = index + 1) {
                BlockPos pos = boss.shots.target(index);
                visit.expect(layout.onDeck(pos), "落点超出站台");
                Vec3 first = ListenerVolley.flight(muzzle, pos, 0);
                visit.expect(first.distanceTo(muzzle) < 0.001, "弹体没有从炮口起飞");
                for (BlockPos point : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 2, 3))) {
                    surroundings.put(point.immutable(), level.getBlockState(point).getBlock());
                }
            }
        }

        /** 短点之间留出空隙，长划的全部爆心必须共线，求救期间循环点划 */
        private void checkPattern(int count) {
            visit.expect(boss.shots.isDash() == sequence.dashAt(symbol), "齐射顺序未跟随呼号");
            symbol = symbol + 1;
            if (sequence == StationSignal.SOS) {
                distressShots = distressShots + 1;
                if (firstEmergencyShot < 0) {
                    firstEmergencyShot = boss.shots.start();
                }
            }
            if (boss.shots.isDash()) {
                dashes = dashes + 1;
                BlockPos first = boss.shots.target(0);
                boolean sameX = true;
                boolean sameZ = true;
                for (int index = 1; index < count; index = index + 1) {
                    BlockPos point = boss.shots.target(index);
                    sameX = sameX && point.getX() == first.getX();
                    sameZ = sameZ && point.getZ() == first.getZ();
                }
                visit.expect(sameX || sameZ, "长划落点没有排成直线");
            } else {
                dots = dots + 1;
                for (int index = 0; index < count; index = index + 1) {
                    for (int other = 0; other < index; other = other + 1) {
                        double distance = boss.shots.target(index).distSqr(boss.shots.target(other));
                        visit.expect(distance >= 36, "短点间距小于直径");
                    }
                }
            }
        }

        /** 两条路线共用同一项挑战，只有救援路线留下原机 */
        private void finishTrial() {
            visit.expect(early > 0 && late > 0, "没有覆盖两档齐射");
            visit.expect(dots > 0 && dashes > 0, "没有覆盖短点和长划两种轰击");
            visit.expect(distressCalls == 1 && distressShots >= 4, "求救阶段没有持续轰击或被重置");
            visit.expect(successful == 18, "普通阶段轮数错误");
            visit.expect(attempts == 22 && detour, "未完整覆盖超时、答错、未出手、伤害不足和障碍绕行");
            visit.expect(boss.shots.count() == 0, "结局仍有在途攻击");
            visit.checkProgress("listener", true);
            visit.expect(boss.isRemoved() != rescue, "结局实体状态错误");
            System.out.println("LISTENER complete rescue=" + rescue + " attempts=" + attempts
                    + " hits=" + successful + " early=" + early + " late=" + late
                    + " dots=" + dots + " dashes=" + dashes + " sos=" + distressShots);
            finished = true;
        }
    }
}
