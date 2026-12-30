"""对最终安装包检查水工坊、供电、植物生成密度和资源包覆盖入口"""
import json
from io import BytesIO
from zipfile import ZipFile

from buildings import waterworks
from buildings.vale import build_vale
from machine.works import MACHINES
from pipeline.manifest import NAMESPACE
from pipeline.project import ENERGY
from worldgen.frontiers import PATCHES

DATA = f"data/{NAMESPACE}/"
ASSETS = f"assets/{NAMESPACE}/"
FIELD_PLANTS = {
    "cornflower", "azure_bluet", "lily_of_the_valley", "short_grass", "allium",
    "flowering_azalea", "pink_petals", "oxeye_daisy", "fern", "firefly_bush", "pink_tulip"
}
MAX_VALLEY_PLANTS = 350
MAX_WILD_ATTEMPTS = 15


def read(archive, path):
    """读回打包后的 JSON，文件名随报错一起保留"""
    return json.loads(archive.read(path + ".json"))


def check_power_api(archive):
    """保证普通安装自带能源库，也不会把整套第三方模组或试验入口带入发行包"""
    manifest = read(archive, "fabric.mod")
    expected = {"file": f"META-INF/jars/energy-{ENERGY}.jar"}
    if manifest.get("jars") != [expected]:
        raise ValueError("谐振界能源依赖清单有误")
    with ZipFile(BytesIO(archive.read(expected["file"]))) as library:
        dependency = read(library, "fabric.mod")
        if dependency["id"] != "team_reborn_energy" or dependency["version"] != ENERGY:
            raise ValueError("内嵌能源库版本与构建配置不同")
        if "LICENSE" not in library.namelist():
            raise ValueError("缺少能源库许可说明")
    for path in archive.namelist():
        if path.endswith(".class") and "/resonance/check/" in path:
            raise ValueError("测试类进入附加模组 " + path)


def check_item(archive, labels, name, kind):
    """检查背包图标、资源模型与两种语言的名称是否齐全"""
    item = read(archive, ASSETS + "items/" + name)
    model = item["model"]["model"].split(":")[1]
    read(archive, ASSETS + "models/" + model)
    for translations in labels:
        if not translations.get(f"{kind}.{NAMESPACE}.{name}"):
            raise ValueError("物品缺少译名 " + name)


def check_block(archive, labels, name):
    """方块从背包到放置再到拆除，物品标识保持一致"""
    check_item(archive, labels, name, "block")
    loot = read(archive, DATA + "loot_table/blocks/" + name)
    entries = loot["pools"][0]["entries"]
    if len(entries) != 1 or entries[0]["name"] != NAMESPACE + ":" + name:
        raise ValueError("回收物品有误 " + name)
    return read(archive, ASSETS + "blockstates/" + name)["variants"]


def check_wild_plants(archive, labels):
    """新群系使用稀疏小簇，不能再被多层计数器放大，建筑上方也要留空"""
    for plant, fallback, groups in PATCHES:
        variants = check_block(archive, labels, plant)
        if set(variants) != {"age=0", "age=1", "age=2"}:
            raise ValueError("植物生长阶段不完整 " + plant)
        for state in variants.values():
            path = state["model"].split(":")[1]
            read(archive, ASSETS + "models/" + path)
            archive.getinfo(ASSETS + "textures/" + path + ".png")
        features = read(archive, "data/sapphirelogic/worldgen/placed_feature/vale/" + plant)
        attempts = 1
        protected = False
        for rule in features["placement"]:
            if rule["type"] == "minecraft:count":
                attempts = attempts * rule["count"]
            if rule["type"] == NAMESPACE + ":outside_buildings":
                protected = True
        if attempts > MAX_WILD_ATTEMPTS or attempts < groups or not protected:
            raise ValueError("野生植物密度或建筑避让异常 " + plant)
    village = build_vale(powered=True)
    total = 0
    for position, plant in village.blocks.items():
        height = position[1]
        if 64 <= height <= 68 and plant in FIELD_PLANTS:
            total = total + 1
    if total > MAX_VALLEY_PLANTS:
        raise ValueError("回声谷地面植被过密 " + str(total))
    print("Vale ground plants", total)


