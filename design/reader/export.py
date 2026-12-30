"""一次定义读带机的外观和配方，按目标版本写入电路模组的独立资源目录"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from reader import resources


class ReaderPack:
    """读带机没有维度内容，两个版本从同一个电路包读取其资源"""

    def __init__(self, version):
        """1.21.1 已使用单数目录，26.4 再改用新版物品模型和配方格式"""
        self.current = version == "26.4"
        self.plural = not self.current and version != "1.21.1"
        self.files = {}
        self.chinese = {}
        self.english = {}

    def text(self, key, chinese, english):
        """界面文字继续使用原有语言键，已有资源包不需要修改"""
        self.chinese[key] = chinese
        self.english[key] = english

    def write_json(self, path, content):
        """图像共用同一张原图，只适配变更过的文件格式"""
        if not self.current:
            if path.startswith(resources.ASSETS + "items/"):
                return
            if "/recipe/" in path:
                self.legacy_recipe(content)
            if "/loot_table/" in path:
                pool = content["pools"][0]
                pool["conditions"] = [{"condition": pool.pop("condition")["type"]}]
        if self.plural:
            if "/advancement/" in path:
                predicate = content["criteria"]["contact"]["conditions"]["items"][0]
                predicate["items"] = [predicate["items"]]
            for folder in ("recipe", "advancement", "loot_table", "tags/item"):
                path = path.replace("/" + folder + "/", "/" + folder + "s/")
        text = json.dumps(content, ensure_ascii=False, indent=2)
        self.files[path] = (text + "\n").encode("utf-8")

    def legacy_recipe(self, recipe):
        """旧版用对象区分物品和标签，1.20.1 以前的产物还使用 item 键"""
        keys = recipe["key"]
        for letter, value in keys.items():
            if value.startswith("#"):
                keys[letter] = {"tag": value[1:]}
            else:
                keys[letter] = {"item": value}
        if self.plural:
            recipe["result"] = {"item": resources.READER, "count": 1}

    def export(self, output):
        """输出机身、纸带、双语界面、工具掉落和解锁进度"""
        resources.register(self)
        if not self.current:
            self.write_json(resources.ASSETS + "models/item/tape_reader.json", {
                "parent": resources.TEXTURE + "preview"
            })
        self.write_json(resources.ASSETS + "lang/zh_cn.json", self.chinese)
        self.write_json(resources.ASSETS + "lang/en_us.json", self.english)
        for name, content in self.files.items():
            target = output / name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(content)


if __name__ == "__main__":
    ReaderPack(sys.argv[1]).export(Path(sys.argv[2]))
