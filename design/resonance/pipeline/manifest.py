"""收集可选模块的入口与中英文名称，再统一写入 Fabric 文件"""
from pipeline.project import ENERGY, MINECRAFT, RELEASE

NAMESPACE = "sapphirelogic_resonance"
VERSION = RELEASE + "+" + MINECRAFT


class Addon:
    """新内容只需提交注册入口和译文，不必复制整份模组说明"""

    def __init__(self):
        """客户端与通用代码分开，避免服务端加载界面或模型"""
        self.main = []
        self.client = []
        self.chinese = {}
        self.english = {}

    def text(self, key, chinese, english):
        """两个模块不应悄悄覆盖彼此的语言键"""
        if key in self.chinese:
            raise ValueError("重复的语言键 " + key)
        self.chinese[key] = chinese
        self.english[key] = english

    def write(self, pack):
        """输出附加包的双语名称、依赖和入口"""
        folder = "assets/" + NAMESPACE + "/lang/"
        pack.write_json(folder + "zh_cn.json", self.chinese)
        pack.write_json(folder + "en_us.json", self.english)
        pack.write_json("sapphirelogic.challenges.json", {
            "required": True,
            "package": "dev.sapphirelogic.resonance.tools.worldgen.mixin",
            "compatibilityLevel": "JAVA_25",
            "mixins": ["ChallengeUseMixin", "ChallengePlacementMixin", "ChallengeExplosionMixin",
                       "ChallengePistonMixin", "ChallengeFlowMixin", "GuardianSpawnMixin", "GuardianJoinMixin",
                       "OldTemplateMixin", "OldFunctionMixin"],
            "injectors": {"defaultRequire": 1}
        })
        pack.write_json("sapphirelogic.guardian_bars.json", {
            "required": True,
            "package": "dev.sapphirelogic.resonance.tools.hud.mixin",
            "compatibilityLevel": "JAVA_25",
            "client": ["GuardianBarMixin", "ArenaHintMixin"],
            "injectors": {"defaultRequire": 1}
        })
        pack.write_json("fabric.mod.json", {
            "schemaVersion": 1, "id": NAMESPACE, "version": VERSION,
            "mixins": ["sapphirelogic.challenges.json", "sapphirelogic.guardian_bars.json"],
            "name": "SapphireLogic · The Resonance",
            "description": "Explore the Resonance, trade in sapphires and program a four-bit computer",
            "jars": [{"file": f"META-INF/jars/energy-{ENERGY}.jar"}],
            "environment": "*",
            "entrypoints": {
                "main": self.main,
                "client": self.client,
                "sapphirelogic:viewer": ["dev.sapphirelogic.resonance.tools.viewer.WorkshopViewer"],
                "sapphirelogic:handbook": ["dev.sapphirelogic.resonance.content.handbook.ResonanceGuide"],
                "sapphirelogic:jade_client": ["dev.sapphirelogic.resonance.tools.viewer.WorkshopOverlay"]
            },
            "depends": {"fabricloader": ">=0.20.1", "minecraft": MINECRAFT, "java": ">=25",
                        "fabric-api": "*", "sapphirelogic": ">=" + RELEASE, "team_reborn_energy": ">=" + ENERGY}
        })
