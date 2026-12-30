"""构建和发布共用同一份游戏版本清单，不允许缺包或混入旧版本"""
import json
import sys
from pathlib import Path
from zipfile import ZipFile

from archive_checks import require
from inspect_jar import check_edition

ROOT = Path(__file__).resolve().parents[1]
MATRIX = ROOT / "packaging" / "versions.json"


def expected_archives(version):
    """按版别和游戏版本排出文件名，发布顺序也遵循这张表"""
    matrix = json.loads(MATRIX.read_text(encoding="utf-8"))
    expected = {}
    for edition in ("basic", "combined"):
        games = matrix[edition]
        require(games and len(games) == len(set(games)), "版本清单为空或重复 " + edition)
        for game in games:
            name = f"sapphirelogic-{edition}-{version}+{game}.jar"
            expected[name] = (edition, game)
    return expected


def common_files(archive):
    """版别说明和内嵌模组允许不同，其他类、配方、贴图和配置都应一致"""
    names = set()
    for name in archive.namelist():
        if name.endswith("/") or name == "fabric.mod.json" or name.startswith("META-INF/jars/"):
            continue
        names.add(name)
    return names


def compare_circuits(basic, combined):
    """阻止旧电路包和新谐振界意外拼成同一版号"""
    with ZipFile(basic) as first, ZipFile(combined) as second:
        shared = common_files(first)
        require(shared == common_files(second), "基础版与组合版共用文件清单不一致")
        for path in shared:
            require(first.read(path) == second.read(path), "两版电路文件不一致 " + path)


def validate(version, paths):
    """既检查文件名也打开文件核对声明，不能拿另一版改名充数"""
    expected = expected_archives(version)
    actual = {}
    for path in paths:
        require(path.name not in actual, "重复安装包 " + path.name)
        require(path.name in expected, "多余安装包 " + path.name)
        actual[path.name] = path
    for name in expected:
        require(name in actual, "缺少安装包 " + name)
    packages = []
    basic = {}
    for name, (edition, game) in expected.items():
        path = actual[name]
        require(path.is_file(), "缺少安装包 " + name)
        check_edition(path, edition, version, game)
        if edition == "basic":
            basic[game] = path
        else:
            require(game in basic, "组合版缺少同版本基础版 " + game)
            compare_circuits(basic[game], path)
        packages.append(path)
        print("EDITION OK", path.name)
    return packages


def release_files(version, folder):
    """只允许从本次构建的两个独立目录选取安装包"""
    paths = []
    for path in folder.rglob("*.jar"):
        edition = path.parent.name
        require(path.parent.parent == folder, "安装目录层级错误 " + str(path))
        require(path.name.startswith("sapphirelogic-" + edition + "-"), "安装包放错目录 " + str(path))
        paths.append(path)
    return validate(version, paths)


if __name__ == "__main__":
    files = []
    for argument in sys.argv[2:]:
        files.append(Path(argument))
    validate(sys.argv[1], files)
