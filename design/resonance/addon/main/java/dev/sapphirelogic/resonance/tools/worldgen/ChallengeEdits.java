package dev.sapphirelogic.resonance.tools.worldgen;

import dev.sapphirelogic.resonance.tools.travel.Passage;
import dev.sapphirelogic.tools.wire.WireLayers;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/** 原版右键、挖掘和叠线共用的检查入口。每座建筑独立登记自己的改建规则 */
public final class ChallengeEdits {
    private static final List<Rule> rules = new ArrayList<>();
    private static final ThreadLocal<ServerPlayer> acting = new ThreadLocal<>();

    /** 点击的位置和方块实际落点可能不同，分别检查才能防止从边界外侧放入 */
    interface Rule extends PlayerBlockBreakEvents.Before {
        /** 检查玩家能否在原来的盖板上叠线 */
        boolean canStack(ServerLevel level, BlockPos pos);

        /** 返回空值时原版继续操作，否则直接使用场地给出的交互结果 */
        InteractionResult inspect(ServerLevel level, ServerPlayer player, BlockHitResult hit, ItemStack held);

        /** 在物品扣除前核对真正发生变化的方块 */
        boolean canPlace(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, BlockState next);
    }

    /** 新增场地只需提供规则，原有两处游戏回调不需要认识新建筑 */
    static void add(Rule rule) {
        rules.add(rule);
        WireLayers.addPlacementRule(rule::canStack);
        PlayerBlockBreakEvents.BEFORE.register(rule);
    }

    /** 先决定玩家能否操作面前的设备，避免设备自己先改线或返还材料 */
    public static InteractionResult inspect(ServerLevel level, ServerPlayer player, BlockHitResult hit, ItemStack held) {
        if (level.dimension() == Passage.VALLEY && !player.isSpectator()) {
            for (Rule rule : rules) {
                InteractionResult decision = rule.inspect(level, player, hit, held);
                if (decision != null) {
                    return decision;
                }
            }
        }
        return null;
    }

    /** 拒绝改建时只同步真实方块，客户端不会把预测出的空格或掉落留在场地里 */
    static boolean reject(ServerLevel level, ServerPlayer player, BlockPos pos) {
        player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
        return false;
    }

    /** 仅在使用物品时记下操作者，不阻止世界生成和巨像自己拨动开关 */
    public static ServerPlayer begin(ServerPlayer player) {
        ServerPlayer previous = acting.get();
        acting.set(player);
        return previous;
    }

    /** 其他模组可能在一次点击里触发新的点击，结束时要恢复外层操作者 */
    public static void end(ServerPlayer previous) {
        if (previous == null) {
            acting.remove();
        } else {
            acting.set(previous);
        }
    }

    /** 普通电平更新不改变方块类型。两块台阶合并会占满一整格，需要再检查落点 */
    public static boolean allow(ServerLevel level, BlockPos pos, BlockState next) {
        if (level.dimension() != Passage.VALLEY) {
            return true;
        }
        ServerPlayer player = acting.get();
        if (player == null || player.level() != level) {
            return true;
        }
        BlockState before = level.getBlockState(pos);
        if (before.getBlock() == next.getBlock() && !before.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            return true;
        }
        for (Rule rule : rules) {
            if (!rule.canPlace(level, player, pos, before, next)) {
                return false;
            }
        }
        return true;
    }
}
