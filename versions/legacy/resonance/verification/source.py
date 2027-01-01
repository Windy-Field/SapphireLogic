"""隔离测试复用一套断言，仅调整世界预设和测试入口的版本差异"""
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
SETTINGS = "Lnet/minecraft/world/level/levelgen/WorldGenSettings;"


def early(version, text):
    """早期测试服在读数据包之后创建世界，结构开关也在这一步传入"""
    text = text.replace("net.minecraft.core.registries.Registries", "net.minecraft.core.Registry")
    text = text.replace("Registries.STRUCTURE", "Registry.STRUCTURE_REGISTRY")
    text = text.replace(".worldGenOptions()", ".worldGenSettings()")
    text = text.replace('method = "<clinit>"', 'method = "method_40377"')
    original = "Lnet/minecraft/world/level/levelgen/WorldOptions;<init>(JZZ)V"
    generator = "Lnet/minecraft/world/level/levelgen/presets/WorldPreset;createWorldGenSettings(JZZ)" + SETTINGS
    if version == "1.18.2":
        if "class WorldSettings" in text:
            return (HERE / "caves/WorldSettings.java").read_text(encoding="utf-8")
        text = text.replace("Registry.STRUCTURE_REGISTRY", "Registry.CONFIGURED_STRUCTURE_FEATURE_REGISTRY")
        text = text.replace(".findNearestMapStructure(", ".findNearestMapFeature(")
        text = text.replace(".performPrefixedCommand(", ".performCommand(")
        text = text.replace(".generateStructures()", ".generateFeatures()")
    return text.replace(original, generator)


def client(version, text):
    """玩家操作和截图共用原来的流程，各版只更换新建世界时的参数"""
    if version != "1.21.1":
        text = text.replace("::createNormalWorldDimensions, game.screen);", "::createNormalWorldDimensions);")
        text = text.replace("game.disconnect(new TitleScreen())", "game.clearLevel(new TitleScreen())")
        text = text.replace("game.createWorldOpenFlows().openWorld(WORLD, game::stop)",
                            "game.createWorldOpenFlows().loadLevel(game.screen, WORLD)")
    if version not in ("1.18.2", "1.19.2"):
        return text
    text = early(version, text)
    text = text.replace("net.minecraft.core.registries.BuiltInRegistries", "net.minecraft.core.RegistryAccess")
    text = text.replace("BuiltInRegistries.BLOCK", "Registry.BLOCK")
    option = "        game.options.pauseOnLostFocus = false;"
    text = text.replace(option, """        var id = ResourceLocation.tryParse("sapphirelogic_resonance:glimmer_hart_spawn_egg");
        var egg = Registry.ITEM.get(id);
        var matches = net.minecraft.core.NonNullList.<net.minecraft.world.item.ItemStack>create();
        egg.fillItemCategory(net.minecraft.world.item.CreativeModeTab.TAB_SEARCH, matches);
        if (matches.size() != 1 || !matches.get(0).is(egg)) {
            throw new IllegalStateException("创造栏找不到辉角鹿刷怪蛋");
        }
        System.out.println("PORT SEARCH egg=" + id);
        game.options.pauseOnLostFocus = false;""")
    text = text.replace("WorldDataConfiguration", "DataPackConfig")
    text = text.replace("import net.minecraft.world.level.levelgen.WorldOptions;\n", "")
    first = text.index("        var options = new WorldOptions")
    last = text.index("\n    }", first)
    # 1.19.2 在打开新建世界页面时读取数据包，直接复制内置注册表会丢失所有额外维度
    settings = """        net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(game, game.screen);
        if (!(game.screen instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen create)) {
            throw new IllegalStateException("无法加载新世界的数据包");
        }
        var context = create.worldGenSettingsComponent.createFinalSettings(false);
        game.createWorldOpenFlows().createFreshLevel(WORLD, level, context.registryAccess(), context.worldGenSettings());"""
    if version == "1.18.2":
        text = text.replace("game.createWorldOpenFlows().loadLevel(game.screen, WORLD)", "game.loadLevel(WORLD)")
        text = text.replace("game.options.renderDistance().set(6)", "game.options.renderDistance = 6")
        text = text.replace("levelgen.presets.WorldPresets", "levelgen.WorldGenSettings")
        first = text.index("        var options = new WorldOptions")
        last = text.index("\n    }", first)
        settings = """        var registries = RegistryAccess.builtinCopy();
        var options = WorldGenSettings.makeDefault(registries);
        game.createLevel(WORLD, level, registries, options);"""
    return text[:first] + settings + text[last:]


