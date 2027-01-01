package dev.sapphirelogic.resonance.check;

import dev.sapphirelogic.resonance.content.power.SapphireMotor;
import dev.sapphirelogic.resonance.tools.power.PowerUnit;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

/** 外部设备的具体名称只在验收环境使用，运行时一律通过通用能源接口互联 */
final class GuestGrid {
    static final Guest TECH = new Guest("techreborn", "low_voltage_su", "red_cell_battery");
    static final Guest ENERGIZED = new Guest("energizedpower", "battery_box", "battery_1");
    private final WorksYard yard;
    private final BlockPos dynamo;
    private final BlockPos receiving;
    private Guest current;
    private long start;
    private long source;
    private long stored;
    private EnergyStorage box;

    /** 来访模组的两个真实样品，分别用于检验铜口和手持充电 */
    static final class Guest {
        private final String mod;
        private final String block;
        private final String cell;

        /** 用同一模组的储能方块和电池分别验证供电及手持充电 */
        Guest(String mod, String block, String cell) {
            this.mod = mod;
            this.block = block;
            this.cell = cell;
        }
    }

    /** 两次测量都在同一条水轮轴的背面进行 */
    GuestGrid(WorksYard yard, BlockPos dynamo) {
        this.yard = yard;
        this.dynamo = dynamo;
        receiving = dynamo.north();
    }

    /** 有意运行跨模组试验时，缺少任意来访模组都应报错 */
    void requireMods(String label) {
        if (label.startsWith("PowerBoth") || label.startsWith("PowerTech")) {
            yard.visit.expect(loaded(TECH), "没有加载 Tech Reborn");
        }
        if (label.startsWith("PowerBoth") || label.startsWith("PowerEnergized")) {
            yard.visit.expect(loaded(ENERGIZED), "没有加载 Energized Power");
        }
    }

    /** 保留原来机组，只把实际储能箱贴在铜口处 */
    void connect(Guest sample) {
        if (!loaded(sample)) {
            return;
        }
        current = sample;
        var id = Identifier.fromNamespaceAndPath(sample.mod, sample.block);
        var block = BuiltInRegistries.BLOCK.getValue(id);
        yard.visit.expect(block != Blocks.AIR, "找不到储能箱 " + id);
        yard.level.setBlock(receiving, block.defaultBlockState(), Block.UPDATE_ALL);
        System.out.println("POWER CONNECT " + id + " " + yard.level.getBlockState(receiving));
    }

    /** 在方块实体就绪后记录两侧初值，实际传电仍由发电机完成 */
    void measure() {
        if (current == null) {
            return;
        }
        box = EnergyStorage.SIDED.find(yard.level, receiving, Direction.SOUTH);
        yard.visit.expect(box != null && box.supportsInsertion(), current.mod + " 的储能箱不接受电能");
        if (box != null) {
            start = yard.level.getGameTime();
            stored = box.getAmount();
            source = machine().buffer().stored();
        }
    }

    /** 核对从水轮取得、机身存下、外部收到的电量之和 */
    void disconnect() {
        if (current == null) {
            return;
        }
        if (box != null) {
            long ticks = yard.level.getGameTime() - start;
            long gained = box.getAmount() - stored;
            long expected = source + ticks * 8 - machine().buffer().stored();
            System.out.println("POWER GRID " + current.mod + " ticks=" + ticks + " moved=" + gained
                    + " expected=" + expected + " stored=" + box.getAmount());
            yard.visit.expect(gained > 0 && gained == expected, current.mod + " 储能箱收支不平");
        }
        yard.level.removeBlock(receiving, false);
        box = null;
    }

    /** 使用来访模组的空电池右键充电，试验端只读回手上物品，不直接填电 */
    void checkBattery() {
        if (current == null) {
            return;
        }
        var key = Identifier.fromNamespaceAndPath(current.mod, current.cell);
        var cell = new ItemStack(BuiltInRegistries.ITEM.getValue(key));
        long before = machine().buffer().stored();
        yard.click(dynamo, cell, false);
        var context = ContainerItemContext.ofPlayerHand(yard.player, InteractionHand.MAIN_HAND);
        var held = context.find(EnergyStorage.ITEM);
        yard.visit.expect(held != null, "第三方电池没有能源能力 " + key);
        if (held != null) {
            long spent = before - machine().buffer().stored();
            System.out.println("POWER CELL " + key + " stored=" + held.getAmount() + " spent=" + spent);
            yard.visit.expect(spent > 0 && spent == held.getAmount(), "手持电池收支不平 " + key);
        }
        yard.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        current = null;
    }

    /** 使用模组自带的铜缆物品接两段线，连接形状交给线缆自身判断 */
    void wire(Guest sample) {
        if (!loaded(sample)) {
            return;
        }
        current = sample;
        var chest = Identifier.fromNamespaceAndPath(sample.mod, sample.block);
        var state = BuiltInRegistries.BLOCK.getValue(chest).defaultBlockState();
        yard.level.setBlock(dynamo.north(3), state, Block.UPDATE_ALL);
        var key = Identifier.fromNamespaceAndPath(sample.mod, "copper_cable");
        var item = BuiltInRegistries.ITEM.getValue(key);
        for (int step = 0; step <= 1; step = step + 1) {
            var stack = new ItemStack(item);
            var hand = InteractionHand.MAIN_HAND;
            yard.player.setItemInHand(hand, stack);
            var support = dynamo.north(step);
            var hit = new BlockHitResult(Vec3.atCenterOf(support), Direction.NORTH, support, false);
            var placement = new BlockPlaceContext(yard.player, hand, stack, hit);
            if (item instanceof BlockItem cable) {
                cable.place(placement);
            } else {
                stack.useOn(placement);
            }
            var wire = yard.level.getBlockState(support.north());
            System.out.println("POWER WIRE " + key + " " + wire);
            yard.visit.expect(!wire.isAir(), "铜缆物品没有放下 " + key);
        }
        yard.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** 箱中必须实际收到电量，再将它标记的输出面贴到蓝晶电动机 */
    void output() {
        if (current == null) {
            return;
        }
        box = EnergyStorage.SIDED.find(yard.level, dynamo.north(3), Direction.SOUTH);
        yard.visit.expect(box != null && box.getAmount() > 0, "铜缆没有向箱子传电 " + current.mod);
        if (box != null) {
            System.out.println("POWER CABLE " + current.mod + " stored=" + box.getAmount());
        }
        yard.machine(dynamo.north(4), SapphireMotor.ID, Direction.NORTH);
    }

    /** 核实蓝晶电动机能从第三方网口收电，然后完整拆掉这一组样品 */
    void unplug() {
        if (current == null) {
            return;
        }
        var motor = (PowerUnit) yard.level.getBlockEntity(dynamo.north(4));
        long received = motor.buffer().stored();
        System.out.println("POWER ROUND " + current.mod + " motor=" + received);
        yard.visit.expect(received > 0, current.mod + " 无法给电动机供电");
        for (int offset = 4; offset > 0; offset = offset - 1) {
            yard.level.removeBlock(dynamo.north(offset), false);
        }
        current = null;
        box = null;
    }

    /** 读取当前发电机的实体，不缓存已拆下的设备 */
    private PowerUnit machine() {
        return (PowerUnit) yard.level.getBlockEntity(dynamo);
    }

    /** 独立安装时只执行通用能源和蓝晶设备的试验 */
    private boolean loaded(Guest guest) {
        return FabricLoader.getInstance().isModLoaded(guest.mod);
    }
}
