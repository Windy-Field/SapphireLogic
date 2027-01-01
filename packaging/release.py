"""先核对两个版别的全部安装包，明确执行发布命令时才操作 GitHub"""
import argparse
import hashlib
import json
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

from distribution import MATRIX, ROOT, release_files
from archive_checks import require

INSTALLERS = ROOT / "build" / "releases"
PREVIEW = ROOT / "build" / "editions" / "release"
REPOSITORY = "Windy-Field/SapphireLogic"
NOTES = ROOT / "packaging" / "notes"


def run(arguments):
    """分开传递每个参数，避免带空格的目录被命令行拆开"""
    result = subprocess.run(arguments, cwd=ROOT, text=True, encoding="utf-8", stdout=subprocess.PIPE, check=True)
    return result.stdout.strip()


def prepare(version, packages):
    """根据实际支持范围写入下载说明和本地校验清单"""
    matrix = json.loads(MATRIX.read_text(encoding="utf-8"))
    basic = "、".join(matrix["basic"])
    combined = "、".join(matrix["combined"])
    basic_english = ", ".join(matrix["basic"])
    combined_english = ", ".join(matrix["combined"])
    notes = [
        "## 蓝晶逻辑 " + version,
        "",
        "[English installation guide](#english-installation-guide)",
        "",
        "安装与游戏版本对应的 Fabric API，然后在下面两种安装包中选一个。",
        "",
        "| 安装包 | Minecraft | 包含内容 |",
        "| --- | --- | --- |",
        f"| 基础版 · basic | {basic} | 蓝晶电路、绝缘盖板、四位接线柱、逻辑门、存储单元、装配台、转换器、编译码器、振荡器、可调延时器、读带机和纸带 |",
        f"| 组合版 · combined | {combined} | 基础版的全部内容，以及谐振界、建筑、生物、机械和能源联动 |",
        "",
        "两版共用同一个模组 ID。升级前请备份存档，移出旧版主包和独立谐振界包。已有谐振界的世界请使用组合版。",
        "",
        "旧信号接线端子和飞线已移除。升级前记录两端的位置，换新版后用四位接线柱逐格重接。",
        "",
        "拿到蓝宝石后按 L 查看电路进度。组合版另有谐振界进度，在谐振界可用 /locate structure sapphirelogic:tide_court 定位演算庭。1.18.2 省去 structure。",
        "在「蓝晶电路」找读带机、纸带和蓝晶延时器，在「功能机械」找装配台。组合版的小麦粉、晶体材料和门芯在「自然与装饰」，刷怪蛋排在最后。",
        "延时器背面接入、正面输出。空手右键加一刻，潜行右键减一刻，延时范围为 1～20 游戏刻。",
        "普通采掘每块蓝晶矿石得到一颗蓝宝石，时运按钻石矿计算。每颗蓝宝石手工磨出四份蓝晶粉。",
        "",
        "用一颗蓝宝石和一本书合成《蓝晶逻辑手册》，手持右键翻开。暂停后翻页、切章或查找物品，动画会保持暂停。",
        "红石灯等名称中带有「红石」的器械需要红石信号。可以用红蓝转换器把蓝晶信号转成红石信号。",
        "",
        "## 触电与绝缘",
        "",
        "触碰带电裸线会立刻扣 1 点生命，持续接触时每 10 游戏刻再扣一次。护甲值、保护附魔和抗性提升都不能减伤。",
        "铁甲和铜甲每件增加 8% 的触电伤害。铁傀儡按四件算，穿皮革靴可以防电。",
        "皮革和玻璃板各一份可以合成四块绝缘盖板。右键装到蓝晶粉上，潜行时空手右键取回。",
        "盖板高八分之一格，可以直接走上去。拿蓝晶粉或红石粉右键顶面，第二条线就会贴在板上。带电的上层蓝晶粉仍会引起触电。",
        "左键第一次拆下上层粉线，第二次取下盖板。只要盖板还在，下层就保持原来的走向。",
        "",
        "## 四位接线柱",
        "",
        "两卷精铜丝、一个蓝晶触点和一块绝缘盖板可合成四根。把接线柱逐格接到两台编译码器的底面，亮着的数字相加就是读数。",
        "拿同色粉点一端一次作为输入，另一端两次作为输出，点第三次恢复普通接头。潜行空手右键读数。",
        "",
        "## 演算庭",
        "",
        "在组合版的创造世界里运行 `/function sapphirelogic:computer`。下层按实体键输入，每个数最多两位。",
        "按 C 清零，等它弹起，再按 1、2、+、3、4、=。下排灯会显示 46。除法和开方保留余数，sin 和 cos 接受 0° 到 90° 的整数。",
        "新演算庭在输入时就开始计算。按下等号后，两侧工作灯会在 80 游戏刻内熄灭。想中途换题，按 C 清零。",
        "两侧的木梯通往上层四位主板。已生成的演算庭会保留原来的电路和程序，升级后可去新区块找新机架。",
        "",
        "## 多人联机",
        "",
        "服务端与所有客户端安装同一版模组。装配台的原料和成品各自存放，读带机中的纸带和播放进度共用。",
        "组合版祭坛按人记录入口。升降台各自选层，接线后以铜角为准。同一井道等前一趟停靠后再出发。",
        "同一场守卫战共用血量。在场且存活的参战者分别获得进度，场地奖励只生成一份。",
        "",
        "## 末班站",
        "",
        "在谐振界使用 /locate structure sapphirelogic:last_station 查找自然生成的末班站。1.18.2 使用 /locate sapphirelogic:last_station。",
        "左 D、中后 R、右 U。空手点升降台机头上楼，照着眼灯按金座按钮。开甲后近战，18 轮每轮最多 15 点。",
        "每轮齐射最多锁定三人。每人一枚追踪弹和一枚预判弹，最后一秒锁定。固定弹和双钩数量不变。",
        "红眼求救时核心持续暴露，剩余 120 点生命。击败报务员或用读带机回应，均可完成紫色挑战「点到为止」。",
        "",
        "## 沿途地标",
        "",
        "回声谷里的村落叫回声村。三钟楼、铜梭工坊和观潮闸各有一条线索，手册第 12 章里能看到接线方法。",
        "锻场里，在凿纹铜块上补一份蓝晶粉，按同柜右侧蓝钮开战。每次最多供电 10 秒。三柜每轮各用一次，看柜顶铜灯换柜。",
        "新锻场的玻璃地板下有三套蓝晶计时器。每柜独立计数，数到 7 时自动复位。旧锻场保留原来的接法。",
        "揭开几块盖板，等橙色轨迹出现再侧移，把铜甲骑士引到裸线上。按左边的橙钮断电。补好三处缺口后还能多铺两格粉线。",
        "在钟庭手持紫水晶碎片右键巨像。每拍 32 刻，半血后从下一轮起每拍 24 刻。按亮台金座上的按钮存下一击，第四拍反击。钟庭内不能放置或破坏方块。",
        "巨像有 200 点生命，免疫远程伤害。近战按原版结算，机关回击另算 18 点。落锤最多标记三名玩家的位置。",
        "剩余 150、100、50 点生命时召来发条兵。单人每波 4～6 只，两人起每波 8、10 或 12 只。皮革靴能挡住电击。",
        "",
        "在谐振界的新区块里，可以找到原野驿站、风向台、浮空栈台和悬晶拱门。悬晶岛和铃树岛各有两种外观。",
        "普通村屋和沿途补给点有三分之一的机会生成箱子，小浮岛和空中栈桥各为五分之一。",
        "",
        "## 可选模组联动",
        "",
        "安装 Jade 可查看蓝晶电路的实际读数。组合版的磨坊和谐振器支持 JEI、REI、EMI 查询。",
        "组合版可以加工通用蓝宝石，用通用铜线合成发电机、电动机和电池。所有新增联动均为可选。",
        "守卫休眠时在物品栏上方显示激活方法。计算机标签和手记随客户端语言切换。旧存档中已写成纯文字的内容保持原样。",
        "",
        "## 让蓝晶电路记住一位数据",
        "",
        "两版都能在装配台用 2 份蓝晶粉、3 卷精铜丝、4 个蓝晶触点装配存储单元。点原理图可以展开内部数据通路。",
        "空手右键存储单元查看整排读数。用四块板存入 1101，再点其中一块就能解锁紫色挑战。",
        "同向并排放置，空手潜行右键点接缝即可拼接或拆开。整排最左输入时钟、最右复位，各位后方输入数据、前方输出。",
        "",
        "## 用节拍加工晶体",
        "",
        "组合版的谐振炉已改为晶体谐振器。将蓝晶线接到侧面，放入紫水晶碎片，启动默认档的振荡器即可试制晶片。",
        "旧库存可以取回。如果原来的炉子在轴线上，移开谐振器后请补一段轴。小麦粉改用普通熔炉或烟熏炉烤成面包。",
        "",
        "## 从主世界进入谐振界",
        "",
        "在主世界新生成的区块寻找四根青顶石柱。每座共鸣遗迹的铜匣都有门芯碎片和一本修复手记。",
        "在工作台中央放碎片，四角放蓝宝石，上下放紫水晶碎片，左右放蓝晶触点，合成共鸣门芯。",
        "将门芯嵌入遗迹中央，在相邻的磨制深板岩上装一台紫晶振荡器。站上门芯等四次共鸣。",
        "回程走到回声谷石桥西边的祭坛。原入口无法使用时，先回主世界个人出生点，再尝试世界出生点。",
        "旧版家用祭坛要将中央紫水晶块换成共鸣门芯。切制铜角、蓝晶火把和边上的振荡器都能保留。",
        "",
        "## English installation guide",
        "",
        "Install Fabric API for your version of Minecraft. Copy one matching JAR to your mods folder.",
        "",
        "| Edition | Minecraft | Included features |",
        "| --- | --- | --- |",
        f"| Basic | {basic_english} | Circuits, the Sapphire Delay, four-bit signal posts, insulating covers, memory cells, the Tape Reader and Punched Tape |",
        f"| Combined | {combined_english} | All Basic features plus the Resonance, machinery and power |",
        "",
        "Back up your world before upgrading. Remove older copies and any separate Resonance JAR.",
        "Keep using Combined for worlds that contain the Resonance dimension.",
        "The old Signal Terminals and suspended wires have been removed. Record their endpoints before upgrading and reconnect them with signal posts.",
        "",
        "Choose English (US) in Language settings. New signs and journals follow your client language.",
        "Older signs and books saved as plain text keep their original wording.",
        "",
        "Press L after obtaining a sapphire to see circuit advancements. Combined adds a second tab for the Resonance.",
        "Use a cell with an empty hand to read its register. Reading 1101 on four connected cells completes a challenge.",
        "The Sapphire Circuits tab contains the Tape Reader, Punched Tape and Sapphire Delay. The Assembly Bench is in Machinery.",
        "In Combined, look for Wheat Flour, crystal materials and the Resonance Core and its fragment in Nature & Decoration.",
        "The Sapphire Delay reads the rear contact and sends the signal out the front after 1 to 20 game ticks.",
        "Right-click with an empty hand to add one tick. Sneak and right-click to subtract one.",
        "",
        "Craft one sapphire with one book in any two slots. Right-click the SapphireLogic Field Guide to open it.",
        "A paused demonstration stays paused when you change pages or chapters or look up an item.",
        "Redstone lamps and other devices named for redstone need a redstone signal. Use a converter to drive them with sapphire circuits.",
        "",
        "Live dust deals 1 damage on contact and every 10 ticks. Armor, Protection and Resistance cannot reduce it.",
        "Each iron or copper armor piece adds 8%. Iron golems take the same damage as a full set. Leather boots prevent shocks.",
        "Craft four insulating covers with one leather and one glass pane. Use a cover on dust. Sneak and use an empty hand to remove it.",
        "The cover is one eighth of a block high. Lay sapphire or redstone dust on its top face. Live sapphire dust on top can still shock you.",
        "Mine once to lift the upper wire, then again to remove the cover. Pick Block selects the cover while it is in place.",
        "Use a continuous row of posts to link two codecs. For direct dust, use matching dust once at the input and twice at the output.",
        "",
        "In a new Combined creative world, run `/function sapphirelogic:computer`. Use the physical buttons below the four-bit deck.",
        "Press C, wait for it to release, then enter 12 + 34 =. Each operand holds two digits. Division and square root show a remainder.",
        "Use sin or cos before a whole angle from 0 to 90 degrees. Press C to cancel a calculation.",
        "New courts start computing as you type. The side lamps go out within 80 game ticks of pressing =.",
        "Existing courts keep their original wiring and programs. Explore new chunks to find the faster circuit.",
        "",
        "Find Echo Village in Echo Vale. The Three-Bell Tower, Loom House and Tide Weir each hold a clue. See chapter 12 of the guide.",
        "Place one Sapphire Dust in a gap in the Induction Forge. Press that panel's right blue button to wake the knight.",
        "Power lasts up to 10 seconds. Pick a lit panel. Use all three once per round. Break covers to expose live wire.",
        "In newly generated forges, look through the glass floor to see each panel's timer. A three-bit counter resets the circuit at seven. Existing forges keep their original wiring.",
        "Step aside when the orange trail appears to lure the Copper Knight onto live dust. The amber button on the left resets all panels.",
        "Side panels light the entrance diamond. The center panel lights both wings. Three repairs leave two spare wires.",
        "Right-click the 200-health colossus with an amethyst shard. Each beat lasts 32 ticks, or 24 from the round after half health. At a lit station, press the button on gold to catch a blow.",
        "Ranged attacks do no damage. Melee uses normal damage and cooldowns. The fourth beat counter adds 18.",
        "The hammer marks up to three players. At 150, 100 and 50 health, watch for Clockwork Soldiers.",
        "Expect 4 to 6 soldiers solo or 8, 10 or 12 in a group. Leather boots protect against their forks.",
        "",
        "Use the same mod build on the server and every client. Bench ingredients are personal. Tape readers share one tape.",
        "Altars remember each player's return point. Lifts remember individual choices unless wired to a floor address.",
        "Living participants in an arena each get the advancement. The guardian drops one set of rewards.",
        "",
        "Find the Last Station with /locate structure sapphirelogic:last_station in the Resonance. Use /locate sapphirelogic:last_station on Minecraft 1.18.2.",
        "Match the Signalman’s lights to D on the left, R at the rear or U on the right. Reply within 16 seconds.",
        "A reply exposes the core. Deal up to 15 melee damage per round as a team. Complete 18 rounds to reach SOS.",
        "Up to three players each draw a pair of missiles. One tracks, one leads. Both lock for the final second.",
        "Red eyes mark the last 120 health. All attacks work. Read the manifest beneath R to answer the distress call.",
        "Both endings count for That’s All, Dots! Activation hints disappear when combat starts.",
        "",
        "Explore new chunks in the Resonance to find the Meadow Waystation, Wind Lookout, Sky Dock and Prism Arch.",
        "Look for a crescent around a floating crystal or pink blossoms on a bell tree.",
        "Ordinary supplies appear at one in three village and roadside spots and one in five small islands and sky bridge hatches.",
        "",
        "Jade shows circuit signals. Choose JEI, REI or EMI to look up recipes and fill the assembly bench.",
        "For 26.4 use EMI Port Forward. All four integrations are optional.",
        "Combined supports other mods' sapphires in the mill and resonator, and copper wire in winding recipes.",
        "",
        "To build a memory cell, use two Sapphire Dust, three Fine Copper Wire and four Sapphire Contacts.",
        "Sneak and use the shared edge of adjacent cells with an empty hand to link them.",
        "Connect the clock at the far left and reset at the far right. Each bit keeps its own input and output.",
        "",
    ]
    PREVIEW.mkdir(parents=True, exist_ok=True)
    guide = "\n".join(notes)
    bundle(version, packages, guide)
    description = PREVIEW / "Notes.md"
    description.write_text(release_notes(version, guide), encoding="utf-8")
    return description


