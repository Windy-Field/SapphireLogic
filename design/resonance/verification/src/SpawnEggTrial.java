package dev.sapphirelogic.resonance.check;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 逐枚使用实际的刷怪蛋，检查手持与发射器两种生成途径 */
final class SpawnEggTrial implements TrialPlan {
    private static final BlockPos FLOOR = new BlockPos(8, 180, 8);
    private static final BlockPos MACHINE = FLOOR.above().north();
    private static final AABB ROOM = new AABB(FLOOR).inflate(3);
    private static final int START = 45;
    private static final int INTERVAL = 14;
    private final FieldVisit visit;
    private final ServerLevel level;
    static final int SPECIES = 19;
    private final List<Item> eggs = new ArrayList<>();

    /** 从注册表枚举真实物品，不用单独维护物种名单 */
    SpawnEggTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        level = server.overworld();
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("sapphirelogic_resonance") && item instanceof SpawnEggItem) {
                eggs.add(item);
            }
        }
    }

    /** 同一台发射器依次装入各种蛋，用真实的红石上升沿触发 */
    @Override
    public boolean advance(int tick) {
        if (tick == 20) {
            prepare();
        }
        if (tick < START) {
            return false;
        }
        int index = (tick - START) / INTERVAL;
        int stage = (tick - START) % INTERVAL;
        if (index == eggs.size()) {
            visit.expect(eggs.size() == SPECIES, "物种和刷怪蛋数量不相符");
            System.out.println("EGGS CHECK held=" + eggs.size() + " dispenser=" + eggs.size());
            return visit.report();
        }
        Item egg = eggs.get(index);
        if (stage == 0) {
            use(egg);
        }
        if (stage == 2) {
            DispenserBlockEntity machine = (DispenserBlockEntity) level.getBlockEntity(MACHINE);
            machine.setItem(0, new ItemStack(egg));
            level.setBlockAndUpdate(MACHINE.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }
        if (stage == 8) {
            level.setBlockAndUpdate(MACHINE.north(), Blocks.AIR.defaultBlockState());
            inspect(egg, "发射器");
        }
        return false;
    }

    /** 与地面自然生物隔开，使用普通难度以便敌对生物也能存活 */
    private void prepare() {
        visit.command("difficulty normal");
        visit.command("gamemode creative");
        visit.command("tp @s 8.5 181 12.5 180 20");
        for (BlockPos ground : BlockPos.betweenClosed(FLOOR.offset(-4, 0, -4), FLOOR.offset(4, 0, 5))) {
            level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        }
        var dispenser = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH);
        level.setBlockAndUpdate(MACHINE, dispenser);
    }

    /** 从玩家的实际主手物品触发右键，不使用召唤命令 */
    private void use(Item egg) {
        ItemStack stack = new ItemStack(egg);
        visit.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var click = new BlockHitResult(Vec3.atCenterOf(FLOOR), Direction.UP, FLOOR, false);
        var context = new UseOnContext(visit.player, InteractionHand.MAIN_HAND, click);
        visit.expect(stack.useOn(context).consumesAction(), "刷怪蛋右键未生效 " + egg);
        inspect(egg, "手持");
    }

    /** 每次只应生成一个与注册名一致的生物，检查后移出测试台 */
    private void inspect(Item egg, String source) {
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, ROOM);
        visit.expect(mobs.size() == 1, source + "生成数量不对 " + egg);
        for (Mob mob : mobs) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
            Identifier actual = BuiltInRegistries.ITEM.getKey(egg);
            visit.expect(actual.toString().equals(id + "_spawn_egg"), source + "生成物种错误 " + egg);
            mob.discard();
        }
    }

    /** 不需要截图，避免测试帧率影响实体时序 */
    @Override
    public int photo(int tick, int previous) {
        return 0;
    }
}
