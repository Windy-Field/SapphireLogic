"""世界生成器与 Gradle 共用项目版本和目标游戏版本"""
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[3]


def versions():
    """读取构建属性，不让安装包名称、依赖声明和资源生成器各写一份版本号"""
    settings = {}
    for line in (PROJECT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        key, separator, value = line.partition("=")
        if separator and key in ("version", "minecraft_version", "reborn_energy_version"):
            settings[key] = value.strip()
    return settings


BUILD = versions()
MINECRAFT = BUILD["minecraft_version"]
RELEASE = BUILD["version"]
ENERGY = BUILD["reborn_energy_version"]
