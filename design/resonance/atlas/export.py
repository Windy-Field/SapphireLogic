"""从实际建筑模板导出逐层施工图和材料统计，可在完全离线的浏览器中使用"""
import argparse
import csv
import json
import re
import shutil
import sys
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[2]
sys.path.insert(0, str(HERE.parent))
from buildings.vale import build_vale
from computer.assembly import Machine
from placement import first_court
from pipeline.project import RELEASE
from pipeline.manifest import NAMESPACE
from drawings import regional_drawings, CircuitDrawing, WaterworksDrawing, stone_title, registration

# 按用途区分相近的原版材料，特殊方块先匹配
COLORS = [
    ("water", "#4399bc"), ("lily", "#8cba76"),
    ("cherry_leaves", "#f0acbe"), ("flowering", "#c484ae"), ("leaves", "#267f75"),
    ("glass", "#6db3dc"), ("blue_", "#3050a5"), ("amethyst", "#9d89d4"),
    ("lantern", "#ffa638"), ("froglight", "#ffd383"), ("lamp", "#bb671d"),
    ("cut_copper", "#299a96"), ("copper", "#ca8256"), ("dark_prismarine", "#205856"),
    ("dirt", "#b48759"), ("mud", "#bc8e65"), ("cauldron", "#444c5c"), ("barrel", "#bd7445"),
    ("spruce_planks", "#ba8456"), ("spruce", "#89522e"), ("dark_oak", "#583725"),
    ("oak", "#cb9865"), ("brick", "#7d858b"), ("slab", "#989994"),
    ("moss", "#8b9851"), ("grass", "#96b86d"), ("fern", "#497651"),
    ("calcite", "#faf1df"), ("stone", "#999a9a"), ("andesite", "#a9acb4"),
    ("tuff", "#666e69"), ("gravel", "#bfb2a2"), ("hay", "#d4a539")
]


def paint(name):
    """以方块名称查找平面图颜色，花草和小摆件使用紫色"""
    for part, color in COLORS:
        if part in name:
            return color
    return "#a478bc"


def load_names():
    """读取本地游戏对应的简体中文，找不到语言包时仍能显示原版注册名"""
    cache = Path.home() / ".gradle/caches/fabric-loom/assets"
    index = cache / "indexes/26.4-36.json"
    names = {}
    catalog = PROJECT / "build/resonance/catalog/blocks.json"
    if catalog.is_file():
        definitions = json.loads(catalog.read_text(encoding="utf-8"))
        for key, terms in definitions.items():
            names[NAMESPACE + ":" + key] = terms["zh_cn"]
    if not index.is_file():
        return names
    files = json.loads(index.read_text(encoding="utf-8"))
    value = files["objects"]["minecraft/lang/zh_cn.json"]["hash"]
    language = cache / "objects" / value[:2] / value
    if language.is_file():
        names.update(json.loads(language.read_text(encoding="utf-8")))
    return names


def floor_plan(site, origin=(0, 0, 0)):
    """状态单独编号，图内保存绝对坐标，方便直接在游戏里定位"""
    names = load_names()
    states = []
    numbers = {}
    cells = []
    counts = Counter()
    for point, state in site.blocks.items():
        name = state.partition("[")[0]
        if state not in numbers:
            numbers[state] = len(states)
            title = stone_title(names, name)
            states.append({"state": state, "title": title, "name": name, "color": paint(name)})
        x, y, z = point
        cells.append([x + origin[0], y + origin[1], z + origin[2], numbers[state]])
        if name != "air":
            counts[name] = counts[name] + 1
    low, high = site.bounds()
    for axis in range(3):
        low[axis] = low[axis] + origin[axis]
        high[axis] = high[axis] + origin[axis]
    return {"states": states, "cells": cells, "low": low, "high": high, "counts": counts}


def export_table(folder, plan, filename="Materials.csv"):
    """统计模板中非空气方块的格数，保留水、植物和组合方块"""
    names = load_names()
    output = folder / filename
    with output.open("w", encoding="utf-8-sig", newline="") as file:
        table = csv.writer(file)
        table.writerow(["方块", "注册名", "模板格数"])
        for name, count in plan["counts"].most_common():
            title = stone_title(names, name)
            table.writerow([title, registration(name), count])


def plan_page(page):
    """单独导出不依赖截图的施工图，保留完整材料筛选和坐标查询"""
    start = page.index("<nav")
    diagram = page.index('<section id="blueprint">')
    finish = page.index('<section id="wild">')
    script = page.index('<script id="geometry"')
    return page[:start] + "<main>" + page[diagram:finish] + "</main>" + page[script:]


def workshop_origin(log):
    """按验收日志中的码头位置对准方块，普通构建仍可导出相对坐标"""
    if not log:
        return (0, 0, 0)
    text = log.read_text(encoding="utf-8", errors="replace")
    match = re.search(r"WORKS ORIGIN BlockPos\{x=(-?\d+), y=(-?\d+), z=(-?\d+)\}", text)
    if match is None or "VALLEY FINISHED failures=0" not in text:
        raise ValueError("需要完整的湖畔水工坊实机记录")
    return (int(match.group(1)), int(match.group(2)), int(match.group(3)))


