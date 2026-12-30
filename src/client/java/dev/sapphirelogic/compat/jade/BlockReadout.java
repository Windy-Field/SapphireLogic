package dev.sapphirelogic.compat.jade;

import dev.sapphirelogic.SapphireLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.util.function.Function;

/** 将一条方块状态说明接到 Jade，插件仅显示客户端已有的信息 */
public final class BlockReadout implements IBlockComponentProvider {
    private final Identifier id;
    private final Function<BlockState, Component> describe;

    /** 扩展可用自己的命名空间登记独立开关，读取方法负责解释设备状态 */
    public BlockReadout(String name, Function<BlockState, Component> describe) {
        String key = name;
        if (!name.contains(":")) {
            key = SapphireLogic.MOD_ID + ":" + name;
        }
        id = Identifier.tryParse(key);
        if (id == null || describe == null) {
            throw new IllegalArgumentException("Jade 提示编号或读取方法无效 " + name);
        }
        this.describe = describe;
    }

    /** 按设备类型生成稳定的选项编号 */
    @Override
    public Identifier getUid() {
        return id;
    }

    /** 只看命中的方块，不访问服务端库存或重新计算电路 */
    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        Component line = describe.apply(accessor.getBlockState());
        tooltip.add(line);
    }
}
