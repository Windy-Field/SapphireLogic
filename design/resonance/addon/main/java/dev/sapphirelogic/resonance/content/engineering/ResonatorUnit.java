package dev.sapphirelogic.resonance.content.engineering;

import dev.sapphirelogic.resonance.tools.engineering.BatchMachine;
import dev.sapphirelogic.resonance.tools.engineering.MachineBlock;
import dev.sapphirelogic.resonance.tools.engineering.ProcessTable;
import dev.sapphirelogic.resonance.tools.engineering.PulseCounter;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 只在有原料而且装得下成品时采样，不消耗燃料或机械动力 */
public final class ResonatorUnit extends BatchMachine {
    public static final int RECEIVING = 2;
    public static final int MATCHED = 3;
    private final PulseCounter counter = new PulseCounter();
    private Direction inputSide;

    /** 库存沿用磨坊的投料和出料约定 */
    public ResonatorUnit(BlockPos pos, BlockState state, ProcessTable recipes) {
        super(pos, state, recipes);
    }

    /** 放置或转动机身后重新确定两侧输入方向 */
    @Override
    protected void inspect(ServerLevel level) {
        Direction side = front().getClockWise();
        if (side != inputSide) {
            inputSide = side;
            resetWork();
        }
    }

    /** 两个独立触点都可以输入，任一侧亮起时晶体发光 */
    @Override
    protected void progress(ServerLevel level) {
        var step = recipe();
        if (step == null || !roomFor(step)) {
            resetWork();
            display(level, MachineBlock.IDLE);
            return;
        }
        boolean high = SapphireSignal.read(level, worldPosition, inputSide);
        if (!high) {
            high = SapphireSignal.read(level, worldPosition, inputSide.getOpposite());
        }
        counter.sample(level.getGameTime(), high, step);
        if (counter.cycles() >= ProcessTable.PULSE_CYCLES) {
            finish(level, step);
            display(level, MachineBlock.IDLE);
            spark(level);
        } else if (!high) {
            display(level, MachineBlock.IDLE);
        } else if (counter.cycles() > 0) {
            display(level, MATCHED);
        } else {
            display(level, RECEIVING);
        }
    }

    /** 投入第一件材料就给出节拍提示，免去离开游戏查配方 */
    @Override
    public void insert(Player player, ItemStack stack) {
        int before = getItem(INPUT).getCount();
        super.insert(player, stack);
        if (getItem(INPUT).getCount() > before) {
            showPattern(player);
        }
    }

    /** 可以空手查看当前要求，旧机器里遗留的材料可以潜行取出 */
    @Override
    protected void describe(ServerLevel level, Player player) {
        showPattern(player);
    }

    /** 原料变化或重新载入时丢弃未完成的节拍，防止沿用旧信号 */
    @Override
    protected void resetWork() {
        counter.reset();
    }

    /** 提示需要的亮灭时间与连续完成的周期数 */
    private void showPattern(Player player) {
        var step = recipe();
        if (step == null) {
            if (getItem(INPUT).isEmpty()) {
                tell(player, "resonator_feed");
            } else {
                tell(player, "return_input");
            }
            return;
        }
        if (!roomFor(step)) {
            tell(player, "collect");
            return;
        }
        int lowTicks = step.ticks() - step.highTicks();
        Component hint;
        if (step.highTicks() == lowTicks) {
            hint = Component.translatable("works.sapphirelogic_resonance.period", step.ticks());
        } else {
            hint = Component.translatable("works.sapphirelogic_resonance.pattern", step.highTicks(), lowTicks);
        }
        var result = new ItemStack(step.result()).getHoverName();
        var message = Component.translatable("works.sapphirelogic_resonance.resonance",
                result, hint, counter.cycles(), ProcessTable.PULSE_CYCLES);
        player.sendOverlayMessage(message);
    }

    /** 只有亮度变化才同步机身，不向相邻电路发送新的信号 */
    private void display(ServerLevel level, int next) {
        if (stage() != next) {
            var state = getBlockState().setValue(MachineBlock.STAGE, next);
            level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS);
        }
    }

    /** 成品落入取料口时发出一小簇晶光 */
    private void spark(ServerLevel level) {
        var center = Vec3.atCenterOf(worldPosition);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.2, center.z, 10, 0.23, 0.15, 0.23, 0.025);
    }
}
