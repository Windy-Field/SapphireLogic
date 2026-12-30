package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.tools.travel.AltarPattern;
import dev.sapphirelogic.resonance.tools.travel.Passage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 只使用原版定位接口找到的主世界共鸣遗迹，验证取物、修复、蓄能和回程 */
final class SanctumTrial implements TrialPlan {
    private static final String STRUCTURE = "resonance_sanctum";
    private static final int START = 455;
    private static final int[] PHOTOS = {150, 180, 210, 245, 277, 390, 491, 520};
    private final FieldVisit visit;
    private final ServerLevel home;
    private SiteFrame site;
    private BlockPos center;
    private int arrived;
    private boolean camera;
    private ItemStack shard = ItemStack.EMPTY;

    /** 测试从普通主世界出生，未放置任何结构模板 */
    SanctumTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        home = server.overworld();
    }

    /** 先飞到自然落点，再切换成生存模式把振荡器装到空位上 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            visit.command("gamemode spectator");
            visit.command("weather clear");
            visit.command("time set 1500");
            new SanctumSurvey(home).measure();
            locate();
            view(6, 13, 16, 0, 2, 0);
        }
        if (tick == 159) {
            checkSite();
            view(-3, 5, 4, 0, -1, 0);
        }
        if (tick == 188) {
            view(0, 12, 16, 0, 2, 0);
        }
        if (tick == 224) {
            view(0, 2, -4, 4, 1, -5);
        }
        if (tick == 252) {
            visit.command("time set 12200");
            view(-8, 11, 15, 0, 2, 0);
        }
        if (tick == 290) {
            visit.command("gamemode survival");
            // 让服务端收到一次真实的物品栏变化，再检查配方书解锁
            visit.player.setItemInHand(InteractionHand.MAIN_HAND, shard);
            stand(site.at(0, -2, 1));
        }
        if (tick == 310) {
            fitCore();
        }
        if (tick == 325) {
            stand(center);
        }
        if (tick == START - 15) {
            visit.expect(visit.player.level() == home, "未装振荡器就已传送");
            visit.expect(AltarPattern.standing(visit.player, center), "没有实际站在门芯上");
            stand(site.at(0, -2, 1));
        }
        if (tick == START) {
            install();
            stand(center);
        }
        if (arrived == 0 && visit.player.level().dimension() == Passage.VALLEY) {
            arrived = tick;
            visit.expect(tick >= START + 80, "充能时间过短");
            visit.expect(AltarPattern.problem(visit.level, AltarFixture.RETURN).isEmpty(), "回程建筑不完整");
            System.out.println("SANCTUM ENTER tick=" + tick);
        }
        if (arrived != 0 && tick == arrived + 80) {
            stand(AltarFixture.RETURN);
        }
        if (arrived != 0 && tick > arrived + 80 && visit.player.level() == home) {
            visit.expect(center.closerToCenterThan(visit.player.position(), 6), "没有返回发现的遗迹");
            visit.expect(!center.above().equals(visit.player.blockPosition()), "回程不应再次触发祭坛");
            System.out.println("SANCTUM BACK " + visit.player.position());
            return visit.report();
        }
        if (tick > 1180) {
            throw new IllegalStateException("遗迹往返超时");
        }
        return false;
    }

    /** 用真实结构的旋转方向定位凹槽，门芯顶面比地坪低两格 */
    private void locate() {
        SiteSearch search = new SiteSearch(home, STRUCTURE);
        BlockPos spawn = home.getRespawnData().pos();
        ChunkPos found = search.find(spawn.getX(), spawn.getZ());
        var piece = search.open(found).getPieces().getLast();
        int ground = piece.getBoundingBox().minY() + 3;
        BlockPos origin = new BlockPos(found.getMinBlockX(), ground, found.getMinBlockZ());
        site = new SiteFrame(origin, piece.getRotation());
        center = site.at(0, -2, 0);
        System.out.println("SANCTUM NATURAL " + center + " " + site.turn + " " + home.getBiome(center).unwrapKey());
    }

    /** 核对四个空位、四根柱子的光源以及铜箱里的线索 */
    private void checkSite() {
        visit.expect(home.isEmptyBlock(center) && home.getBlockState(center.below()).is(Blocks.AMETHYST_BLOCK), "遗迹应留出门芯凹槽");
        visit.expect(AltarPattern.clock(home, center) == null, "遗迹不能自带振荡器");
        for (Direction side : Direction.Plane.HORIZONTAL) {
            visit.expect(home.isEmptyBlock(center.relative(side).above()), "放置振荡器的位置被堵住");
        }
        for (int x : new int[]{-5, 5}) {
            for (int z : new int[]{-5, 5}) {
                visit.expect(home.getBlockState(site.at(x, 8, z)).is(Blocks.SEA_LANTERN), "柱顶灯缺失");
            }
        }
        BlockPos box = site.at(4, 1, -5);
        ChestBlockEntity chest = (ChestBlockEntity) home.getBlockEntity(box);
        visit.expect(chest != null && home.isEmptyBlock(box.above()), "石坛旁边的铜箱无法打开");
        if (chest != null) {
            boolean clue = false;
            for (int slot = 0; slot < chest.getContainerSize(); slot = slot + 1) {
                ItemStack stack = chest.getItem(slot);
                if (stack.is(Items.WRITTEN_BOOK)) {
                    clue = true;
                }
                if (stack.is(item("sapphirelogic_resonance:core_fragment").getItem())) {
                    visit.expect(shard.isEmpty(), "铜箱重复生成碎片");
                    shard = stack.copy();
                    chest.setItem(slot, ItemStack.EMPTY);
                }
                visit.expect(!stack.is(item("sapphirelogic_resonance:resonance_core").getItem()), "铜箱不应给成品门芯");
                visit.expect(!stack.is(oscillator().getItem()), "补给箱不应赠送成品振荡器");
            }
            visit.expect(clue, "缺少修复手记");
            visit.expect(shard.getCount() == 1, "没有取得一枚碎片");
        }
    }

    /** 使用铜箱里的碎片摆九宫格，由实际配方匹配器决定产物 */
    private void fitCore() {
        ItemStack stone = item("sapphirelogic:sapphire");
        ItemStack amethyst = new ItemStack(Items.AMETHYST_SHARD);
        ItemStack contact = item("sapphirelogic:sapphire_contact");
        CraftingInput input = CraftingInput.of(3, 3, List.of(
                stone, amethyst, stone,
                contact, shard, contact,
                stone, amethyst, stone));
        var recipes = home.getServer().getRecipeManager();
        var match = recipes.getRecipeFor(RecipeType.CRAFTING, input, home).orElseThrow();
        visit.expect(visit.player.getRecipeBook().contains(match.id()), "捡到门芯碎片后配方没有解锁");
        ItemStack result = match.value().assemble(input);
        visit.expect(result.is(item("sapphirelogic_resonance:resonance_core").getItem()), "门芯配方冲突");
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, result);
        BlockPos base = center.below();
        var hit = new BlockHitResult(Vec3.atCenterOf(base).add(0, 0.5, 0), Direction.UP, base, false);
        var use = new UseOnContext(visit.player, InteractionHand.MAIN_HAND, hit);
        visit.expect(result.useOn(use).consumesAction() && result.isEmpty(), "门芯无法安装到凹槽");
        visit.expect(AltarPattern.isCore(home, center) && AltarPattern.problem(home, center).equals("clock"),
                "只放门芯时应提示缺少振荡器");
        System.out.println("SANCTUM CORE crafted=" + match.id().identifier());
    }

    /** 按实际注册名取得物品 */
    private ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(name)));
    }

    /** 从注册表取得原始的振荡器物品 */
    private ItemStack oscillator() {
        return item("sapphirelogic:amethyst_oscillator");
    }

    /** 通过物品的右键放置流程修复，生存模式应消耗一台机器 */
    private void install() {
        BlockPos edge = site.at(0, -2, -1);
        ItemStack stack = oscillator();
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 top = Vec3.atCenterOf(edge).add(0, 0.5, 0);
        BlockHitResult hit = new BlockHitResult(top, Direction.UP, edge, false);
        UseOnContext context = new UseOnContext(visit.player, InteractionHand.MAIN_HAND, hit);
        visit.expect(stack.useOn(context).consumesAction() && stack.isEmpty(), "生存放置没有扣除材料");
        visit.expect(AltarPattern.problem(home, center).isEmpty(), "修复后未识别完整祭坛");
        System.out.println("SANCTUM INSTALL " + home.getBlockState(edge.above()));
    }

    /** 测试相机只在客户端存在，服务端玩家一直站在真实的门芯上 */
    @Override
    public int photo(int tick, int previous) {
        Minecraft game = Minecraft.getInstance();
        boolean socket = tick >= 370 && tick < 405;
        boolean charging = tick >= START + 3 && tick < START + 76;
        if ((socket || charging) && !camera && game.level.dimension() == Level.OVERWORLD) {
            BlockPos point = site.at(0, 12, 16);
            BlockPos focus = site.at(0, 2, 0);
            if (socket) {
                point = site.at(0, 5, 3);
                focus = center;
            }
            Vec3 eye = Vec3.atCenterOf(point);
            Vec3 offset = Vec3.atCenterOf(focus).subtract(eye);
            float yaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
            float pitch = (float) Math.toDegrees(Math.atan2(-offset.y, offset.horizontalDistance()));
            ArmorStand lens = new ArmorStand(game.level, eye.x, eye.y, eye.z);
            lens.snapTo(eye.add(0, -lens.getEyeHeight(), 0), yaw, pitch);
            lens.setYHeadRot(yaw);
            lens.yHeadRotO = yaw;
            lens.setOldPosAndRot();
            game.setCameraEntity(lens);
            camera = true;
        }
        if (camera && !socket && !charging) {
            game.setCameraEntity(game.player);
            camera = false;
        }
        for (int shot : PHOTOS) {
            if (previous < shot && tick >= shot && tick < shot + 12) {
                return shot;
            }
        }
        return 0;
    }

    /** 移动到指定格子的中心并消除测试传送带来的下落速度 */
    private void stand(BlockPos pos) {
        Vec3 feet = Vec3.atBottomCenterOf(pos.above());
        visit.command("tp @s " + feet.x + " " + (feet.y + 0.12) + " " + feet.z + " 180 18");
        visit.player.setDeltaMovement(Vec3.ZERO);
        visit.player.resetFallDistance();
    }

    /** 拍摄位置跟随原版拼图的随机旋转 */
    private void view(int x, int y, int z, int focusX, int focusY, int focusZ) {
        visit.command("tp @s " + site.pose(x, y, z, focusX, focusY, focusZ));
    }
}
