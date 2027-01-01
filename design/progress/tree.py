"""用同一棵进度树生成各版 Minecraft 对应的条件、图标和双语文字"""

NAMESPACE = "sapphirelogic:"
READER = "sapphirelogic_resonance:tape_reader"
ACTION = "action"


class Tree:
    """一张原版进度页，按父子关系排列节点，不要求玩家按固定顺序完成"""

    def __init__(self, game, background):
        """旧版使用复数目录和物品数组，26.4 的背景用纹理标识符"""
        self.legacy = game not in ("1.21.1", "26.4")
        self.background = "minecraft:gui/advancements/backgrounds/" + background
        if game != "26.4":
            self.background = "minecraft:textures/gui/advancements/backgrounds/" + background + ".png"
        self.folder = "data/sapphirelogic/advancement/"
        if self.legacy:
            self.folder = "data/sapphirelogic/advancements/"
        self.nodes = {}
        self.chinese = {}
        self.english = {}

    def add(self, name, parent, icon, title, description, criteria, frame="task", experience=0):
        """每个条件独立计数，玩家可以分多次收集物品或完成操作"""
        if name in self.nodes or "/" in name:
            raise ValueError("进度名重复或包含目录 " + name)
        if not criteria or (parent is not None and parent not in self.nodes):
            raise ValueError("缺少条件或父进度 " + name)
        display = {
            "title": self.text(name, "title", title),
            "description": self.text(name, "description", description),
            "icon": self.icon(icon),
            "frame": frame,
            "show_toast": parent is not None,
            "announce_to_chat": frame == "challenge"
        }
        requirements = []
        for condition in criteria:
            requirements.append([condition])
        entry = {"display": display, "criteria": criteria, "requirements": requirements}
        if parent is None:
            if self.nodes:
                raise ValueError("一张进度页只能有一个根节点")
            display["background"] = self.background
        else:
            entry["parent"] = NAMESPACE + parent
        if experience > 0:
            entry["rewards"] = {"experience": experience}
        self.nodes[name] = entry

    def collect(self, items):
        """逐件获得即可，已经放到地上的机器无需再拆回背包"""
        criteria = {}
        for item in items:
            match = item
            if self.legacy:
                match = [item]
            name = item.split(":")[1]
            criteria[name] = {
                "trigger": "minecraft:inventory_changed",
                "conditions": {"items": [{"items": match}]}
            }
        return criteria

    def icon(self, item):
        """原版在 1.21.1 已经把图标中的 item 改为 id"""
        if self.legacy:
            return {"item": item}
        return {"id": item}

    def text(self, name, field, translation):
        """两种语言都使用同一组翻译键，切换语言不会影响已完成的进度"""
        key = "advancements.sapphirelogic." + name + "." + field
        self.chinese[key] = translation[0]
        self.english[key] = translation[1]
        return {"translate": key}


def operation():
    """交叉铺线、装配和战斗胜利由服务端在操作成功后提交"""
    return {ACTION: {"trigger": "minecraft:impossible"}}
