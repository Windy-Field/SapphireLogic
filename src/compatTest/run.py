"""按模组编号选择 26.4 联动测试依赖，每个场景使用独立的新世界"""
import argparse
import json
import os
from pathlib import Path
import subprocess
from zipfile import ZipFile

PROJECT = Path(__file__).resolve().parents[2]
VERSION = "26.4"
LANGUAGES = ("en_us", "zh_cn")
GAME_OPTIONS = (
    "guiScale:2", "pauseOnLostFocus:false", "tutorialStep:none",
    "onboardAccessibility:true", "renderDistance:6", "simulationDistance:6"
)
OUTPUT = PROJECT / "build/compat" / VERSION
GRADLE_SCRIPT = PROJECT / "design/resonance/verification/court.gradle"
JEI = ("jei", "mezz_config")
REI = ("roughlyenoughitems", "architectury", "cloth-config")
POWER = ("techreborn", "energizedpower")
CASES = {
    "none": ("ViewerAlone", ()),
    "jade": ("ViewerJade", ("jade",)),
    "memory": ("MemoryBench", ()),
    "world": ("WorldText", ()),
    "jei": ("ViewerJei", JEI),
    "extension": ("ViewerExtension", JEI),
    "rei": ("ViewerRei", REI),
    "emi": ("ViewerEmi", ("emi",)),
    "power": ("PowerBoth", POWER),
    "mill": ("DriveMaterials", ("techreborn",)),
    "resonator": ("ResonatorMaterials", ("techreborn",)),
    "mixed": ("ViewerFull", JEI + POWER + ("jade",)),
    "album": ("ViewerAlbum", JEI + ("jade",)),
    "album-rei": ("ViewerAlbumRei", REI + ("jade",)),
    "album-emi": ("ViewerAlbumEmi", ("emi", "jade"))
}
COMBINED_ONLY = ("world", "power", "mixed", "album", "album-rei", "album-emi", "mill", "resonator")


def find_mods(folder, required):
    """从用户指定的测试目录按模组 ID 找文件，拒绝用两个版本测试同一个模组"""
    if not required:
        return []
    selected = {}
    for file in folder.glob("*.jar"):
        with ZipFile(file) as archive:
            if "fabric.mod.json" not in archive.namelist():
                continue
            info = json.loads(archive.read("fabric.mod.json"))
        name = info["id"]
        if name not in required:
            continue
        if name in selected:
            raise ValueError("同一模组有多个版本 " + name)
        selected[name] = str(file.resolve())
    paths = []
    for name in required:
        if name not in selected:
            raise FileNotFoundError(f"{folder} 缺少测试模组 {name}")
        paths.append(selected[name])
    return paths


def command(options, plan, mods):
    """组装本地 Gradle 参数，只让测试客户端加载指定模组"""
    wrapper = PROJECT / "gradlew"
    if os.name == "nt":
        wrapper = PROJECT / "gradlew.bat"
    args = [str(wrapper), "--console=plain", "-I", str(GRADLE_SCRIPT)]
    if options.offline:
        args.append("--offline")
    args.extend(["runClient", "-PtestEdition", "-Pedition=" + options.edition, "-PvaleLife=" + plan])
    args.append("-PcompatLanguage=" + options.language)
    if mods:
        args.append("-PcompatMods=" + os.pathsep.join(mods))
    return args


def run_case(options, case, env):
    """确认目标版别支持该场景，保留完整日志和实际加载的依赖清单"""
    plan, required = CASES[case]
    if options.edition == "basic" and case in COMBINED_ONLY:
        raise ValueError(case + " 需要组合版")
    if options.jade and "jade" not in required:
        if case == "none":
            raise ValueError("无插件场景不能额外加载 Jade")
        required = required + ("jade",)
        plan = plan + "WithJade"
    mods = find_mods(options.mods, required)
    folder = OUTPUT / options.edition.capitalize() / options.language
    report = folder / (plan + ".log")
    # 只初始化本次试验专用的客户端目录，不接触玩家原来的选项
    game = folder / plan / "game"
    game.mkdir(parents=True, exist_ok=True)
    settings = "\n".join(GAME_OPTIONS) + "\nlang:" + options.language + "\n"
    (game / "options.txt").write_text(settings, encoding="utf-8")
    print("运行", plan, "日志", report, flush=True)
    with report.open("w", encoding="utf-8") as log:
        for file in mods:
            print(file, file=log)
        log.flush()
        subprocess.run(command(options, plan, mods), cwd=PROJECT, env=env,
                       stdout=log, stderr=subprocess.STDOUT, check=True)
    result = report.read_text(encoding="utf-8", errors="replace")
    if "VALLEY FINISHED failures=0" not in result:
        raise RuntimeError("游戏没有返回成功结果 " + str(report))
    if "COMPAT LANGUAGE " + options.language not in result:
        raise RuntimeError("客户端没有使用指定语言 " + str(report))
    for name in required:
        if "- " + name + " " not in result:
            raise RuntimeError("客户端没有加载 " + name)
    print("通过", plan, flush=True)


def main():
    """按输入顺序运行，避免不同客户端同时占用同一份安装包"""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cases", nargs="+", choices=CASES)
    parser.add_argument("--mods", type=Path, default=OUTPUT / "mods")
    parser.add_argument("--edition", choices=("combined", "basic"), default="combined")
    parser.add_argument("--jade", action="store_true", help="在指定场景中同时加载 Jade")
    parser.add_argument("--language", choices=LANGUAGES, default="en_us", help="设置测试客户端的界面语言")
    parser.add_argument("--offline", action="store_true")
    options = parser.parse_args()
    env = os.environ.copy()
    jdk = PROJECT / ".tools/jdk-25"
    if jdk.is_dir():
        env["JAVA_HOME"] = str(jdk)
    for case in options.cases:
        run_case(options, case, env)


if __name__ == "__main__":
    main()
