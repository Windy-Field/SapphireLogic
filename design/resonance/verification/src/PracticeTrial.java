package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.creature.ClockworkSoldier;
import dev.sapphirelogic.resonance.content.creature.CopperKnight;
import dev.sapphirelogic.resonance.content.creature.PendulumColossus;
import dev.sapphirelogic.resonance.tools.arena.ArenaKind;
import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.combat.Clockwork.Phase;
import dev.sapphirelogic.resonance.tools.creature.ArenaGuardian;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 在自然场地上空的独立平台测试手放守卫，不变更场内任何电路 */
final class PracticeTrial {
    private final FieldVisit visit;
    private final ServerLevel level;
    private final ArenaSite site;
    private final BlockPos platform;
    private final BlockPos privateLever;
    private final AABB range;
    private ArenaGuardian guardian;

    /** 上空与场地在同一批区块内，既能核对三维边界，也能测试跨界传送 */
    PracticeTrial(FieldVisit visit, ArenaSite site) {
        this.visit = visit;
        level = visit.level;
        this.site = site;
        platform = site.center.above(92);
        privateLever = platform.north(6).west().below(2);
        range = new AABB(platform).inflate(24);
    }

    /** 平台内嵌一组与钟庭相同的灯和拉杆，巨像不能擅自切换它 */
    void start() {
        visit.expect(ArenaSite.at(level, platform) == null, "上空平台误判成挑战场地");
        for (BlockPos tile : BlockPos.betweenClosed(platform.offset(-19, -1, -19), platform.offset(19, -1, 19))) {
            level.setBlockAndUpdate(tile, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(privateLever.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(privateLever, lever());
        level.setBlockAndUpdate(privateLever.above(), state("sapphire_lamp"));
        var player = visit.player;
        Vec3 position = Vec3.atBottomCenterOf(platform.south(5));
        player.connection.teleport(position.x, position.y, position.z, 180, -14);
        ItemStack egg = ArenaTrial.egg(site.kind);
        player.setItemInHand(InteractionHand.MAIN_HAND, egg);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(platform), Direction.UP, platform.below(), false);
        player.gameMode.useItemOn(player, level, egg, InteractionHand.MAIN_HAND, hit);
        var actors = level.getEntitiesOfClass(ArenaGuardian.class, range);
        visit.expect(actors.size() == 1, "场外练习无法放置守卫");
        if (!actors.isEmpty()) {
            guardian = actors.getFirst();
        }
    }

    /** 试打能启动、受伤、退场，但不能接管电路、借用援兵或生成挑战奖励 */
    void inspect(int tick) {
        if (guardian == null) {
            return;
        }
        if (tick == 8) {
            Vec3 point = Vec3.atBottomCenterOf(site.center);
            visit.command("tp " + guardian.getUUID() + " " + point.x + " " + point.y + " " + point.z);
            visit.expect(range.contains(guardian.position()), "试打守卫可以传送到自然场地");
            // 其他模组直接改坐标时，即便绕过传送方法也应在下次行动前退回
            guardian.snapTo(point.x, point.y, point.z);
        }
        if (tick == 12) {
            visit.expect(range.contains(guardian.position()) && !guardian.binding().official(), "试打守卫占用了自然场地");
            visit.expect(guardian.phase() == Phase.SLEEP, "试打在操作前就已开始");
            if (guardian instanceof PendulumColossus boss) {
                visit.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
                visit.player.interactOn(boss, InteractionHand.MAIN_HAND, Vec3.ZERO);
                boss.setHealth(150);
            } else {
                level.setBlockAndUpdate(platform.west(), lever().setValue(BlockStateProperties.POWERED, true));
                level.setBlockAndUpdate(platform, state("sapphire_dust"));
            }
        }
        if (tick == 18) {
            visit.expect(guardian.phase() == Phase.WAKE, "试打未能正常唤醒 " + guardian.phase());
            if (guardian instanceof CopperKnight knight) {
                visit.expect(knight.getHealth() == 177, "手放骑士不能被带电裸线击中");
                knight.setHealth(3);
            }
        }
        if (site.kind == ArenaKind.CLOCK && tick >= 12 && tick <= 123) {
            var lever = level.getBlockState(privateLever);
            visit.expect(!lever.getValue(BlockStateProperties.POWERED), "手放巨像拨动了场外的拉杆");
        }
        if (tick == 120 && guardian instanceof PendulumColossus boss) {
            visit.expect(level.getEntitiesOfClass(ClockworkSoldier.class, range).isEmpty(), "试打巨像可以召兵");
            boss.setHealth(1);
            var source = visit.player.damageSources().playerAttack(visit.player);
            visit.expect(boss.hurtServer(level, source, 2), "手放巨像无法用近战击败");
        }
        if (tick == 182) {
            visit.expect(guardian.isRemoved() && !guardian.shouldDropExperience(), "试打未退场或提供了经验");
            var drops = level.getEntitiesOfClass(ItemEntity.class, range);
            visit.expect(drops.isEmpty(), "试打产生了额外物品 " + drops);
            System.out.println("ARENA PRACTICE " + site.kind + " drops=" + drops.size());
        }
    }

    /** 统一用脚下的安装面，避免测试里的开关因缺少墙面支撑而掉落 */
    private BlockState lever() {
        return state("sapphire_lever").setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
    }

    /** 从实际打包的模组查找蓝晶元件 */
    private BlockState state(String name) {
        var id = Identifier.parse("sapphirelogic:" + name);
        return BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
    }
}
