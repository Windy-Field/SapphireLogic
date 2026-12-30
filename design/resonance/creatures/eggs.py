"""根据物种外观绘制独立的刷怪蛋，标准物品模型允许资源包替换"""
from pipeline.manifest import NAMESPACE
from pipeline.pixels import Tile

# 主色取自毛皮、羽毛或工作服，彩色斑纹在小尺寸下也能辨别职业
PALETTES = {
    "glimmer_hart": ("B7794C", "86E8EF", "antler"),
    "copperback": ("3B807A", "FF994E", "shell"),
    "lantern_moth": ("EADDAE", "D87C32", "wings"),
    "chime_ram": ("CDDCE7", "596491", "horn"),
    "reed_otter": ("845237", "FFD49C", "paw"),
    "bellfinch": ("5588AC", "FFD476", "wing"),
    "reedback": ("698449", "CFE68A", "shell"),
    "miller": ("D7BA8C", "884629", "wheel"),
    "clockmaker": ("374F7A", "FFC876", "clock"),
    "field_farmer": ("EDC761", "63733E", "wheat"),
    "river_fisher": ("4E8A8E", "BCDDEE", "fish"),
    "indigo_weaver": ("59487F", "D3A2ED", "weave"),
    "echo_prowler": ("503961", "BC8FFF", "wings"),
    "clockwork_soldier": ("216069", "FFBC60", "key"),
    "rust_warden": ("AB5634", "7FDBC0", "bell"),
    "gale_kite": ("354264", "89E5FF", "wing"),
    "beacon_ray": ("235F87", "81F6F1", "ray"),
    "pendulum_colossus": ("225456", "FFB347", "pendulum"),
    "copper_knight": ("A94F31", "76F7ED", "shield"),
}
MARKS = {
    "key": (".####.", "#.##.#", ".####.", "..##..", "..###.", "..##.."),
    "ray": ("..##..", "#.##.#", "######", ".####.", "..##..", "...#.."),
    "shield": (".####.", "######", "#.##.#", "#.##.#", ".####.", "..##.."),
    "pendulum": (".####.", "#....#", "#..#.#", ".##.#.", "..##..", "..##.."),
    "antler": ("#....#", "#.##.#", "##..##", ".####.", "..##..", "..##.."),
    "shell": ("..##..", ".#..#.", "#.##.#", "#.##.#", ".#..#.", "..##.."),
    "wings": ("#....#", "##..##", "######", ".####.", "##..##", "#....#"),
    "horn": (".####.", "#....#", "#.##.#", "#..#.#", ".##..#", "....#."),
    "paw": ("..##..", "#....#", "#.##.#", ".####.", "######", ".#..#."),
    "wing": ("....##", "..####", ".####.", "####..", "..#...", ".#...."),
    "wheel": ("#..#..", ".#.#.#", "..###.", ".###..", "#.#.#.", "..#..#"),
    "clock": (".####.", "#.#..#", "#.#..#", "#.##.#", "#....#", ".####."),
    "wheat": ("..#...", "#.#.#.", ".###..", "#.#.#.", ".###..", "..#..."),
    "fish": ("......", "..##.#", "######", "######", "..##.#", "......"),
    "weave": (".#..#.", "######", ".#..#.", ".#..#.", "######", ".#..#."),
    "bell": ("..##..", ".####.", ".#..#.", ".#..#.", "######", "..##.."),
}
# 轮廓两侧各留两格，避免在创造物品栏里显得过大
LEFT = (6, 5, 4, 4, 3, 3, 2, 2, 2, 2, 2, 3, 4, 6)


def shade(color, factor):
    """按固定比例改变明暗，保持同一蛋壳的色相一致"""
    output = ""
    for channel in bytes.fromhex(color):
        value = min(255, round(channel * factor))
        output = output + format(value, "02X")
    return output


def paint_shell(shell, spots, mark):
    """上缘受光，右下侧压暗，中心保留六像素宽的物种斑纹"""
    tile = Tile(None, 16)
    outline = shade(shell, 0.37)
    for row, start in enumerate(LEFT):
        for column in range(start, 16 - start):
            edge = min(column, 15 - column)
            color = shell
            if row == 0 or row == len(LEFT) - 1 or edge == start:
                color = outline
            elif edge < LEFT[row - 1] or edge < LEFT[row + 1]:
                color = outline
            elif column >= 11 or row >= 11:
                color = shade(shell, 0.65)
            elif column >= 9 or row >= 9:
                color = shade(shell, 0.83)
            elif column <= 5 or row <= 3:
                color = shade(shell, 1.18)
            tile.rect(column, row + 1, 1, 1, color)
    tile.rect(6, 3, 2, 1, "FFF6DB")
    tile.rect(9, 3, 1, 2, spots)
    tile.rect(4, 5, 1, 2, spots)
    tile.rect(11, 10, 2, 1, shade(spots, 0.82))
    tile.rect(5, 12, 2, 1, shade(spots, 0.8))
    for row, line in enumerate(MARKS[mark]):
        for column, value in enumerate(line):
            if value == "#":
                tile.rect(column + 5, row + 6, 1, 1, spots)
    return tile


def register(pack, addon, species):
    """注册名、双语名称和贴图从同一份物种清单产生"""
    name = species.path + "_spawn_egg"
    addon.text("item." + NAMESPACE + "." + name, species.chinese + "刷怪蛋", species.english + " Spawn Egg")
    folder = "assets/" + NAMESPACE + "/"
    texture = NAMESPACE + ":item/" + name
    shell, spots, mark = PALETTES.get(species.path, ("355883", "87ECFF", "shell"))
    image = paint_shell(shell, spots, mark)
    pack.files[folder + "textures/item/" + name + ".png"] = image.encode(2)
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": texture}}
    pack.write_json(folder + "models/item/" + name + ".json", model)
    pack.write_json(folder + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": texture}})
