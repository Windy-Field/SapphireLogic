"""水轮、传动轴、磨石和铜件的像素材质，旋转部件和机壳用相同的色板"""
import random
from pipeline.pixels import Tile
from pipeline.manifest import NAMESPACE

# 顺序与客户端 Foundry 中的色号一一对应，每组依次是阴影、主色和高光
FINISHES = {
    "iron": ("212433", "393846", "51535a"),
    "rim": ("363342", "55525b", "77747a"),
    "brass": ("a86429", "e5a64c", "ffe9a3"),
    "copper": ("844120", "bd643a", "f19756"),
    "oak": ("85522a", "ad7341", "cf945c"),
    "walnut": ("542e20", "80442b", "995639"),
    "shadow": ("21191f", "422723", "5d3729"),
    "edge": ("4e3027", "744537", "a26341"),
    "sea": ("154346", "276462", "358783"),
    "patina": ("2f6968", "41928a", "7ec1ab"),
    "glass": ("143888", "1575cf", "5ad6ff"),
    "silver": ("8d96a1", "c1c6cd", "e4ebea"),
    "stone": ("736c69", "999086", "bbb5a8"),
    "grit": ("524f50", "766d67", "90867b"),
    "leather": ("34252b", "5b3b34", "754636"),
    "amethyst": ("603ba6", "a378ef", "e0caff"),
    "sapphire": ("081866", "0a3ab7", "205eff"),
    "aqua": ("1384df", "47caff", "bcfbff"),
    "ice": ("57ccff", "bbf8ff", "f3ffff"),
    "midnight": ("0d1531", "16224a", "25365f"),
    "violet": ("432964", "6a41bb", "a06dea"),
    "lilac": ("b184fe", "eac8ff", "fff5ff")
}
WOOD = ("oak", "walnut", "shadow", "edge", "leather")
FOLDER = "assets/" + NAMESPACE + "/textures/"
# 与 WorksTexture 的采样范围一致，原图和最小一级缩略图都保留边缘
ATLAS_SIZE = 512
CELL_WIDTH = 128
CELL_HEIGHT = 64
COLUMNS = 4


def surface(name):
    """沿着木纹放浅色短线，石头和金属保留不规则的细小色差"""
    dark, base, light = FINISHES[name]
    tile = Tile(base, 16)
    seed = list(FINISHES).index(name) + 97
    generator = random.Random(seed)
    if name in WOOD:
        for y in range(0, 16, 4):
            tile.rect(0, y, 16, 1, dark)
            tile.rect(generator.randrange(6), y + 1, generator.randrange(4, 10), 1, light)
            tile.rect(generator.randrange(12), y + 3, 4, 1, dark)
    else:
        for index in range(24):
            tile.rect(generator.randrange(15), generator.randrange(16), 2, 1, generator.choice([light, dark]))
        tile.rect(0, 0, 16, 1, light)
        tile.rect(0, 15, 16, 1, dark)
        tile.rect(0, 1, 1, 14, light)
        tile.rect(15, 1, 1, 14, dark)
    return tile


def icon(rows, palette):
    """按十六格像素表制作原料的透明物品图标"""
    tile = Tile("", 16)
    if len(rows) > 16:
        raise ValueError("物品图标过高")
    first = (16 - len(rows)) // 2
    for index in range(len(rows)):
        row = rows[index]
        if len(row) > 16:
            raise ValueError("物品图标过宽")
        for x in range(len(row)):
            if row[x] != ".":
                tile.rect(x, first + index, 1, 1, palette[row[x]])
    return tile


def flour():
    """纸包开口和一条靛蓝扎带，形状区别于盐粒和蓝晶粉"""
    colors = {"#": "563424", "b": "9b6743", "s": "d2a471", "t": "f3cc8f",
              "w": "fff0be", "a": "fff9e0", "x": "324b67", "y": "48879c"}
    return icon([
        ".....##..##.....",
        "....#tt##st#....",
        "....#swwaas#....",
        ".....#ysxx#.....",
        "....#yttsxx#....",
        "...#awtttssb#...",
        "...#wttwttss#...",
        "..#wwttaatssb#..",
        "..#wttwtttssb#..",
        "..#wtwwttsssb#..",
        "..#stttssbbb##..",
        "...##sbbb###....",
        ".....####......."
    ], colors)


