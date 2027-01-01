"""在本机运行两个隔离的 26.4 游戏客户端，核对各自收到的菜单和守卫消息"""
import argparse
import os
from pathlib import Path
import re
import subprocess
import sys
import time

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
OUTPUT = ROOT / "build" / "verification" / "multiplayer"
SEED = 1417
READY = re.compile(r"PARTY LINK listening 127[.]0[.]0[.]1:(\d+)")
RECEIVED = re.compile(r"PARTY LINK received ([DRU]) ([0-9a-f-]{36}) ")
OPENED = re.compile(r"PARTY LINK open ([DRU]) ([0-9a-f-]{36})")


class Pair:
    """统一选择两端的版本、种子和日志目录，两个进程各自加载真实安装包"""

    def __init__(self, edition):
        """每次使用一个新目录，不依赖上次保存的世界和日志"""
        self.edition = edition
        self.suffix = str(time.time_ns())
        self.folder = OUTPUT / ("link-" + edition + "-" + self.suffix)
        self.folder.mkdir(parents=True)
        self.host = self.folder / "host.log"
        self.guest = self.folder / "guest.log"

    def run(self):
        """先等房主在回环地址上准备好，再把它的临时端口交给英文客户端"""
        print("本次联机日志", self.folder, flush=True)
        host_command = self.command("PartyHost", "zh_cn")
        with self.host.open("wb") as log:
            host = subprocess.Popen(host_command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
            try:
                port = self.wait_for_port(host)
                guest_code = self.visit(port)
            finally:
                # 两个测试模组都有自己的退出时限，房主结束后再检查日志是否完整
                host_code = host.wait()
        if host_code != 0 or guest_code != 0:
            raise RuntimeError("客户端运行失败，请查看本次目录下的 host.log 和 guest.log")
        self.compare()

    def visit(self, port):
        """只向访客传递端口，目标地址始终由测试模组固定在本机"""
        command = self.command("PartyGuest", "en_us")
        command.append("-PpartyPort=" + str(port))
        print("房主已就绪，启动英文访客", flush=True)
        with self.guest.open("wb") as log:
            result = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
        return result.returncode

    def compare(self):
        """两边都要看到另一人的操作。组合版还需确认同一台守卫的来报和开甲"""
        host = self.host.read_text(encoding="utf-8", errors="replace")
        guest = self.guest.read_text(encoding="utf-8", errors="replace")
        require(host, "PARTY LINK host saw both punches, playback and speed")
        require(guest, "PARTY LINK guest saw both punches, playback and speed")
        require(host, "PARTY LINK shared tape code=129 period=20 operator=guest")
        require(host, "PARTY LINK separate inventories verified")
        require(host, "VALLEY FINISHED failures=0")
        require(guest, "VALLEY FINISHED failures=0")
        if self.edition == "combined":
            first = message(host)
            second = message(guest)
            if first != second:
                raise RuntimeError("两端收到的守卫编号或呼号不同")
            require(host, "PARTY LINK locked four guided missiles")
            require(guest, "PARTY LINK locked four guided missiles")
            require(guest, "PARTY LINK guest pressed")
            print("双方收到相同来报并看到开甲", first[0], first[1])
        print(self.edition, "两台客户端的共享读带、分别装配和进度归属检查通过")

    def command(self, role, language):
        """沿用项目的测试客户端，独立语言目录可以让两个实例同时运行"""
        wrapper = ROOT / "gradlew"
        if os.name == "nt":
            wrapper = ROOT / "gradlew.bat"
        return [
            str(wrapper), "--offline", "--console=plain", "-I", str(HERE / "court.gradle"),
            "runClient", "-PtestEdition", "-Pedition=" + self.edition, "-PcourtBackground",
            "-PcourtSeed=" + str(SEED), "-PcompatLanguage=" + language,
            "-PvaleLife=" + role + self.suffix
        ]

    def wait_for_port(self, host):
        """只读本次房主写出的新日志，避免误连历史记录中的端口"""
        with self.host.open("r", encoding="utf-8", errors="replace") as log:
            while host.poll() is None:
                line = log.readline()
                if not line:
                    time.sleep(0.25)
                    continue
                ready = READY.search(line)
                if ready:
                    return int(ready.group(1))
        raise RuntimeError("房主在开始监听前退出，请查看 host.log")


def require(log, marker):
    """不能将客户端正常退出当成已收到正确的网络消息"""
    if marker not in log:
        raise RuntimeError("缺少联机记录 " + marker)


def message(log):
    """从客户端记录读取呼号和守卫编号，确认开甲的是原来的那台机器"""
    received = RECEIVED.search(log)
    opened = OPENED.search(log)
    if not received or not opened or received.groups() != opened.groups():
        raise RuntimeError("来报和开甲记录不匹配")
    return received.groups()


def main():
    """默认检查组合版，加上 --edition basic 可以只检查基础电路设备"""
    parser = argparse.ArgumentParser()
    parser.add_argument("--edition", choices=("basic", "combined"), default="combined")
    options = parser.parse_args()
    try:
        Pair(options.edition).run()
        return 0
    except (OSError, RuntimeError) as error:
        print(error, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
