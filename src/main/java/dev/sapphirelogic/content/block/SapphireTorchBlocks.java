package dev.sapphirelogic.content.block;

import dev.sapphirelogic.tools.block.BlockCatalog;
import dev.sapphirelogic.tools.block.BlockDefinition;
import dev.sapphirelogic.tools.block.BlockModule;
import dev.sapphirelogic.tools.item.ItemTab;
import dev.sapphirelogic.tools.signal.SapphireTorch;

/** 蓝晶火把用同一个物品支持地面和墙面放置 */
public final class SapphireTorchBlocks implements BlockModule {
    /** 蓝晶火把在创造栏紧跟红石火把，熄灭时仍掉落原物品 */
    @Override
    public void define(BlockCatalog blocks) {
        BlockDefinition torch = blocks.add("sapphire_torch.png", "蓝晶火把", "Sapphire Torch");
        torch.item.afterItem(ItemTab.REDSTONE_BLOCKS, "minecraft:redstone_torch");
        torch.item.lore("支撑方块收到蓝晶信号时熄灭", "Turns off when its support receives a sapphire signal");

        torch.strength(0.0F, 0.0F);
        torch.sound(BlockDefinition.Sound.WOOD);
        torch.noCollision();
        torch.noOcclusion();
        torch.noRedstoneConduction();
        torch.breaksWhenPushed();
        torch.createWith(new SapphireTorch.Factory());
    }
}
