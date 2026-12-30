"""检查远处批量地形变化是否改变同一台检测器的第二个脉冲"""
import argparse
import csv
import json
import sys
from zipfile import ZipFile, ZIP_DEFLATED

from readings import Run, RESULTS, VERSIONS, DIRECTIONS

CASES = {
    "quiet": "无地形改动",
    "outside": "偏离投影，同刻先放 256 块",
    "settled": "对齐投影，提前 3 刻放 256 块",
    "earlier": "对齐投影，提前 1 刻放 256 块",
    "single": "对齐投影，同刻先放 1 块",
    "eight": "对齐投影，同刻先放 8 块",
    "all": "对齐投影，同刻先放 256 块",
    "after": "对齐投影，触发后同刻放 256 块"
}
FOLDER = RESULTS / "load"


def verify_offsets(run):
    """核对水平投影，包含不同高度的全部原点，防止旁置石块落到相邻板投影里"""
    transforms = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
    records = run.boards["layout_edge_quiet"]
    for front in DIRECTIONS:
        dx, dz = transforms[front]
        covered = set()
        outside = set()
        for key in records:
            if key[0] != front:
                continue
            x, y, z = key[1]
            outside.add((x + 2 * dx, z + 2 * dz))
            for along in range(-2, 2):
                for lane in range(-1, 3):
                    covered.add((x + dx * along - dz * lane, z + dz * along + dx * lane))
        run.check(not outside.intersection(covered), "对照点落在电路范围内", front)


def measure(run, name):
    """三个脉冲具有相同输入，首尾应当一致。把第二个脉冲和未改动版本的同一位置配对"""
    before = run.boards["layout_edge_quiet"]
    measured = run.boards[name]
    changed = 0
    gained = 0
    lost = 0
    matches = 0
    example = None
    for key, traces in measured.items():
        data = traces["output"]
        run.check(traces["source"] == before[key]["source"], "激励变动", key)
        run.check(data[3] == data[35] == before[key]["output"][3], "前后两次输出不同", key)
        if data[3] == data[19]:
            continue
        changed = changed + 1
        if data[19] == "1":
            gained = gained + 1
        else:
            lost = lost + 1
        first = run.orders[name][key][("and_inverter", 2)]
        middle = run.orders[name][key][("and_inverter", 18)]
        last = run.orders[name][key][("and_inverter", 34)]
        if {first, middle} == {"first", "second"} and first == last:
            matches = matches + 1
        if example is None:
            example = {"front": key[0], "pos": key[1], "wave": data, "order": [first, middle, last]}
    return {"changed": changed, "gain": gained, "loss": lost, "reordered": matches, "example": example}


def summarize(versions):
    """逐版本复核原始记录，分开报告额外产生和漏掉的脉冲"""
    summary = {}
    filename = FOLDER / "load.csv"
    with filename.open("w", encoding="utf-8-sig", newline="") as output:
        table = csv.writer(output)
        table.writerow(["版本", "场景", "对照条件", "总数", "第二次改变", "额外", "丢失", "次序翻转"])
        for version in versions:
            run = Run(FOLDER, version)
            verify_offsets(run)
            cases = {}
            for case, description in CASES.items():
                name = "layout_edge_" + case
                result = measure(run, name)
                cases[case] = result
                table.writerow([version, name, description, len(run.boards[name]),
                                result["changed"], result["gain"], result["loss"], result["reordered"]])
            summary[version] = cases
            print(version, "circuits", run.count, "affected", cases["all"]["changed"])
    info = FOLDER / "load.json"
    info.write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    with ZipFile(FOLDER / "Terrain.zip", "w", ZIP_DEFLATED) as archive:
        archive.write(filename, filename.name)
        archive.write(info, info.name)
        for version in versions:
            for name in ("signals.csv", "queue.csv", "report.xml", "complete.txt"):
                archive.write(FOLDER / version / name, version + "/" + name)
    return summary


def main():
    """严格模式下，原地重复输入的结果发生变化就需要复查"""
    parser = argparse.ArgumentParser()
    parser.add_argument("--versions", nargs="+", choices=VERSIONS, default=VERSIONS)
    parser.add_argument("--strict", action="store_true")
    options = parser.parse_args()
    summary = summarize(options.versions)
    if options.strict:
        for cases in summary.values():
            for record in cases.values():
                if record["changed"] > 0:
                    return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
