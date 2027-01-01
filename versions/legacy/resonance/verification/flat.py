"""只给独立游戏测试的平坦预设添加正式维度，测试文件不会进入安装包"""
from pathlib import Path
import json
import sys


def preset(folder):
    """原版测试服务器忽略额外维度，在它读取的测试预设内直接引用同一份配置"""
    dimension = folder / "resources/data/sapphirelogic/dimension/resonance.json"
    valley = json.loads(dimension.read_text(encoding="utf-8"))
    layers = [{"block": "minecraft:bedrock", "height": 1},
              {"block": "minecraft:stone", "height": 2}, {"block": "minecraft:grass_block", "height": 1}]
    settings = {"biome": "minecraft:plains", "structure_overrides": [], "layers": layers}
    overworld = {"type": "minecraft:overworld", "generator": {"type": "minecraft:flat", "settings": settings}}
    result = {"dimensions": {"minecraft:overworld": overworld, "sapphirelogic:resonance": valley}}
    path = folder / "verification/preset/data/minecraft/worldgen/world_preset/flat.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(result, indent=2), encoding="utf-8")


if __name__ == "__main__":
    preset(Path(sys.argv[1]))
