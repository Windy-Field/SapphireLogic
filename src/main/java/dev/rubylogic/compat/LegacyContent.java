package dev.rubylogic.compat;

import dev.rubylogic.RubyLogic;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.List;

/** 只处理改名前发布过的内容，今后新增物品无需修改这张表 */
public final class LegacyContent {
    public static final String OLD_ID = "firstmod";
    private static final List<String> ITEMS = List.of("ruby", "ruby_block", "ruby_dust", "copper_wire", "ruby_contact");
    private static final List<String> BLOCKS = List.of("ruby_block", "ruby_dust");

    /** 新内容注册完成后，用 Fabric 的别名功能读取旧存档中的物品和方块 */
    public static void registerAliases() {
        if (FabricLoader.getInstance().isModLoaded(OLD_ID)) {
            return;
        }
        for (String path : ITEMS) {
            Identifier original = Identifier.fromNamespaceAndPath(OLD_ID, path);
            Identifier current = Identifier.fromNamespaceAndPath(RubyLogic.MOD_ID, path);
            BuiltInRegistries.ITEM.addAlias(original, current);
        }

        // 背包物品和世界方块属于两个注册表，红晶块和地面红晶粉要分别处理
        for (String path : BLOCKS) {
            Identifier original = Identifier.fromNamespaceAndPath(OLD_ID, path);
            Identifier current = Identifier.fromNamespaceAndPath(RubyLogic.MOD_ID, path);
            BuiltInRegistries.BLOCK.addAlias(original, current);
        }
    }
}