def release_notes(version, guide):
    """发布页引用本次标签下的实机图，后续修改首页不会改动旧版说明"""
    page = NOTES / (version + ".md")
    files = f"https://github.com/{REPOSITORY}/blob/v{version}/"
    if not page.is_file():
        return guide + f"\n[游玩指南]({files}docs/Playing.md)\n"
    pictures = f"https://raw.githubusercontent.com/{REPOSITORY}/v{version}/docs/screenshots/"
    text = page.read_text(encoding="utf-8")
    text = text.replace("](../../docs/screenshots/", "](" + pictures)
    return text.replace("](../../", "](" + files)


def bundle(version, packages, guide):
    """给本地分发保留版别目录，GitHub 仍单独提供每个安装包"""
    output = PREVIEW / f"SapphireLogic-{version}-Fabric.zip"
    hashes = []
    grouped = []
    with ZipFile(output, "w", compression=ZIP_DEFLATED) as archive:
        archive.writestr("Install.md", guide.encode("utf-8"))
        archive.writestr("LICENSE", (ROOT / "LICENSE").read_bytes())
        for path in packages:
            content = path.read_bytes()
            name = path.relative_to(INSTALLERS).as_posix()
            archive.writestr(name, content)
            digest = hashlib.sha256(content).hexdigest()
            hashes.append(digest + "  " + path.name)
            grouped.append(digest + "  " + name)
        archive.writestr("SHA256SUMS", "\n".join(grouped) + "\n")
    (PREVIEW / "SHA256SUMS").write_text("\n".join(hashes) + "\n", encoding="utf-8")


