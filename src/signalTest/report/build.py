"""读取同一轮服务器记录，生成离线波形页和可复核的统计文件"""
import argparse
import csv
import json
import sys
from zipfile import ZipFile, ZIP_DEFLATED

from readings import Run, RESULTS, VERSIONS, DIRECTIONS, HERE
from analysis import diagnose, SHIFTS
from regression import warnings

WAVES = ("line", "gap_0", "gap_1", "gap_2", "gap_5", "edge_1_1", "edge_1_3",
         "split_1", "release_first", "sample_first", "ring", "latch", "latch_invalid",
         "nand_latch", "nand_latch_invalid", "isolation", "torch_wall_true", "terrain_flat",
         "terrain_wall", "post_single_true", "post_gap")


def add_rows(run, info):
    """每个朝向附上一份现场读数和它的出现次数，绝不把不同波形做平均"""
    pages = {}
    for case in WAVES:
        readings = {}
        for direction in DIRECTIONS:
            records = run.boards[case]
            candidates = {}
            anchor = {}
            for key, traces in records.items():
                if key[0] != direction:
                    continue
                signature = tuple(traces.values())
                candidates[signature] = candidates.get(signature, 0) + 1
                anchor[signature] = key
            winner = max(candidates, key=candidates.get)
            key = anchor[winner]
            readings[direction] = {
                "pos": key[1], "repeats": candidates[winner],
                "data": records[key], "patterns": len(candidates)
            }
        pages[case] = readings
    info["waves"] = pages


def load_map(run, info):
    """以原点的区块内 X、Z 排列，单元格中保留实际绝对坐标和每一次脉冲"""
    rows = []
    for key in run.boards["layout_edge_base"]:
        front, pos = key
        x, y, z = pos
        cell = {"dir": front, "pos": pos}
        for change in ("base", "repeat", "reverse", "east", "south", "up"):
            dx, dy, dz = SHIFTS.get(change, (0, 0, 0))
            target = (front, (x + dx, y + dy, z + dz))
            name = "layout_edge_" + change
            signal = run.boards[name][target]["output"]
            sequence = run.orders[name][target]
            order = sequence[("and_inverter", 2)]
            cell[change] = [signal.count("1"), order, run.chunks[name][target]]
        rows.append(cell)
    info["map"] = rows


def save_summary(path, collection):
    """每个版本一行，按北东南西的固定次序写出结果"""
    with (path / "compare.csv").open("w", encoding="utf-8-sig", newline="") as output:
        table = csv.writer(output)
        table.writerow(["版本", "独立电路", "每朝向位置", "非门间隔一格北", "东", "南", "西",
                        "边沿检测北", "东", "南", "西", "东移变化", "南移变化", "上移变化",
                        "异或假脉冲且排在两路之间", "双输入门基准差异", "接线柱与转换器偏差"])
        for version, info in collection.items():
            row = [version, info["total"], info["samples"]]
            row.extend(info["results"]["gap_1"])
            row.extend(info["results"]["edge_1_1"])
            for label in ("east", "south", "up"):
                row.append(info["placements"][label]["changed"])
            row.append(info["xor_middle"])
            row.append(info["binary"]["differences"])
            row.append(sum(info["devices"].values()))
            table.writerow(row)


def package(path, versions):
    """压缩测点记录和实际的 Fabric 结果，不打包服务器和测试世界"""
    with ZipFile(path / "Evidence.zip", "w", ZIP_DEFLATED) as archive:
        for version in versions:
            for name in ("signals.csv", "queue.csv", "report.xml", "complete.txt"):
                archive.write(path / version / name, version + "/" + name)
        for name in ("metrics.json", "compare.csv", "Report.html"):
            archive.write(path / name, name)


def render(path, versions):
    """从统一的文件生成自包含页面，重新绘制时无需启动游戏"""
    details = {}
    for version in versions:
        folder = path / version
        details[version] = json.loads((folder / "dashboard.json").read_text(encoding="utf-8"))
    html = (HERE / "index.html").read_text(encoding="utf-8")
    page = html.replace("/* SIGNAL_STYLE */", (HERE / "style.css").read_text(encoding="utf-8"))
    page = page.replace("/* SIGNAL_SCRIPT */", (HERE / "display.js").read_text(encoding="utf-8"))
    content = json.dumps(details, separators=(",", ":"), ensure_ascii=False)
    page = page.replace("<!-- SIGNAL_DATA -->", content)
    (path / "Report.html").write_text(page, encoding="utf-8")


def main():
    """默认检查六版。开发期间可指定单一版本，也可单独重画报告"""
    parser = argparse.ArgumentParser()
    parser.add_argument("--versions", nargs="+", choices=VERSIONS, default=VERSIONS)
    parser.add_argument("--quick", action="store_true")
    parser.add_argument("--redraw", action="store_true")
    parser.add_argument("--strict", action="store_true")
    options = parser.parse_args()
    path = RESULTS / "full"
    if options.quick:
        path = RESULTS / "quick"
    if options.redraw:
        render(path, options.versions)
        return
    summary = {}
    for version in options.versions:
        run = Run(path, version, options.quick)
        info = diagnose(run)
        info["findings"] = warnings(info)
        summary[version] = info.copy()
        add_rows(run, info)
        load_map(run, info)
        info_file = path / version / "dashboard.json"
        info_file.write_text(json.dumps(info, separators=(",", ":")), encoding="utf-8")
        print(version, "circuits", run.count, "rows", run.rows, "queue pairs", run.matched)
        del run
    text = json.dumps(summary, indent=2, ensure_ascii=False)
    (path / "metrics.json").write_text(text, encoding="utf-8")
    save_summary(path, summary)
    render(path, options.versions)
    package(path, options.versions)
    print(path / "Report.html")
    differences = False
    for version, info in summary.items():
        if info["findings"]:
            differences = True
            print(version, "诊断项", len(info["findings"]))
    if options.strict and differences:
        for item in summary[options.versions[0]]["findings"]:
            print(item)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
