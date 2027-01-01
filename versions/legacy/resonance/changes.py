"""给接口适配脚本共用的定位方法，原方法移动时直接报告差异"""
import re


def drop_import(text, name):
    """移除这一版已经不再使用的类型"""
    return re.sub(r"^import .*\." + name + r";\n", "", text, flags=re.MULTILINE)


def add_import(text, path):
    """把新依赖放在包名之后，同一个类只引入一次"""
    line = "import " + path + ";\n"
    if line in text:
        return text
    return text.replace("\n\n", "\n\n" + line, 1)


def section(text, start, stop, replacement):
    """替换两个固定标记之间的版本差异，保留下一个方法的开头"""
    first = text.index(start)
    last = text.index(stop, first + len(start))
    return text[:first] + replacement + text[last:]


def method(text, signature, replacement):
    """替换一个完整的顶层类方法，包括原来的方法说明"""
    pos = text.index(signature)
    first = text.rindex("    /**", 0, pos)
    last = text.index("\n    }", pos) + len("\n    }")
    return text[:first] + replacement.rstrip() + text[last:]
