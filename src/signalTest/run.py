"""独立运行实际服务器时序测试，默认不向常规构建和发布包添加测试代码"""
from pathlib import Path
import argparse
import os
import subprocess
import sys

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]
sys.path.insert(0, str(HERE / "report"))
from readings import VERSIONS


def measure(version, options):
    """相同版本串行构建和测试，使用项目原有的 JDK 与 Gradle 包装器"""
    project = PROJECT
    if version != "26.4":
        project = PROJECT / "versions" / version
    executable = "gradlew"
    if os.name == "nt":
        executable = "gradlew.bat"
    task = [str(PROJECT / executable), "-p", str(project), "-I", str(HERE / "lab.gradle")]
    task.extend(["--console=plain", "check", "runServer"])
    if options.offline:
        task.append("--offline")
    suite = "full"
    if options.quick:
        suite = "quick"
    if options.load:
        suite = "load"
    task.append("-PsignalSuite=" + suite)
    print("开始采样", version, suite, flush=True)
    subprocess.run(task, cwd=PROJECT, check=True)


def main():
    """可以复核已有记录，也可以按指定版本重新采样。严格模式会对观察到的异常返回非零状态"""
    parser = argparse.ArgumentParser()
    parser.add_argument("--versions", nargs="+", choices=VERSIONS, default=VERSIONS)
    groups = parser.add_mutually_exclusive_group()
    groups.add_argument("--quick", action="store_true")
    groups.add_argument("--load", action="store_true")
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--report-only", action="store_true")
    parser.add_argument("--strict", action="store_true")
    args = parser.parse_args()
    if not args.report_only:
        for version in args.versions:
            measure(version, args)
    analyzer = "build.py"
    if args.load:
        analyzer = "load.py"
    report = [sys.executable, "-B", str(HERE / "report" / analyzer), "--versions"]
    report.extend(args.versions)
    if args.quick:
        report.append("--quick")
    if args.strict:
        report.append("--strict")
    result = subprocess.run(report, cwd=PROJECT)
    return result.returncode


if __name__ == "__main__":
    sys.exit(main())
