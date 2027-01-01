"""把当前游戏版本的电路进度写入独立构建目录"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from progress.circuits import circuits


def write(path, content):
    """生成 UTF-8 文件，保留中文原文方便检查"""
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(content, ensure_ascii=False, indent=2)
    path.write_text(text + "\n", encoding="utf-8")


def export(game, output):
    """只清理这个任务上次生成的节点，防止已移除的进度继续混入成品"""
    tree = circuits(game)
    folder = output / tree.folder
    for previous in folder.glob("*.json"):
        if previous.stem not in tree.nodes:
            previous.unlink()
    for name, entry in tree.nodes.items():
        write(folder / (name + ".json"), entry)
    languages = output / "assets/sapphirelogic_progress/lang"
    write(languages / "zh_cn.json", tree.chinese)
    write(languages / "en_us.json", tree.english)


if __name__ == "__main__":
    export(sys.argv[1], Path(sys.argv[2]))
