"""从同一批 Java 模块取出中英文名称、配方和解锁进度"""
import json

from pipeline.manifest import NAMESPACE


def read(pack):
    """只读取构建目录中的附加模组数据，防止把本体的配方打进附加包"""
    directory = pack.folder / "catalog"
    labels = directory / "blocks.json"
    if not labels.exists():
        raise FileNotFoundError("请先运行 gradlew generateValeCatalog")
    blocks = json.loads(labels.read_text(encoding="utf-8"))
    materials = json.loads((directory / "items.json").read_text(encoding="utf-8"))
    pack.addon.main.append("dev.sapphirelogic.resonance.tools.content.ValleyBlocks")
    for name, names in materials.items():
        pack.addon.text(f"item.{NAMESPACE}.{name}", names["zh_cn"], names["en_us"])
    for name, names in blocks.items():
        pack.addon.text(f"block.{NAMESPACE}.{name}", names["zh_cn"], names["en_us"])
    # 查看器的分类名称直接沿用机器名称，改名时只需要改 Java 模块
    processors = json.loads((directory / "processors.json").read_text(encoding="utf-8"))
    for name, terms in processors.items():
        pack.addon.text("emi.category.sapphirelogic." + name, terms["zh_cn"], terms["en_us"])
    descriptions = json.loads((directory / "lore.json").read_text(encoding="utf-8"))
    for key, description in descriptions.items():
        pack.addon.text(key, description["zh_cn"], description["en_us"])
    data = directory / "data" / NAMESPACE
    for path in sorted(data.rglob("*.json")):
        key = path.relative_to(directory).as_posix()
        pack.write_json(key, json.loads(path.read_text(encoding="utf-8")))
    return blocks


def check_models(pack, blocks):
    """每个可放置物都要有背包模型、方块外观和拆除掉落"""
    assets = f"assets/{NAMESPACE}/"
    for name in blocks:
        for folder in ("items", "blockstates"):
            path = f"{assets}{folder}/{name}.json"
            if path not in pack.files:
                raise ValueError("模块缺少模型资源 " + path)
        if f"data/{NAMESPACE}/loot_table/blocks/{name}.json" not in pack.files:
            raise ValueError("模块缺少采集规则 " + name)
