"""生成可直接装进新测试世界的独立数据包，使用 Python 标准库"""
import json
import sys

from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from progress import resonance
from pipeline.project import MINECRAFT
from pipeline.arrival import departure
from creatures.coat import materials
from buildings.district import District
from buildings.survey import export_landmarks
from computer.assembly import export_machine
from creatures import fauna
from machine import works
from pipeline.manifest import Addon
from pipeline.world_text import NOTICES, SIGNS, STORIES
from pipeline import catalog
from worldgen import flowers, sanctuaries
from worldgen.terrain import build_terrain
from worldgen.distribution import Sites
from buildings.vale import export_vale
from worldgen.villages import village
from worldgen import preview
from buildings import altar, waterworks
from treasure import install


class Pack:
    """集中管理路径和数据版本，生成内容全部留在 build 下"""

    def __init__(self, with_logic=True):
        """建立输出目录并声明 26.4 使用的数据包格式"""
        root = Path(__file__).resolve().parents[2]
        self.folder = root / "build" / "resonance"
        self.folder.mkdir(parents=True, exist_ok=True)
        self.with_logic = with_logic
        self.startup = []
        self.tags = {}
        self.species = []
        self.sites = Sites()
        self.addon = None
        self.files = {}
        self.filename = "Resonance-26.4.zip"
        title = "SapphireLogic | 谐振界 · 十三号潮汐站与回声谷 | 26.4"
        if not with_logic:
            self.filename = "EchoVale-Vanilla-26.4.zip"
            title = "回声谷 | Echo Vale | Vanilla 26.4"
        self.write_json("pack.mcmeta", {"pack": {
            "description": title,
            "min_format": [129, 0], "max_format": [129, 0]
        }})

    def append_tag(self, namespace, kind, name, entry):
        """多个内容模块可以向同一原版标签追加方块，最后一起写入"""
        path = f"data/{namespace}/tags/{kind}/{name}.json"
        if path not in self.tags:
            self.tags[path] = []
        values = self.tags[path]
        if entry not in values:
            values.append(entry)

    def on_load(self, name):
        """各模块只提交自己的启动函数，最终只输出一次原版加载标签"""
        if name not in self.startup:
            self.startup.append(name)

    def json(self, name, contents):
        """为自定义注册项补全命名空间"""
        self.write_json("data/sapphirelogic/" + name + ".json", contents)

    def write_json(self, path, contents):
        """把中文编码为无字节序标记的 UTF-8"""
        text = json.dumps(contents, ensure_ascii=False, indent=2)
        encoded = text.encode("utf-8")
        if path in self.files and self.files[path] != encoded:
            raise ValueError("多个模块写入了不同内容 " + path)
        self.files[path] = encoded

    def export(self):
        """重新打包，不混入上一次生成的文件"""
        for path, entries in self.tags.items():
            self.write_json(path, {"replace": False, "values": entries})
        self.write_json("data/minecraft/tags/function/load.json", {"replace": False, "values": self.startup})
        output = self.folder / self.filename
        with ZipFile(output, "w", ZIP_DEFLATED) as archive:
            for path, content in self.files.items():
                archive.writestr(path, content)
        print(output)


def generate(pack):
    """共用陆地和返回命令，带蓝晶逻辑时再添加空中站"""
    build_terrain(pack)
    if not pack.addon:
        preview.configure(pack)
    departure(pack)
    install.export(pack)
    valley = export_vale(pack)
    village(pack, valley)
    export_landmarks(pack)
    if pack.with_logic:
        station = District(pack)
        station.build()
        export_machine(pack)
    pack.sites.export(pack)
    if pack.addon:
        for group in (SIGNS, STORIES, NOTICES):
            group.register(pack.addon)
        resonance.register(pack, MINECRAFT)
        pack.addon.write(pack)
    pack.export()


def main():
    """原版、基础模组和附加模组各自产出独立资源"""
    generate(Pack(False))
    generate(Pack(True))
    if "--addon" in sys.argv:
        wilds = Pack(True)
        wilds.filename = "Resonance-Resources.zip"
        wilds.addon = Addon()
        modules = catalog.read(wilds)
        flowers.write(wilds)
        fauna.register(wilds, wilds.addon)
        works.register(wilds)
        waterworks.export(wilds)
        altar.register(wilds)
        sanctuaries.register(wilds)
        materials(wilds)
        catalog.check_models(wilds, modules)
        generate(wilds)


if __name__ == "__main__":
    main()
