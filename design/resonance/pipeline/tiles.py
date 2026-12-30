"""把超过原版结构尺寸的大型建筑拆成相邻的小模板"""


from pipeline.structure import Structure


def write_tiles(pack, site, folder, origin=(0, 0, 0)):
    """以区块边缘为分界，每个小模板最多 32 × 40 × 32，原点只在摆放时平移"""
    minimum = site.bounds()[0]

    tiles = {}
    for point, state in site.blocks.items():
        x, y, z = point
        key = (x // 32, (y - minimum[1]) // 40, z // 32)
        if key not in tiles:
            tiles[key] = Structure("part_" + str(len(tiles)))
        tile = tiles[key]
        tile.put(x, y, z, state)
        if point in site.block_entities:
            tile.block_entities[point] = site.block_entities[point]
    commands = []
    for tile in tiles.values():
        low = tile.bounds()[0]
        x = low[0] + origin[0]
        y = low[1] + origin[1]
        z = low[2] + origin[2]
        path = folder + "/" + tile.name
        pack.files["data/sapphirelogic/structure/" + path + ".nbt"] = tile.encode()
        command = f"place template sapphirelogic:{path} {x} {y} {z}"
        if folder == "computer":
            # 主板模板已保存实际连线状态，避免每铺一粒粉就重算整片尚未放完的电路
            command = command + " none none 1 0 strict"
        commands.append(command)
    return commands