def verify_draft(draft, tag, commit, packages):
    """只有指向本次提交的草稿并且每个包都上传完整时才允许公开"""
    require(draft["isDraft"] and draft["tagName"] == tag, "发布目标并非本次草稿")
    require(draft["targetCommitish"] == commit, "草稿与本次构建指向不同提交")
    assets = draft["assets"]
    require(len(assets) == len(packages), "草稿附件数量不符，保留草稿")
    sizes = {}
    for asset in assets:
        require(asset["state"] == "uploaded", "附件尚未上传完成")
        sizes[asset["name"]] = asset["size"]
    for path in packages:
        require(sizes.get(path.name) == path.stat().st_size, "缺少安装包或大小不符 " + path.name)


def verify_files(folder, packages):
    """下载草稿附件，与本地成品逐个比对，发现同名错包也停止发布"""
    for path in packages:
        uploaded = folder / path.name
        require(uploaded.is_file(), "下载后缺少 " + path.name)
        require(uploaded.read_bytes() == path.read_bytes(), "上传的文件内容不符 " + path.name)


def publish(version, packages, notes, execute=run):
    """创建一份含两个版别的草稿，全部检查通过后只执行一次公开操作"""
    tag = "v" + version
    title = "SapphireLogic " + version + " · 蓝晶电路与谐振界 | Fabric"
    status = execute(["git", "status", "--porcelain"])
    require(not status, "请先提交本次改动，确保安装包与发布源码一致")
    commit = execute(["git", "rev-parse", "HEAD"])
    remote = execute(["gh", "api", "repos/" + REPOSITORY + "/commits/" + commit, "--jq", ".sha"])
    require(remote == commit, "远端返回的源码提交与本次构建不符")
    create = ["gh", "release", "create", tag, "--repo", REPOSITORY, "--draft", "--target", commit]
    create.extend(["--title", title, "--notes-file", str(notes)])
    for path in packages:
        create.append(str(path))
    execute(create)
    fields = "isDraft,tagName,targetCommitish,assets"
    report = execute(["gh", "release", "view", tag, "--repo", REPOSITORY, "--json", fields])
    verify_draft(json.loads(report), tag, commit, packages)
    with TemporaryDirectory() as folder:
        execute(["gh", "release", "download", tag, "--repo", REPOSITORY, "--dir", folder])
        verify_files(Path(folder), packages)
    print(execute(["gh", "release", "edit", tag, "--repo", REPOSITORY, "--draft=false", "--latest"]))


def main():
    """默认只生成本地预览，发布由 Gradle 的 publishRelease 明确触发"""
    parser = argparse.ArgumentParser()
    parser.add_argument("version")
    parser.add_argument("--publish", action="store_true")
    options = parser.parse_args()
    packages = release_files(options.version, INSTALLERS)
    notes = prepare(options.version, packages)
    print("Release notes", notes)
    if options.publish:
        publish(options.version, packages, notes)


if __name__ == "__main__":
    main()
