package dev.rubylogic;

import dev.rubylogic.compat.LegacyContent;
import dev.rubylogic.tools.block.ModBlocks;
import dev.rubylogic.tools.item.CreativeTabOrder;
import dev.rubylogic.tools.item.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 模组的公共入口，客户端和独立服务器都会加载这个类 */
public class RubyLogic implements ModInitializer {
    // 【可复用】同一模组的物品共用这个 ID，保持它与 fabric.mod.json 中的 id 一致
    public static final String MOD_ID = "rubylogic";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** 【接口固定】Fabric 启动时调用这个方法，保留方法声明，按需添加初始化步骤 */
    @Override
    public void onInitialize() {
        // 【可复用】所有物品共用这一次初始化，新增物品时不用再调用
        CreativeTabOrder tabs = new CreativeTabOrder();
        ModItems.initialize(tabs);
        ModBlocks.initialize(tabs);
        LegacyContent.registerAliases();
        tabs.register();
        LOGGER.info("RubyLogic loaded!");
    }
}
