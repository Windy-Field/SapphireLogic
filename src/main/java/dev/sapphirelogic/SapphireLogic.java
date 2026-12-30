package dev.sapphirelogic;

import dev.sapphirelogic.content.machine.ReaderModule;
import dev.sapphirelogic.tools.block.ModBlocks;
import dev.sapphirelogic.tools.ore.OreGeneration;
import dev.sapphirelogic.tools.item.CreativeTabOrder;
import dev.sapphirelogic.tools.item.ModItems;
import dev.sapphirelogic.tools.wire.WireNetwork;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 模组的公共入口，客户端和独立服务器都会加载这个类 */
public class SapphireLogic implements ModInitializer {
    // 【可复用】同一模组的物品共用这个 ID，保持它与 fabric.mod.json 中的 id 一致
    public static final String MOD_ID = "sapphirelogic";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** 【接口固定】Fabric 启动时调用这个方法，保留方法声明，按需添加初始化步骤 */
    @Override
    public void onInitialize() {
        // 【可复用】所有物品共用这一次初始化，新增物品时不用再调用
        CreativeTabOrder tabs = new CreativeTabOrder();
        ModItems.initialize(tabs);
        ModBlocks.initialize(tabs);
        ReaderModule.register(tabs);
        tabs.register();
        OreGeneration.initialize();
        WireNetwork.initialize();
        LOGGER.info("SapphireLogic loaded!");
    }
}
