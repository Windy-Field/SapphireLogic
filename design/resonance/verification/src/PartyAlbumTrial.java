package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.Listener;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import dev.sapphirelogic.tools.wire.WireShock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import net.minecraft.world.phys.Vec3;

/** 在三处自然场地拍摄真实队友和守卫，照片同时检查两条连接能否一起看到血条 */
final class PartyAlbumTrial implements TrialPlan {
    private static final int LENGTH = 352;
    private static final int[] SHOTS = {115, 180, 188, 202, 209, 228, 239, 254, 267, 278, 295, 316, 332};
    private static final ArenaKind[] SITES = {ArenaKind.STATION, ArenaKind.CLOCK, ArenaKind.FORGE};
    private final boolean volley;
    private final FieldVisit visit;
    private final PlayerTeam team;
    private Scene scene;
    private volatile int image;

    /** 只在本次测试存档中隐藏拍摄用名字，保留战斗本身的装备与动作 */
    PartyAlbumTrial(MinecraftServer server, boolean volley) {
        this.volley = volley;
        visit = new FieldVisit(server, false);
        team = server.getScoreboard().addPlayerTeam("SapphireTeam");
        team.setNameTagVisibility(Team.Visibility.NEVER);
    }

    /** 一张照片只提交一次 */
    @Override
    public int photo(int tick, int previous) {
        if (image > previous) {
            return image;
        }
        return 0;
    }

    /** 观察者一直处于旁观模式，避免改变守卫的目标 */
    @Override
    public boolean advance(int tick) {
        if (tick == 10) {
            visit.command("gamemode spectator");
            visit.command("difficulty normal");
            visit.command("weather clear");
        }
        if (tick < 20) {
            return false;
        }
        int round = (tick - 20) / LENGTH;
        int time = (tick - 20) % LENGTH;
        if (volley && round > 0) {
            visit.expect(scene.missiles, "画面中没有观测到双人齐射");
            return visit.report();
        }
        if (round >= SITES.length) {
            return visit.report();
        }
        if (time == 0) {
            ArenaKind site = SITES[round];
            var search = new SiteSearch(visit.level, site.structure.getPath());
            ChunkPos start;
            if (site == ArenaKind.FORGE) {
                start = search.forge(false);
            } else {
                start = search.find(0, 0);
            }
            visit.command("time of sapphirelogic:resonance set 2300");
            scene = new Scene(visit, search, start, site);
        }
        scene.inspect(time);
        if (volley) {
            if (scene.captureVolley()) {
                image = tick;
            }
            return false;
        }
        for (int frame : SHOTS) {
            if (frame == time) {
                image = tick;
            }
        }
        return false;
    }

    /** 从守卫原生站位确定地面和镜头高度，换种子也能保持队友分别站在两侧 */
    private final class Scene extends Expedition {
        private final ArenaKind kind;
        private final int height;
        private TrialPlayer left;
        private TrialPlayer right;
        private ArenaGuardian boss;
        private boolean missiles;

        /** 加载主模板后先拍入口和塔顶 */
        Scene(FieldVisit visit, SiteSearch search, ChunkPos pos, ArenaKind kind) {
            super(visit, search, pos, 0);
            this.kind = kind;
            height = kind.floorIndex(bounds.getYSpan());
            view(0, height + 16, 54, 0, height + 14, 0);
        }