def prepare(version, folder):
    """生成的测试源文件与发行包使用的源码目录彼此独立"""
    destination = folder / "source"
    destination.mkdir(parents=True, exist_ok=True)
    for path in (HERE / "server").glob("*.java"):
        text = path.read_text(encoding="utf-8")
        if version in ("1.19.2", "1.18.2"):
            text = early(version, text)
            text = text.replace("import net.minecraft.core.registries.BuiltInRegistries;\n", "")
            text = text.replace("BuiltInRegistries.BLOCK", "Registry.BLOCK")
        (destination / path.name).write_text(text, encoding="utf-8")


def calculator(destination):
    """复用主工程的按键坐标和数码屏读取方法，保留全部灯位检查"""
    folder = HERE.parents[3] / "design/resonance/verification/src"
    frame = folder / "SiteFrame.java"
    (destination / frame.name).write_bytes(frame.read_bytes())
    panel = folder / "ArithmeticPanel.java"
    text = panel.read_text(encoding="utf-8")
    first = text.index("    /** 走到按钮前一层")
    last = text.index("    /** 核对两排数码管")
    text = text[:first] + text[last:]
    probe = folder / "CircuitProbe.java"
    (destination / probe.name).write_bytes(probe.read_bytes())
    (destination / panel.name).write_text(text, encoding="utf-8")


def signal_trial(version):
    """同一个实战流程在旧版使用静态伤害来源和早期进度注册表"""
    text = (HERE / "client/SignalTrial.java").read_text(encoding="utf-8")
    if version != "1.21.1":
        text = text.replace("getAdvancements().get(id)", "getAdvancements().getAdvancement(id)")
    if version in ("1.19.2", "1.18.2"):
        text = text.replace("player.damageSources().playerAttack(", "net.minecraft.world.damagesource.DamageSource.playerAttack(")
        text = text.replace("player.damageSources().magic()", "net.minecraft.world.damagesource.DamageSource.MAGIC")
    return text


def common(folder):
    """客户端和服务端对末班站采用相同的边界断言"""
    for source in (HERE / "shared").glob("*.java"):
        (folder / source.name).write_bytes(source.read_bytes())


if __name__ == "__main__":
    if len(sys.argv) == 4 and sys.argv[3] == "client":
        destination = Path(sys.argv[2]) / "client-source"
        destination.mkdir(parents=True, exist_ok=True)
        common(destination)
        restore = HERE / "client/ReturnVisit.java"
        (destination / restore.name).write_bytes(restore.read_bytes())
        calculator(destination)
        route = HERE / "client/CreativeRoute.java"
        travel = route.read_text(encoding="utf-8")
        if sys.argv[1] == "1.18.2":
            travel = travel.replace(".performPrefixedCommand(", ".performCommand(")
        (destination / route.name).write_text(travel, encoding="utf-8")
        source = HERE / "client/ValleyVisit.java"
        code = client(sys.argv[1], source.read_text(encoding="utf-8"))
        (destination / source.name).write_text(code, encoding="utf-8")
        (destination / "SignalTrial.java").write_text(signal_trial(sys.argv[1]), encoding="utf-8")
    else:
        prepare(sys.argv[1], Path(sys.argv[2]))
        common(Path(sys.argv[2]) / "source")
