package dev.sapphirelogic.resonance.tools.engineering;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 按机械轴运行的时间磨制材料，刹车、断轴或满仓时保留进度 */
public final class Processor extends BatchMachine {
    private int elapsed;
    private boolean brake;
    private boolean processing;

    /** 放置时接收磨坊的配方表 */
    public Processor(BlockPos pos, BlockState state, ProcessTable recipes) {
        super(pos, state, recipes);
    }

    /** 制动只让本机停转，传动轴仍可带动其他设备 */
    @Override
    protected void inspect(ServerLevel level) {
        brake = commanded(level);
        int speed = 0;
        if (!brake) {
            speed = Transmission.at(level, worldPosition, getBlockState()).direction();
        }
        drive(level, true, speed);
    }

    /** 每工作一刻累积一次进度，完成前不扣除原料 */
    @Override
    protected void progress(ServerLevel level) {
        var step = recipe();
        boolean running = stage() >= MachineBlock.FORWARD && step != null && roomFor(step);
        if (processing != running) {
            processing = running;
            sync(level);
        }
        if (!running) {
            return;
        }
        elapsed = elapsed + 1;
        if (elapsed >= step.ticks()) {
            finish(level, step);
        } else {
            level.getChunkAt(worldPosition).markUnsaved();
        }
    }

    /** 先说明停机原因，再显示进度 */
    @Override
    protected void describe(ServerLevel level, Player player) {
        inspect(level);
        var step = recipe();
        if (brake) {
            tell(player, "brake");
        } else if (stage() == MachineBlock.IDLE) {
            var transmission = Transmission.at(level, worldPosition, getBlockState());
            tell(player, transmission.status());
        } else if (step == null) {
            tell(player, "feed");
        } else if (!roomFor(step)) {
            tell(player, "collect");
        } else {
            var message = Component.translatable("works.sapphirelogic_resonance.progress", elapsed, step.ticks());
            player.sendOverlayMessage(message);
        }
    }

    /** 取空原料时丢弃本批进度，客户端下一刻停止出料动画 */
    @Override
    protected void resetWork() {
        elapsed = 0;
        processing = false;
    }

    /** 给客户端区分空转与真正磨制 */
    public boolean processing() {
        return processing;
    }

    /** 返回当前批次已经磨制的游戏刻数 */
    public int elapsed() {
        return elapsed;
    }

    /** 在两格物品之外保存机械加工进度 */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Worked", elapsed);
        output.putBoolean("Processing", processing);
    }

    /** 恢复材料后继续原批次，首次工作刻会重新核对动力 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        elapsed = Math.max(0, input.getIntOr("Worked", 0));
        processing = input.getBooleanOr("Processing", false);
    }
}
