package dev.sapphirelogic.resonance.check;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** 验证运行中的实际安装包，不让开发目录的类或旧附加模组补齐缺漏 */
final class EditionTrial {
    /** 只在验收两版成品时检查入口、维度、能源和物品注册 */
    static void check(FieldVisit visit) {
        String expected = System.getProperty("trial.edition", "");
        if (expected.isEmpty()) {
            return;
        }
        boolean combined = expected.equals("Combined");
        FabricLoader loader = FabricLoader.getInstance();
        ModContainer core = loader.getModContainer("sapphirelogic").orElseThrow();
        String file = core.getOrigin().getPaths().getFirst().getFileName().toString();
        String label = core.getMetadata().getCustomValue("sapphirelogic:edition").getAsString();
        visit.expect(file.endsWith(".jar") && label.equals(expected), "加载的安装包与指定版别不一致");
        visit.expect(loader.isModLoaded("sapphirelogic_resonance") == combined, "谐振界加载状态不符");
        visit.expect((visit.level != null) == combined, "维度注册状态不符");
        if (combined) {
            ModContainer inner = loader.getModContainer("sapphirelogic_resonance").orElseThrow();
            visit.expect(inner.getContainingMod().orElseThrow() == core, "谐振界没有从组合版内部加载");
            visit.expect(loader.isModLoaded("team_reborn_energy"), "没有加载能源接口");
        }
        visit.expect(registered("tape_reader") && registered("punched_tape"), "读带机或纸带未注册");
        visit.expect(registered("sapphire_dynamo") == combined, "发电机注册状态不符");
        System.out.println("EDITION LOADED " + file + " dimension=" + (visit.level != null));
    }

    /** 直接检查原版物品注册表，避免只看到资源文件就判定为成功 */
    private static boolean registered(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("sapphirelogic_resonance", path);
        return BuiltInRegistries.ITEM.containsKey(id);
    }
}
