package dev.sapphirelogic.tools.compat.jade;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade 在两端都能发现这个入口，只有客户端才查找提示框实现 */
@WailaPlugin
public final class SapphireJade implements IWailaPlugin {
    private static final String CLIENT = "sapphirelogic:jade_client";
    private static final Logger LOGGER = LoggerFactory.getLogger("sapphirelogic/jade");

    /** 各扩展只登记自己的提示，专用服务器不需要解析客户端绘制类 */
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        var loader = FabricLoader.getInstance();
        for (var entry : loader.getEntrypointContainers(CLIENT, IWailaPlugin.class)) {
            try {
                var overlay = entry.getEntrypoint();
                overlay.registerClient(registration);
            } catch (RuntimeException | LinkageError error) {
                var provider = entry.getProvider().getMetadata();
                LOGGER.warn("跳过无法注册的 Jade 扩展 {}", provider.getId(), error);
            }
        }
    }
}
