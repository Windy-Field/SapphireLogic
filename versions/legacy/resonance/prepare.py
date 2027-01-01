"""按目标游戏版本将共用的谐振界源码和少量接口差异合成到本版构建目录"""
from pathlib import Path
import sys

import common
import creatures
import machines
import worlds
import render
import drawing
import gui
import java17
import classic
import early
import caves

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[2]
ORIGINAL = PROJECT / "design/resonance/addon"
PACKAGE = "dev/sapphirelogic/resonance/"


class Target:
    """版本表决定接口和源码覆盖顺序，内容清单仍使用同一份原始定义"""

    def __init__(self, version):
        """越靠后的目录越具体，某个版本可以单独覆盖一个类"""
        self.version = version
        self.java17 = version != "1.21.1"
        self.classic = version in ("1.19.4", "1.19.2", "1.18.2")
        self.early = version in ("1.19.2", "1.18.2")
        self.caves = version == "1.18.2"
        self.folders = [ORIGINAL, HERE / "shared"]
        if self.java17:
            self.folders.append(HERE / "java17")
        if self.classic:
            self.folders.append(HERE / "classic")
        if self.early:
            self.folders.append(HERE / "early")
        self.folders.append(HERE / version)
        self.output = PROJECT / "versions" / version / "build/resonance/src"

    def prepare(self):
        """生成文件只在 build 内更新，删除已经没有源文件的上次生成结果"""
        paths = {}
        for folder in self.folders:
            for source in folder.rglob("*.java"):
                if self.early and source.stem == "ClockHandAccess":
                    continue
                if source.stem in worlds.MODERN_UPGRADES:
                    continue
                relative = source.relative_to(folder)
                paths[relative] = source
        for relative, source in paths.items():
            content = source.read_text(encoding="utf-8")
            if source.is_relative_to(HERE / self.version):
                text = content
            else:
                text = self.convert(source.stem, content)
            path = self.output / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            if not path.exists() or path.read_text(encoding="utf-8") != text:
                path.write_text(text, encoding="utf-8")
        for path in self.output.rglob("*.java"):
            if path.relative_to(self.output) not in paths:
                path.unlink()
        print("Resonance", self.version, len(paths), "sources")

    def convert(self, name, text):
        """先对齐同义名称，再按目标版本处理有行为差异的接口"""
        text = text.replace("Identifier", "ResourceLocation")
        text = text.replace("EntityTypes", "EntityType")
        text = text.replace("EntitySpawnReason", "MobSpawnType")
        text = text.replace(".getFirst()", ".get(0)")
        text = text.replace(".isClientSide()", ".isClientSide")
        if self.java17:
            text = text.replace("Math.TAU", "(Math.PI * 2)")
            text = text.replace("Math.clamp(", "net.minecraft.util.Mth.clamp(")
            text = text.replace("positions.removeLast()", "positions.remove(positions.size() - 1)")
            text = text.replace("arrivals.removeLast()", "arrivals.remove(arrivals.size() - 1)")
        text = common.rename(text)
        text = common.storage(self, text)
        text = common.events(text)
        text = text.replace("route.get(0)", "route.getFirst()")
        text = creatures.creatures(self, name, text)
        text = machines.prepare(self, name, text)
        text = worlds.prepare(self, name, text)
        text = render.convert(self, name, text)
        text = drawing.adapt(self, name, text)
        text = gui.adapt(self, name, text)
        if self.java17:
            text = java17.convert(self, name, text)
        if self.classic:
            text = classic.convert(self, name, text)
        if self.early:
            text = early.convert(name, text)
        if self.caves:
            text = caves.convert(name, text)
        if name in ("Family", "LiftCar", "ClockHand"):
            text = creatures.builder(self, text)
        return text


if __name__ == "__main__":
    Target(sys.argv[1]).prepare()
