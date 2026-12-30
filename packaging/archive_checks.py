"""共用的安装包资源读取和中英文校验，不依赖游戏客户端"""
import json
import re

PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?s|%%|%")
CHINESE_TEXT = re.compile(r"[\u3400-\u9fff]")


def require(condition, message):
    """打包错误直接中断，避免把残缺的文件放入发布目录"""
    if not condition:
        raise ValueError(message)


def read_json(archive, path):
    """资源缺失时同时报告文件名和包内路径"""
    if path not in archive.namelist():
        raise ValueError(f"{archive.filename} 缺少 {path}")
    return json.loads(archive.read(path))


def argument_numbers(text, key):
    """把普通占位符和带编号的占位符都转成参数编号，允许英文调整词序"""
    numbers = []
    position = 1
    for match in PLACEHOLDER.finditer(text):
        if match.group() == "%%":
            continue
        require(match.group() != "%", "占位符格式有误 " + key)
        if match.group(1) is None:
            numbers.append(position)
            position = position + 1
        else:
            number = int(match.group(1))
            require(number > 0, "占位符编号必须从 1 开始 " + key)
            numbers.append(number)
    return sorted(numbers)


def check_languages(archive, assets):
    """逐项核对安装包内的中英文文本和插入参数，防止英语客户端依赖回退显示"""
    chinese = read_json(archive, assets + "lang/zh_cn.json")
    english = read_json(archive, assets + "lang/en_us.json")
    missing = set(chinese).symmetric_difference(english)
    require(not missing, assets + " 中英文语言键不一致 " + str(sorted(missing)))
    for key, phrase in english.items():
        translation = chinese[key]
        require(isinstance(phrase, str) and phrase.strip(), "英文译文为空 " + key)
        require(isinstance(translation, str) and translation.strip(), "中文译文为空 " + key)
        require(not CHINESE_TEXT.search(phrase), "英文译文中含有中文 " + key)
        expected = argument_numbers(translation, key)
        require(argument_numbers(phrase, key) == expected, "中英文占位符不一致 " + key)
    return {"en_us": english, "zh_cn": chinese}


def item_name(result):
    """从不同年代的合成结果中取出物品注册名"""
    if isinstance(result, str):
        return result
    return result.get("id", result.get("item"))
