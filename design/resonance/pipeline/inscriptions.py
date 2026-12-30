"""由原版告示牌显示短提示，使用玩家自己的字体"""


def sign(site, x, y, z, lines, color="white"):
    """放置朝南的原版发光告示牌，绝不覆盖线路"""
    point = (x, y, z)
    if point in site.blocks or (x, y - 1, z) not in site.blocks:
        raise ValueError("标牌没有位置 " + str(point))
    site.put(x, y, z, "dark_oak_sign[rotation=0]")
    lettering(site, point, lines, color)


def lettering(site, point, lines, color):
    """壁挂标签和立式标牌都使用原版字体和发光墨囊"""
    if len(lines) > 4:
        raise ValueError("告示牌最多放四行文字")
    # 原版列表中的字段类型必须相同，箭头、数字和空行也写成文本组件
    messages = []
    for line in lines:
        if isinstance(line, str):
            messages.append({"text": line})
        else:
            messages.append(line)
    while len(messages) < 4:
        messages.append({"text": ""})
    front = {"messages": messages, "color": color, "has_glowing_text": True}
    site.block_entities[point] = {"id": "minecraft:sign", "is_waxed": True, "front_text": front}