def export_drawings(template, output, log, workshop_log):
    """每座地标的 HTML 都内含图纸和坐标，不需要网络或本地服务器"""
    folder = output / "plans"
    folder.mkdir(exist_ok=True)
    drawings = regional_drawings()
    drawings.append(WaterworksDrawing(workshop_origin(workshop_log)))
    machine = Machine(output.parent)
    drawings.append(CircuitDrawing(machine))
    if log:
        drawings.append(CircuitDrawing(machine, first_court(log)))
    for drawing in drawings:
        plan = floor_plan(drawing.site, drawing.origin)
        drawing.annotate(plan)
        name = drawing.filename
        export_table(folder, plan, name + ".csv")
        page = drawing.page(template)
        page = page.replace("<!-- VALE_DATA -->", json.dumps(plan, ensure_ascii=False, separators=(",", ":")))
        (folder / (name + ".html")).write_text(page, encoding="utf-8")


def field_guide(page):
    """单独导出集市和野外生物的轻量图册，使用与全书相同的图文和样式"""
    heading = page.index("<title>")
    style = page.index("<style>")
    body = page.index("<body>")
    start = page.index('<h3 id="market">')
    end = page.index('<h3 id="meadow">')
    title = "<title>谷地来客 · 谐振界生物志</title>"
    cover = """
<body>
<nav id="top">
<b>SAPPHIRELOGIC　/　THE RESONANCE</b>
<div><a href="#market">桥头集市</a><a href="#neutral">山坡与浅滩</a><a href="#night">暗处的动静</a></div>
</nav>
<header>
<div>
<small>FIELD NOTES　/　JAVA 26.4</small>
<h1>谷地来客</h1>
<p>石桥两头开了新店。带些小麦、紫水晶或青金石，去换第一颗蓝宝石</p>
<p class="fine">回声谷实拍　·　种子 1324<br>生物近照在试玩副本中安排了站位</p>
</div>
<a href="screenshots/Traders.png"><img width="1824" height="1140" alt="田庄前的五位村民" src="screenshots/Traders.png"></a>
</header>
<main>
<section>
"""
    finish = f"""
</section>
</main>
<footer><span>蓝晶逻辑　/　谷地来客 {RELEASE}</span><a href="#top">回到页首 ↑</a></footer>
</body></html>
"""
    return page[:heading] + title + page[style:body] + cover + page[start:end] + finish


def export_guide(page, pictures, output):
    """完整图册只复制页面实际使用的实机照片，避免将测试存档带进输出"""
    photos = output / "screenshots"
    photos.mkdir(exist_ok=True)
    # 封面缩略图使用 poster，视频和图片使用 src
    pattern = r'(?:src|poster)="screenshots/([a-zA-Z]+[.]png)"'
    journal = field_guide(page)
    for name in set(re.findall(pattern, page + journal)):
        shutil.copyfile(pictures / name, photos / name)
    (output / "FieldGuide.html").write_text(journal, encoding="utf-8")
    video = pictures / "Cycle.mp4"
    if video.is_file():
        shutil.copyfile(video, photos / video.name)
    else:
        start = page.index("<h3>一次完整的自动运行</h3>")
        end = page.index("<h3>把下一段程序拨进去</h3>")
        page = page[:start] + page[end:]
        page = page.replace('　<a href="screenshots/Cycle.mp4">打开原速演示 ↗</a>', "")
    shutil.copytree(HERE.parent / "concepts", output / "Concepts", dirs_exist_ok=True)
    (output / "Atlas.html").write_text(page, encoding="utf-8")


def export():
    """生成施工图和材料表。指定原图目录时，同时输出实机图册"""
    options = argparse.ArgumentParser()
    options.add_argument("--photos", type=Path, help="存放原始实机截图的目录")
    options.add_argument("--court-log", type=Path, help="实机检查通过的日志，用来生成对应试玩存档的接线图")
    options.add_argument("--workshop-log", type=Path, help="读取试玩工坊的位置，默认显示模板相对坐标")
    settings = options.parse_args()
    output = PROJECT / "build/resonance/atlas"
    output.mkdir(parents=True, exist_ok=True)
    plan = floor_plan(build_vale(powered=True))
    export_table(output, plan)
    template = (HERE / "index.html").read_text(encoding="utf-8")
    template = template.replace("{{RELEASE}}", RELEASE)
    page = template.replace("/* ATLAS_STYLE */", (HERE / "style.css").read_text(encoding="utf-8"))
    page = page.replace("/* ATLAS_SCRIPT */", (HERE / "plan.js").read_text(encoding="utf-8"))
    export_drawings(plan_page(page), output, settings.court_log, settings.workshop_log)
    if settings.court_log:
        link = '<a href="plans/CloudCourt.html">打开试玩存档接线图 ↗</a>　'
        page = page.replace('<a href="plans/Computer.html">打开交互接线图 ↗</a>',
                            link + '<a href="plans/Computer.html">固定教学站 ↗</a>')
    page = page.replace("<!-- VALE_DATA -->", json.dumps(plan, ensure_ascii=False))
    (output / "Blueprint.html").write_text(plan_page(page), encoding="utf-8")
    if settings.photos:
        export_guide(page, settings.photos, output)
    print(output)


if __name__ == "__main__":
    export()
