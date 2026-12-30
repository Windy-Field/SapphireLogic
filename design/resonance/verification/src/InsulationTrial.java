package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.tools.wire.SapphireWireBlock;
import dev.sapphirelogic.tools.workbench.WorkbenchMenu;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 两种安装包分别用生存玩家测裸线、铜甲、混穿、皮靴、装卸盖板和实际掉落 */
final class InsulationTrial implements TrialPlan {
    private static final BlockPos MID = new BlockPos(0, 183, 0);
    private static final int[] SHOTS = {57, 97, 101, 106, 136, 146, 178, 189, 250, 305};
    private final FieldVisit visit;
    private final ServerPlayer player;
    private final ServerLevel level;
    private final ItemStack cover = WorkbenchMenu.stack("insulating_cover", 8);
    private final ItemStack dust = WorkbenchMenu.stack("sapphire_dust", 1);
    private double normalSpeed;
    private float lastHealth;
    private int previousShock;
    private int hits;

    /** 只在主世界的独立高空试验台操作 */
    InsulationTrial(MinecraftServer server) {
        visit = new FieldVisit(server, false);
        EditionTrial.check(visit);
        player = visit.player;
        level = server.overworld();
    }

    /** 记录通电前后、盖板下面的线形和不同视角 */
    @Override
    public int photo(int tick, int previous) {
        for (int shot : SHOTS) {
            if (tick >= shot && tick < shot + 7 && previous < shot) {
                return shot;
            }
        }
        return 0;
    }