        /** 两人靠近守卫时通过正常激活流程开战，既不设定生命值也不直接切动作 */
        @Override
        void inspect(int tick) {
            if (tick == 120) {
                if (kind == ArenaKind.CLOCK) {
                    view(0, height + 1, 19, 0, height + 6, 0);
                } else if (kind == ArenaKind.FORGE) {
                    view(0, height, 12, 0, height + 3, 0);
                } else {
                    view(0, height, 14, 0, height + 3, 0);
                }
            }
            if (tick == 152) {
                var group = visit.level.getEntitiesOfClass(ArenaGuardian.class, room());
                visit.expect(group.size() == 1 && group.getFirst().binding().official(), "拍摄场地不是自然守卫");
                boss = group.getFirst();
                pair(4, 7);
                wake();
                if (kind == ArenaKind.CLOCK) {
                    position(left, -4, 11);
                    position(right, 4, 11);
                }
                // 内存连接没有客户端移动包，先执行原版玩家更新，把护甲和手持物发给观察者
                left.actor.doTick();
                right.actor.doTick();
            }
            if (left == null) {
                return;
            }
            left.receive();
            right.receive();
            if (tick == 205 && kind == ArenaKind.FORGE) {
                position(left, -7, 7);
                position(right, 5, 9);
                view(0, height + 2, 16, 0, height + 3, 4);
            }
            if (tick == 214 && kind == ArenaKind.STATION) {
                position(left, -4, 8);
                position(right, 4, 8);
                view(0, height + 1, 14, 0, height + 3, 0);
            }
            if (tick == 244) {
                visit.expect(boss.phase() != Phase.SLEEP, "双人进场没有唤醒守卫");
                visit.expect(left.sees(boss.getUUID()) && right.sees(boss.getUUID()), "两名玩家的血条没有同步");
                if (kind == ArenaKind.CLOCK) {
                    view(0, height, 17, 0, height + 5, 0);
                } else if (kind == ArenaKind.FORGE) {
                    view(0, height + 3, 18, 0, height + 3, 5);
                } else {
                    view(0, height, 13, 0, height + 3, 0);
                }
            }
            if (volley && tick == 245) {
                position(left, -4, 7);
                position(right, 4, 7);
                view(0, height + 3, 18, 0, height + 2, 4);
            }
            if (!volley && tick == 284) {
                position(left, -3, 7);
                position(right, 3, 7);
                if (kind == ArenaKind.CLOCK) {
                    view(0, height + 2, 15, 0, height + 6, 0);
                } else {
                    view(0, height + 1, 12, 0, height + 3, 0);
                }
            }
            if (!volley && tick == 306) {
                if (kind == ArenaKind.CLOCK) {
                    view(4, height + 3, 18, 0, height + 6, 1);
                } else {
                    view(4, height + 3, 16, 0, height + 3, 1);
                }
            }
            if (tick == LENGTH - 1) {
                left.close();
                right.close();
                System.out.println("PARTY album " + kind + " actors=2");
            }
        }

        /** 使用服务端真实发射时刻取景，前半秒看正面，随后从高处看每一对弹的落点 */
        private boolean captureVolley() {
            if (!(boss instanceof Listener listener) || listener.shots.count() < 4) {
                return false;
            }
            long age = visit.level.getGameTime() - listener.shots.start();
            if (age == 0) {
                missiles = listener.shots.tracking(0) && listener.shots.tracking(3);
                System.out.println("PARTY album guided pair count=" + listener.shots.count());
            }
            if (age == 12) {
                view(0, height + 13, 6, 0, height, 4);
            }
            return age % 2 == 0;
        }

        /** 为队友穿上两套容易从背后辨认的护甲 */
        private void pair(int gap, int row) {
            BlockPos start = at(0, height, row);
            left = new TrialPlayer(visit.level, "CopperRook", GameType.SURVIVAL, start);
            right = new TrialPlayer(visit.level, "BlueRook", GameType.SURVIVAL, start);
            var board = visit.level.getScoreboard();
            board.addPlayerToTeam(left.actor.getScoreboardName(), team);
            board.addPlayerToTeam(right.actor.getScoreboardName(), team);
            left.actor.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.COPPER_HELMET));
            left.actor.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.COPPER_CHESTPLATE));
            left.actor.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.COPPER_LEGGINGS));
            left.actor.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.COPPER_BOOTS));
            left.actor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            right.actor.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            right.actor.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            right.actor.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            right.actor.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            right.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CROSSBOW));
            position(left, -gap, row);
            position(right, gap, row);
        }

        /** 每座建筑只使用自己的激活条件 */
        private void wake() {
            if (kind == ArenaKind.CLOCK) {
                position(left, -1, 4);
                left.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
                left.actor.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
                position(left, -4, 7);
            } else if (kind == ArenaKind.FORGE) {
                WireShock.discharge(visit.level, boss, WireShock.BASE_DAMAGE);
            }
            left.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        }

        /** 所有观察角度都用建筑的局部坐标，玩家始终看向中央 */
        private void position(TrialPlayer player, int column, int row) {
            player.stand(at(column, height, row));
            Vec3 delta = boss.position().subtract(player.actor.position());
            float angle = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            player.actor.setYRot(angle);
            player.actor.setYHeadRot(angle);
            player.actor.setYBodyRot(angle);
            player.actor.setXRot(-12);
        }
    }
}
