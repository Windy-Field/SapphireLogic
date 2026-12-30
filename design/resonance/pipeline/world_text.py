"""为告示牌、提示和手记生成原版文本组件，独立数据包可使用内置的中文原文"""
import json

from pipeline.wording import check_line


class WorldText:
    """按用途管理一组语言键，结构文件和客户端语言表共用同一份内容"""

    def __init__(self, section):
        """结构也用于独立预览，因此保留原有的主模组命名空间"""
        self.prefix = section + ".sapphirelogic."
        self.labels = {}

    def line(self, name, chinese, english):
        """每次返回一个新组件，让同一句话在不同位置使用各自的颜色"""
        key = self.prefix + name
        pair = (chinese, english)
        if key in self.labels and self.labels[key] != pair:
            raise ValueError("同一语言键对应了不同的文字 " + key)
        check_line(chinese, key)
        check_line(english, key)
        self.labels[key] = pair
        return {"translate": key, "fallback": chinese}

    def lines(self, name, pairs):
        """按原顺序给标牌的每行或书中的每页编号"""
        result = []
        for number, pair in enumerate(pairs, start=1):
            chinese, english = pair
            key = name + "." + str(number)
            result.append(self.line(key, chinese, english))
        return result

    def register(self, addon):
        """生成完全部地点后，一次性提交双语名称"""
        for key, pair in self.labels.items():
            chinese, english = pair
            addon.text(key, chinese, english)


SIGNS = WorldText("sign")
STORIES = WorldText("story")
NOTICES = WorldText("notice")


def notice(name, chinese, english, color="aqua"):
    """把标题、聊天提示或动作栏文字写成原版命令可以直接读取的组件"""
    label = NOTICES.line(name, chinese, english)
    label["color"] = color
    return json.dumps(label, ensure_ascii=False, separators=(",", ":"))
