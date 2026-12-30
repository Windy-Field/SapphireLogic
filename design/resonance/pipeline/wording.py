"""检查玩家实际看到的名称、提示、标牌和手记，保留资源 ID 中的点号"""
import json
import re

COMMAND_TEXT = re.compile(r'"text"\s*:\s*"([^"]*)"')


def check_line(text, source):
    """每一行单独检查，标牌的空行和其他标点不受影响"""
    for line in text.splitlines():
        if line.strip().endswith(("。", ".")):
            raise ValueError(f"{source} 的提示末尾有句号：{line}")


def check_labels(contents, source):
    """配方和掉落物的提示可能藏在多层组件里"""
    if isinstance(contents, list):
        for entry in contents:
            check_labels(entry, source)
    if not isinstance(contents, dict):
        return
    for key, value in contents.items():
        if key in ("text", "title", "description") and isinstance(value, str):
            check_line(value, source)
        if key in ("pages", "messages") and isinstance(value, list):
            for line in value:
                if isinstance(line, str):
                    check_line(line, source)
        if isinstance(value, (list, dict)):
            check_labels(value, source)


def check_messages(archive, path):
    """校验最终资源里会显示给玩家的文本，不检查命令内部的存档变量"""
    if path.endswith(".mcfunction"):
        text = archive.read(path).decode("utf-8")
        for message in COMMAND_TEXT.findall(text):
            check_line(message, path)
    elif "/lang/" in path and path.endswith(".json"):
        for key, text in json.loads(archive.read(path)).items():
            check_line(text, key)
    elif "/loot_table/" in path or path in ("pack.mcmeta", "fabric.mod.json"):
        if not path.endswith("/"):
            check_labels(json.loads(archive.read(path)), path)