def check_machines(archive, labels):
    """每种机器都应能合成、旋转、拆回，两个预览包无需附加模组"""
    mineable = read(archive, "data/minecraft/tags/block/mineable/pickaxe")
    if NAMESPACE + ":tape_reader" in mineable["values"]:
        raise ValueError("读带机应只在共用电路包中登记一次")
    for name, builder, surface, renderer in MACHINES:
        variants = check_block(archive, labels, name)
        for direction in ("north", "south", "east", "west"):
            for stage in range(4):
                state = variants[f"facing={direction},stage={stage}"]
                model = state["model"].split(":")[1]
                read(archive, ASSETS + "models/" + model)
        full_name = NAMESPACE + ":" + name
        if mineable["values"].count(full_name) != 1:
            raise ValueError("镐采集标签遗漏或重复 " + name)
        recipe = read(archive, DATA + "recipe/" + name)
        if recipe["result"]["id"] != full_name:
            raise ValueError("装配结果与方块不一致 " + name)
        read(archive, DATA + "advancement/recipes/" + name)
    if ASSETS + "items/gate_panel.json" in archive.namelist():
        raise ValueError("临时闸板不应作为单独物品")
    template = waterworks.build()
    minimum, maximum = template.bounds()
    if minimum != [-11, -9, -9] or maximum != [12, 23, 9]:
        raise ValueError("试玩图纸边界改变，请核对水面与底座坐标")
    if archive.read("data/sapphirelogic/structure/examples/waterworks.nbt") != template.encode():
        raise ValueError("湖畔水工坊模板未更新")


def check_resonator(archive):
    """以最终配方检查烘焙、节拍原料和透镜的用途"""
    for name, kind in (("bread_from_flour", "smelting"), ("smoked_bread", "smoking")):
        recipe = read(archive, DATA + "recipe/" + name)
        if recipe["type"] != "minecraft:" + kind or recipe["ingredient"] != NAMESPACE + ":flour":
            raise ValueError("面粉烘焙设备或原料不对 " + name)
        if recipe["cookingtime"] != 200 or recipe["result"] != {"id": "minecraft:bread", "count": 1}:
            raise ValueError("面包产量或耗时不对 " + name)
    for name in ("sapphire_motor", "sapphire_dynamo", "resonance_lift"):
        recipe = read(archive, DATA + "recipe/" + name)
        if NAMESPACE + ":resonant_lens" in recipe["key"].values():
            raise ValueError("机器配方仍然需要透镜 " + name)
    for name in ("amethyst", "sapphire", "glass"):
        read(archive, DATA + "tags/item/resonator/" + name)
    for name in ("paired_oscillators", "focused_lamps"):
        recipe = read(archive, DATA + "recipe/" + name)
        if recipe["result"]["count"] != 2:
            raise ValueError("谐振产物的合成数量不对 " + name)


def check_material_tags(archive):
    """电机和电池共用一种铜线，原料始终保留不依赖其他模组的选择"""
    expected = {
        "power/copper_wire": ("sapphirelogic:copper_wire", "c:wires/copper"),
        "mill/sapphire": ("sapphirelogic:sapphire", "c:gems/sapphire"),
        "resonator/sapphire": ("sapphirelogic:sapphire", "c:gems/sapphire")
    }
    for tag, pair in expected.items():
        values = read(archive, DATA + "tags/item/" + tag)["values"]
        common = {"id": "#" + pair[1], "required": False}
        if pair[0] not in values or common not in values:
            raise ValueError("缺少默认原料或可选通用标签 " + tag)
    for machine in ("sapphire_dynamo", "sapphire_motor", "sapphire_cell"):
        recipe = read(archive, DATA + "recipe/" + machine)
        if recipe["key"]["W"] != "#" + NAMESPACE + ":power/copper_wire":
            raise ValueError("绕组铜线不一致 " + machine)
    for tag in ("flours", "flours/wheat"):
        flour = read(archive, "data/c/tags/item/" + tag)
        if flour["replace"] or NAMESPACE + ":flour" not in flour["values"]:
            raise ValueError("面粉标签没有正确追加 " + tag)


def check_workshop(archive):
    """只检查完整附加包，另外两份纯数据包仍沿用原版建筑与花草"""
    labels = []
    for language in ("en_us", "zh_cn"):
        labels.append(read(archive, ASSETS + "lang/" + language))
    check_power_api(archive)
    check_wild_plants(archive, labels)
    check_machines(archive, labels)
    check_resonator(archive)
    check_material_tags(archive)
    for language in labels:
        for tag in ("tag.item.c.flours", "tag.item.c.flours.wheat"):
            if not language.get(tag):
                raise ValueError("通用面粉标签缺少译名 " + tag)
        for name in ("resonance_kiln", "flour", "amethyst_grit", "resonant_sapphire", "resonant_lens"):
            if not language.get("item.sapphirelogic." + name + ".lore.1"):
                raise ValueError("缺少物品说明 " + name)
        if not language.get("item.sapphirelogic.resonance_kiln.lore.2"):
            raise ValueError("谐振器缺少第一步操作提示")
    for product in ("flour", "amethyst_grit", "resonant_sapphire", "resonant_lens", "sapphire_cell"):
        check_item(archive, labels, product, "item")
    battery = read(archive, DATA + "recipe/sapphire_cell")
    if battery["result"]["id"] != NAMESPACE + ":sapphire_cell":
        raise ValueError("电池合成结果不正确")
    print("Verified", len(MACHINES), "machines and energy API", ENERGY)