def wafer():
    """薄片的紫色切边包着对称铜触点，中心留出一条亮纹"""
    colors = {"#": "291944", "d": "503087", "m": "8856b7", "l": "bd91ff",
              "h": "f7e0ff", "c": "ca6935", "g": "ffca75"}
    return icon([
        ".....######.....",
        "...##hhlllm##...",
        "..#hhlldddmlm#..",
        ".#cllldggdmmlc#.",
        ".#ggldghhgdmgc#.",
        ".#mggghllhgggc#.",
        ".#mmlhlllhllmd#.",
        ".#dmmghhhgmddd#.",
        "..#ddmgggmddc#..",
        "...##ddccdd##...",
        ".....######....."
    ], colors)


def resonant_sapphire():
    """蓝色晶柱被两道亮紫波纹环绕，便于与原矿区分"""
    colors = {"#": "101441", "d": "162ba0", "m": "115de9", "l": "27bfff",
              "h": "ceffff", "v": "9860f2", "p": "edcaff"}
    return icon([
        ".......##.......",
        "......#hl#......",
        ".....#hllm#.....",
        "....#hllmmd#....",
        "...v#llmmdd#v...",
        ".vp.#llhmdd#.pv.",
        ".p..#lmhmdd#..p.",
        "..pv#mmhmdd#vp..",
        "...vppppppppv...",
        "....#mmlmdd#....",
        ".....#mldd#.....",
        "......#ld#......",
        ".......##......."
    ], colors)


def lens():
    """八边形铜框与切面晶体，平直的上下边缘在背包里仍能辨认"""
    colors = {"#": "412838", "c": "ad5836", "b": "f5934d", "g": "ffdd8e", "h": "e5ffff",
              "a": "66ccff", "s": "1d75ce", "v": "5143a6", "d": "30225e"}
    return icon([
        "....########....",
        "...#ggggbbbc#...",
        "..#gb######bc#..",
        ".#gb#hhaass#bc#.",
        ".#g#hhaasssv#c#.",
        ".#g#haasssvv#c#.",
        ".#b#aasssvvv#c#.",
        ".#b#asssvvvd#c#.",
        ".#b#ssvvvavd#c#.",
        ".#b#svvvavdd#c#.",
        ".#cc#vvaddd#bc#.",
        "..#cc######cc#..",
        "...#cccccccb#...",
        "....########...."
    ], colors)

def cell():
    """深蓝外壳配上铜帽和一道青色的晶体高光，底部给电量条留白"""
    colors = {
        "#": "13132e", "b": "75351f", "c": "c2693b", "l": "f7b968", "g": "f4e4a6",
        "n": "101c60", "d": "0825a0", "s": "165bea", "a": "42c0ff", "w": "c8faff"
    }
    return icon([
        "......####......",
        "......#gl#......",
        "....###cc###....",
        "...#lglclccb#...",
        "...#ccbbbcbb#...",
        "....#awsdsn#....",
        "....#asdddn#....",
        "....#asdadn#....",
        "....#ssawsn#....",
        "....#dsasdn#....",
        "....#ndddnn#....",
        "...#ccbbbcbb#...",
        "...#llccccbb#...",
        "....########...."
    ], colors)


def textures(pack):
    """固定零件用独立贴图，活动零件共用带安全边距的材质表"""
    sheet = Tile("222033", ATLAS_SIZE)
    for index, name in enumerate(FINISHES):
        tile = surface(name)
        pack.files[FOLDER + "block/works/" + name + ".png"] = tile.encode(4)
        left = index % COLUMNS * CELL_WIDTH
        top = index // COLUMNS * CELL_HEIGHT
        for y in range(CELL_HEIGHT):
            for x in range(CELL_WIDTH):
                sheet.pixels[top + y][left + x] = tile.pixels[y % 16][x % 16]
    pack.files[FOLDER + "entity/works.png"] = sheet.encode(4)
    products = {"flour": flour(), "amethyst_grit": wafer(), "resonant_lens": lens()}
    products["resonant_sapphire"] = resonant_sapphire()
    products["sapphire_cell"] = cell()
    for name, tile in products.items():
        pack.files[FOLDER + "item/" + name + ".png"] = tile.encode(2)
        model = NAMESPACE + ":item/" + name
        pack.write_json(f"assets/{NAMESPACE}/models/item/{name}.json", {
            "parent": "minecraft:item/generated", "textures": {"layer0": model}
        })
        pack.write_json(f"assets/{NAMESPACE}/items/{name}.json", {
            "model": {"type": "minecraft:model", "model": model}
        })