    /** 分别测试走上盖板、揭盖后触电、持续接触和装备更换 */
    @Override
    public boolean advance(int tick) {
        if (tick == 18) {
            setup();
        }
        if (tick == 42) {
            normalSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            visit.expect(!click(MID.south(), false), "盖板能放在空气上");
            visit.expect(!click(MID.below(), false), "盖板能放在普通地板上");
            visit.expect(click(MID, false), "盖板未装上");
            visit.expect(!click(MID, false), "同一格装了两层盖板");
            visit.expect(cover.getCount() == 7, "盖板扣除数量不符");
            pull();
        }
        if (tick == 65) {
            verifyCover(true);
            visit.command("tp @s 0.5 183 1.5 180 50");
        }
        if (tick == 77) {
            // 只给水平位移，靠游戏自己的台阶碰撞把脚抬上去
            player.move(MoverType.SELF, new Vec3(0, 0, -1));
            checkStanding("step");
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, 58);
        }
        if (tick == 94) {
            checkStanding("rest");
            visit.expect(player.getHealth() == 20, "盖住的粉线仍然伤人");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            visit.expect(click(MID, true), "潜行空手没有取下盖板");
            verifyCover(false);
            visit.expect(player.getInventory().contains(cover), "拆下的盖板没有返还");
        }
        if (tick == 103) {
            loss(1);
            checkIcon();
            double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            visit.expect(Math.abs(speed / normalSpeed - 0.92) < 0.001, "触电减速错误 " + speed);
            leave();
        }
        if (tick == 115) {
            double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            visit.expect(Math.abs(speed - normalSpeed) < 0.001, "离开后没有解除减速");
            protect();
            enter();
        }
        if (tick == 123) {
            loss(1);
            visit.expect(player.hasEffect(MobEffects.RESISTANCE), "抗性效果已失效");
            visit.expect(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 0, "电击消耗了护甲耐久");
            leave();
        }
        if (tick == 130) {
            copper();
            enter();
            lastHealth = player.getHealth();
        }
        if (tick > 130 && tick <= 164) {
            countHits(tick);
        }
        if (tick == 164) {
            visit.expect(hits == 4, "连续触电次数不符 " + hits);
            loss(4 * 1.32F);
            leave();
        }
        if (tick == 175) {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            enter();
        }
        if (tick == 183) {
            loss(1.32F);
            leave();
        }
        if (tick == 208) {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            enter();
        }
        if (tick == 233) {
            loss(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, WorkbenchMenu.stack("insulating_cover", 4));
            visit.expect(click(MID, false), "脚下无法安装盖板");
            checkStanding("install");
            leave();
            visit.expect(click(MID.west(), false), "西侧盖板无法安装");
            visit.expect(click(MID.east(), false), "东侧盖板无法安装");
        }
        if (tick == 270) {
            pull();
            verifyCover(false, true);
            pull();
            verifyCover(true);
            visit.command("tp @s 1.5 185 3.5 158 34");
        }
        if (tick == 317) {
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            visit.command("gamemode creative");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            visit.expect(click(MID, true), "创造模式无法取下盖板");
            enter();
        }
        if (tick == 345) {
            loss(0);
            return visit.report();
        }
        return false;
    }

    /** 无论是走上去还是原地加盖，脚底都应停在八分之一格处 */
    private void checkStanding(String stage) {
        Vec3 offset = player.position().subtract(Vec3.atBottomCenterOf(MID));
        visit.expect(offset.horizontalDistance() < 0.01, "走上盖板时被挡住 " + offset);
        visit.expect(Math.abs(offset.y - 0.125) < 0.001, "盖板承重高度错误 " + offset.y);
        System.out.println("INSULATION FLOOR " + stage + " rise=" + offset.y);
    }

    /** 给玩家穿上保护四的下界合金胸甲，再加抗性提升五级，核对最终实际扣血 */
    private void protect() {
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chest.enchant(enchantments.getOrThrow(Enchantments.PROTECTION), 4);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 4));
    }

    /** 逐刻记录血量，避免只核对总伤害而漏掉同一刻重复触发 */
    private void countHits(int tick) {
        float current = player.getHealth();
        if (lastHealth == current) {
            return;
        }
        visit.expect(Math.abs(lastHealth - current - 1.32F) < 0.0001F, "铜甲伤害不符");
        visit.expect(hits == 0 || tick - previousShock == 10, "玩家触电间隔不符 " + tick);
        hits = hits + 1;
        previousShock = tick;
        lastHealth = current;
        System.out.println("INSULATION SHOCK tick=" + tick + " health=" + current);
    }

    /** 装备真实铜甲，让游戏按四个护甲栏读取 */
    private void copper() {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.COPPER_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.COPPER_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.COPPER_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.COPPER_BOOTS));
    }

    /** 组装五格粉线，保证中间一格连接两个方向 */
    private void setup() {
        visit.command("difficulty normal");
        visit.command("tp @s 0.5 183 3.5 180 22");
        visit.command("fill -6 182 -4 6 182 5 minecraft:smooth_stone");
        visit.command("gamemode survival");
        player.getFoodData().setFoodLevel(10);
        BlockItem wire = (BlockItem) dust.getItem();
        for (int x = -2; x <= 2; x = x + 1) {
            level.setBlockAndUpdate(MID.east(x), wire.getBlock().defaultBlockState());
        }
        var handle = (BlockItem) WorkbenchMenu.stack("sapphire_lever", 1).getItem();
        var state = handle.getBlock().defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR);
        level.setBlockAndUpdate(MID.west(3), state);
        var lamp = (BlockItem) WorkbenchMenu.stack("sapphire_lamp", 1).getItem();
        level.setBlockAndUpdate(MID.east(3), lamp.getBlock().defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, cover);
    }

    /** 触电只显示自己的图标，短时减速不能借用原版缓慢效果 */
    private void checkIcon() {
        var shock = Identifier.parse("sapphirelogic:shock");
        for (var effect : player.getActiveEffects()) {
            if (effect.getEffect().is(shock)) {
                visit.expect(effect.showIcon() && effect.isAmbient(), "触电图标会闪烁或被隐藏");
                return;
            }
        }
        visit.expect(false, "缺少触电状态");
    }

    /** 让真实的客户端交互回调决定是否装卸 */
    private boolean click(BlockPos pos, boolean sneak) {
        player.setShiftKeyDown(sneak);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var result = UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
        return result.consumesAction();
    }

    /** 核实盖板不占上方空间，保持线路连接并且不会多掉或少掉物品 */
    private void verifyCover(boolean covered) {
        verifyCover(true, covered);
    }

    /** 读取实际掉落表，无盖板时只能掉落粉线 */
    private void verifyCover(boolean powered, boolean covered) {
        var state = level.getBlockState(MID);
        visit.expect(state.getBlock() instanceof SapphireWireBlock, "装卸改变了方块类型");
        visit.expect(state.getValue(SapphireWireBlock.COVERED) == covered, "盖板状态不对");
        visit.expect(state.getValue(SapphireWireBlock.POWERED) == powered, "装卸改变了供电状态");
        visit.expect(level.isEmptyBlock(MID.above()), "盖板占用了上方一格");
        var loot = Block.getDrops(state, level, MID, null, player, ItemStack.EMPTY);
        int powder = 0;
        int panels = 0;
        for (ItemStack stack : loot) {
            if (stack.is(dust.getItem())) {
                powder = powder + stack.getCount();
            }
            if (stack.is(cover.getItem())) {
                panels = panels + stack.getCount();
            }
        }
        int expected = 0;
        if (covered) {
            expected = 1;
        }
        visit.expect(powder == 1 && panels == expected, "掉落错误 " + loot);
        System.out.println("INSULATION powered=" + powered + " covered=" + covered + " drops=" + loot);
    }

    /** 拉动线头的蓝晶拉杆 */
    private void pull() {
        var pos = MID.west(3);
        var state = level.getBlockState(pos);
        var lever = (LeverBlock) state.getBlock();
        lever.pull(state, level, pos, null);
    }

    /** 从相同生命值开始，每轮都站在线段正中 */
    private void enter() {
        player.setHealth(20);
        visit.command("tp @s 0.5 183 0.5 180 58");
    }

    /** 移出接触范围，给上一轮减速足够的消退时间 */
    private void leave() {
        visit.command("tp @s 0.5 183 3.5 180 24");
    }

    /** 用玩家实际剩余的生命值核对护甲加成 */
    private void loss(float expected) {
        float actual = 20 - player.getHealth();
        Vec3 displacement = player.position().subtract(Vec3.atBottomCenterOf(MID));
        visit.expect(displacement.horizontalDistance() < 0.01, "触电引起水平击退 " + displacement);
        visit.expect(Math.abs(displacement.y) < 0.01, "触电把玩家弹离地面 " + displacement.y);
        visit.expect(Math.abs(actual - expected) < 0.0001F, "护甲加成不符 " + expected + " " + actual);
        System.out.println("INSULATION loss=" + actual + " expected=" + expected);
    }
}
