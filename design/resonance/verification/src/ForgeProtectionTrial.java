package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.arena.ArenaSite;
import dev.sapphirelogic.resonance.tools.worldgen.ForgeArea;
import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 在试玩副本里逐格拆盖、尝试挖线，再验证玩家补的线可以回收。新旧锻场共用这一套检查 */
final class ForgeProtectionTrial implements TrialPlan {
    private static final int BATCH = 24;
    private static final int FIRST = 60;
    private static final int REPAIRS = 3;
    private static final int LEGACY_WIRES = 355;
    private final List<BlockPos> originals = new ArrayList<>();
    private final List<BlockPos> gaps = new ArrayList<>();
    private final FieldVisit visit;
    private final int expected;
    private ArenaSite site;
    private ForgeArea forge;
    private BlockPos water;
    private BlockPos example;

    /** 旧版副本保留的是三条独立回路，不能按新图纸的线数判断 */
    ForgeProtectionTrial(MinecraftServer server, boolean legacy) {
        visit = new FieldVisit(server, false);
        if (legacy) {
            expected = LEGACY_WIRES;
        } else {
            expected = ForgeFloor.WIRES;
        }
    }

    /** 记录服务器上的实际方块，验收不依赖相机位置 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }

    /** 分批走玩家挖掘流程，避免一次发出几百个方块更新 */
    @Override
    public boolean advance(int tick) {
        if (tick == 35) {
            visit.command("difficulty peaceful");
            visit.command("gamemode creative");
            site = ArenaSite.at(visit.level, visit.player.blockPosition());
            if (site == null) {
                visit.expect(false, "试玩副本不在锻场入口");
                return visit.report();
            }
            forge = ForgeArea.find(visit.level, site.center);
            scan();
            if (originals.size() != expected || gaps.size() != REPAIRS) {
                return visit.report();
            }
        }
        if (tick >= FIRST && tick < FIRST + 20) {
            int start = (tick - FIRST) * BATCH;
            for (int index = start; index < Math.min(start + BATCH, originals.size()); index = index + 1) {
                uncover(originals.get(index));
            }
        }
        if (tick == 84) {
            repair();
            visit.command("gamemode survival");
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            example = originals.get(originals.size() / 2);
            visit.player.gameMode.destroyBlock(example);
            visit.expect(wire(example), "生存模式拆掉了无盖的原装线");
        }
        if (tick == 88) {
            noDust();
            indirect();
        }
        if (tick == 111) {
            visit.level.setBlockAndUpdate(water, Blocks.AIR.defaultBlockState());
            for (BlockPos pos : originals) {
                visit.expect(wire(pos), "原有粉线被间接破坏 " + pos);
            }
            noDust();
            outside();
            System.out.println("FORGE GUARD original=" + originals.size() + " repairs=" + gaps.size()
                    + " limit=" + forge.limit() + " turn=" + site.piece.getRotation());
            return visit.report();
        }
        return false;
    }

    /** 从现场取样，不预设断点位置，穹顶与高炉对调时也能检测图纸是否用错 */
    private void scan() {
        for (int dx = -27; dx <= 27; dx = dx + 1) {
            for (int dz = -27; dz <= 27; dz = dz + 1) {
                BlockPos point = site.center.offset(dx, 0, dz);
                if (wire(point)) {
                    originals.add(point);
                    visit.expect(forge.originalWire(point), "漏掉了原有粉线 " + point);
                } else if (visit.level.isEmptyBlock(point)) {
                    var tile = visit.level.getBlockState(point.below()).getBlock();
                    if (BuiltInRegistries.BLOCK.getKey(tile).getPath().equals("waxed_chiseled_copper")) {
                        gaps.add(point);
                        visit.expect(!forge.originalWire(point), "断点被当成原装线 " + point);
                    }
                }
            }
        }
        visit.expect(originals.size() == expected && gaps.size() == REPAIRS, "原有数量或断点不对");
        visit.expect(forge.limit() == expected + REPAIRS + 2, "图纸放线额度不对");
    }

    /** 盖板与粉线处在同一格。第一次只揭盖，此后反复挖掘都必须保留粉线 */
    private void uncover(BlockPos point) {
        visit.player.gameMode.destroyBlock(point);
        var state = visit.level.getBlockState(point);
        visit.expect(wire(point) && !state.getValue(SapphireWireBlock.COVERED), "没有单独揭开盖板 " + point);
        visit.player.gameMode.destroyBlock(point);
        visit.expect(wire(point), "创造模式能拆除原有粉线 " + point);
    }

    /** 玩家自己放的三处补线都能回收，回收后不会多出一格永久额度 */
    private void repair() {
        for (BlockPos point : gaps) {
            ItemStack stack = WorkbenchMenu.stack("sapphire_dust", 1);
            var player = visit.player;
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(point),
                    Direction.UP, point.below(), false);
            player.gameMode.useItemOn(player, visit.level, stack, InteractionHand.MAIN_HAND, hit);
            visit.expect(wire(point), "不能补回缺口 " + point);
            player.gameMode.destroyBlock(point);
            visit.expect(!wire(point), "不能回收自己补的粉 " + point);
        }
    }

    /** 用真实爆炸和从上往下流动的水验证间接破坏，另检查活塞不能移动承托方块 */
    private void indirect() {
        var level = visit.level;
        BlockPos support = example.below();
        boolean push = PistonBaseBlock.isPushable(level.getBlockState(support), level, support,
                Direction.NORTH, true, Direction.NORTH);
        visit.expect(!push, "活塞可以推动原有粉线的地板");
        Vec3 center = Vec3.atCenterOf(example);
        level.explode(null, center.x, center.y, center.z, 3, Level.ExplosionInteraction.TNT);
        visit.expect(wire(example), "爆炸能炸掉原装粉线");
        water = example.above();
        visit.expect(level.isEmptyBlock(water), "测试用水源上方不为空");
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
    }

    /** 从掉落物再确认一次，避免方块虽保住，地上却能反复捡到粉 */
    private void noDust() {
        var dust = WorkbenchMenu.stack("sapphire_dust", 1);
        var items = visit.level.getEntitiesOfClass(ItemEntity.class, site.bounds);
        for (ItemEntity item : items) {
            visit.expect(!item.getItem().is(dust.getItem()), "拒绝破坏后仍然掉了粉");
        }
    }

    /** 保护只限锻场，场外的普通蓝晶粉必须仍可拆掉 */
    private void outside() {
        var level = visit.level;
        BlockPos point = site.center.above(60);
        var sample = level.getBlockState(example);
        level.setBlockAndUpdate(point.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(point, sample);
        visit.expect(wire(point), "场外测试导线未放好");
        visit.player.gameMode.destroyBlock(point);
        visit.expect(!wire(point), "锻场外的蓝晶粉被误保护");
    }

    /** 区分蓝晶粉、留下的地板和已经变为空气的位置 */
    private boolean wire(BlockPos point) {
        return visit.level.getBlockState(point).getBlock() instanceof SapphireWireBlock;
    }
}
