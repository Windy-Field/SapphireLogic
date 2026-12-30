"""用本地安装包模拟上传、回读和公开，检查任何一版失败都会保留草稿"""
import json
import sys
from pathlib import Path

from distribution import release_files, validate
from archive_checks import require
from release import INSTALLERS, publish


class LocalDraft:
    """模拟本次发布的 Git 和 GitHub 命令，不执行外部程序"""

    def __init__(self, packages, fault):
        """准备真实包名和不同的故障场景"""
        self.packages = packages
        self.fault = fault
        self.uploaded = []
        self.downloaded = False
        self.published = False
        self.tag = ""

    def execute(self, command):
        """只接受预期的发布步骤，检查所有包必须先进入同一份草稿"""
        if command[:2] == ["git", "status"]:
            return ""
        if command[:2] == ["git", "rev-parse"]:
            return "local-commit"
        if command[:2] == ["gh", "api"]:
            if self.fault == "commit":
                return "another-commit"
            return "local-commit"
        require(command[:2] == ["gh", "release"], "不认识的发布步骤")
        action = command[2]
        if action == "create":
            self.create(command)
            return ""
        require(self.tag and self.tag == command[3], "发布过程中切换了标签")
        if action == "view":
            return self.view()
        if action == "download":
            self.download(Path(command[command.index("--dir") + 1]))
            return ""
        require(action == "edit" and "--draft=false" in command, "意外的远程修改")
        require(self.downloaded and not self.published, "公开操作应在回读之后且仅执行一次")
        self.published = True
        return "Local draft verified"

    def create(self, command):
        """检查两个版本同时进入一份草稿"""
        require("--draft" in command and not self.tag, "必须只创建一条发布草稿")
        self.tag = command[3]
        for argument in command:
            if argument.endswith(".jar"):
                self.uploaded.append(Path(argument))
        require(self.packages == self.uploaded, "上传的包与检查清单不一致")

    def view(self):
        """模拟少传附件、上传尚未完成和大小异常"""
        assets = []
        for path in self.uploaded:
            assets.append({"name": path.name, "size": path.stat().st_size, "state": "uploaded"})
        if self.fault == "missing":
            assets.pop()
        if self.fault == "unfinished":
            assets[0]["state"] = "open"
        if self.fault == "small":
            assets[0]["size"] = 1
        return json.dumps({"isDraft": True, "tagName": self.tag, "targetCommitish": "local-commit", "assets": assets})

    def download(self, folder):
        """用长度不变的坏文件检验逐字节检查"""
        for path in self.uploaded:
            content = path.read_bytes()
            if self.fault == "corrupt" and path == self.uploaded[0]:
                content = b"!" + content[1:]
            (folder / path.name).write_bytes(content)
        self.downloaded = True


def check_draft(version, packages, fault):
    """校验成功路径以及各类故障下的可见性"""
    draft = LocalDraft(packages, fault)
    try:
        publish(version, packages, Path("Notes.md"), draft.execute)
    except ValueError:
        if not fault or draft.published:
            raise
        return
    require(draft.published and not fault, "未拦截发布故障 " + fault)


def reject_local(version, paths):
    """少包、重复包和额外文件都不能通过本地检查"""
    try:
        validate(version, paths)
    except ValueError:
        return
    raise ValueError("残缺的本地安装包清单通过了检查")


def main(version):
    """从同步完成的成品目录取样，不读取缓存中的中间包"""
    packages = release_files(version, INSTALLERS)
    reject_local(version, packages[1:])
    reject_local(version, packages[:-1])
    reject_local(version, packages + [packages[0]])
    reject_local(version, packages + [Path("old.jar")])
    for fault in ("", "commit", "missing", "unfinished", "small", "corrupt"):
        check_draft(version, packages, fault)
    print("Local release checks passed")


if __name__ == "__main__":
    main(sys.argv[1])
