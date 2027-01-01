"""把新版地标、拼图放置和树木模板接到旧版数据注册表"""
import materials
import terrain


def feature(source, target):
    """用同一组结构模板生成花林，用原生方块放置器生成可采收植物"""
    if source["type"] == "minecraft:template":
        templates = []
        for model in source["templates"]:
            templates.append(model["data"]["id"])
        return {"type": "sapphirelogic_resonance:grove", "config": {"templates": templates}}
    block = source["to_place"]
    state = materials.state(block["id"], block.get("properties", {}), target.materials)
    provider = {"type": "minecraft:simple_state_provider", "state": state}
    return {"type": "minecraft:simple_block", "config": {"to_place": provider}}


def placement(data, target):
    """旧版随机偏移共用一个水平范围，实际的东西与南北半径相同"""
    for rule in data["placement"]:
        if rule["type"] == "minecraft:offset":
            horizontal = rule["x"]
            span = {"type": "minecraft:uniform", "value": {"min_inclusive": horizontal["min"],
                                                           "max_inclusive": horizontal["max"]}}
            if not target.java17:
                span.update(span.pop("value"))
            rule.clear()
            rule.update({"type": "minecraft:random_offset", "xz_spread": span, "y_spread": 0})
        if rule["type"] == "minecraft:block_predicate_filter":
            for test in rule["predicate"].get("predicates", []):
                if test.get("tag") == "minecraft:air":
                    test.pop("tag")
                    test["type"] = "minecraft:matching_blocks"
                    test["blocks"] = ["minecraft:air", "minecraft:cave_air"]
    return data


def chest_rules(rules, directions):
    """结构处理器先检查原始方向再旋转建筑。相同方向的几种铜箱只抽样一次"""
    lookup = {}
    for rule in rules:
        test = rule["input_predicate"]
        if test["predicate_type"] != "minecraft:random_block_match":
            raise ValueError("补给箱出现了未知的抽样条件")
        updated = dict(rule)
        updated["input_predicate"] = {"predicate_type": "minecraft:random_blockstate_match",
                                      "probability": test["probability"]}
        lookup[test["block"]] = updated

    result = []
    for facing, kinds in directions.items():
        selected = lookup.get(kinds[0])
        for kind in kinds:
            if lookup.get(kind) != selected:
                raise ValueError("同一朝向的补给箱需要不同的抽样规则 " + facing)
        if selected is None:
            continue
        # 未命中随机规则的方向保留原来的战利品表，桥头和磨坊的箱子不会被木板替代
        rule = dict(selected)
        condition = dict(selected["input_predicate"])
        props = {"facing": facing, "type": "single", "waterlogged": "false"}
        condition["block_state"] = {"Name": "minecraft:chest", "Properties": props}
        rule["input_predicate"] = condition
        result.append(rule)
    if not result:
        raise ValueError("补给箱抽样规则没有对应的箱子")
    return result


def processor(name, data, target):
    """保护建筑的方块集合转成旧版标签，补给箱替换规则改用旧版完整方块状态"""
    site = name.rsplit("/", 1)[1].removesuffix(".json")
    for entry in data["processors"]:
        if entry["processor_type"] == "minecraft:protected_blocks":
            target.protected = entry["value"]
            entry["value"] = "#sapphirelogic:vale/preserve"
        for rule in entry.get("rules", []):
            output = rule["output_state"]
            if isinstance(output, str):
                rule["output_state"] = materials.state(output, {}, target.materials)
            else:
                rule["output_state"] = materials.state(output["id"], output.get("properties", {}), target.materials)
            if target.classic:
                rule.pop("block_entity_modifier", None)
        if "rules" in entry and site in target.chests:
            entry["rules"] = chest_rules(entry["rules"], target.chests[site])
    return data


def caves_structure(data):
    """1.18.2 将群系、刷怪选项和地标自己的配置分开保存"""
    settings = dict(data)
    feature = settings.pop("type")
    biomes = settings.pop("biomes")
    overrides = settings.pop("spawn_overrides")
    settings.pop("step")
    settings.pop("terrain_adaptation")
    return {"type": feature, "biomes": biomes, "adapt_noise": False, "spawn_overrides": overrides, "config": settings}


def convert(name, data, target):
    """根据资源目录选择相应的旧版格式"""
    if target.caves:
        if "/worldgen/structure/" in name and "/tags/" not in name:
            return caves_structure(data)
        if "/dimension/" in name:
            data["generator"]["seed"] = 0
        if "/worldgen/noise_settings/" in name:
            return terrain.caves_settings(data, target.surface)
    if target.early and "/worldgen/template_pool/" in name:
        namespace = name.split("/")[1]
        path = name.split("/worldgen/template_pool/")[1].removesuffix(".json")
        data["name"] = namespace + ":" + path
    if "/dimension_type/" in name:
        return terrain.dimension(data, target)
    if "/worldgen/noise_settings/" in name:
        return terrain.settings(data, target.surface)
    if "/worldgen/density_function/" in name:
        return terrain.density(data)
    if "/worldgen/noise/" in name:
        values = [data["base_amplitude"]] * data["octave_count"]
        return {"firstOctave": data["base_octave"], "amplitudes": values}
    if "/worldgen/biome/" in name and "/tags/" not in name:
        return terrain.biome(data, target)
    if "/worldgen/feature/" in name:
        return feature(data, target)
    if "/worldgen/placed_feature/" in name:
        return placement(data, target)
    if "/worldgen/processor_list/" in name:
        return processor(name, data, target)
    return data
