"""只从中英文文稿生成书页，演示场景由游戏客户端独立搭建"""
import json
from pathlib import Path
import re
import sys

SOURCE = Path(__file__).resolve().parent
COMMON_CHAPTERS = 6
CHAPTER = re.compile(r"## (\d{2}) (.+)")
PAGE = re.compile(r"### (\d{2})\.(\d{2}) (.+)")


def read_chapters(language):
    """保留作者手动断行，每个粗体标签和下面的文字对应一个演示状态"""
    path = SOURCE / (language + ".md")
    chapters = []
    page = None
    paragraph = None
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith(("# ", "> ")):
            continue
        chapter = CHAPTER.fullmatch(line)
        entry = PAGE.fullmatch(line)
        if chapter:
            if int(chapter.group(1)) != len(chapters) + 1:
                raise ValueError("章节编号不连续 " + line)
            chapters.append({"title": chapter.group(2), "pages": []})
            page = None
            paragraph = None
        elif entry:
            pages = chapters[-1]["pages"]
            if int(entry.group(1)) != len(chapters) or int(entry.group(2)) != len(pages) + 1:
                raise ValueError("页码不连续 " + line)
            page = {"title": entry.group(3), "parts": []}
            pages.append(page)
            paragraph = None
        elif page is None:
            raise ValueError("正文没有对应的书页 " + line)
        elif line == "---":
            # 同一小节里的可选段落沿用原文，不给它额外加一行标题
            paragraph = {"title": "", "body": ""}
            page["parts"].append(paragraph)
        elif line.startswith("**") and line.endswith("**"):
            paragraph = {"title": line[2:-2], "body": ""}
            page["parts"].append(paragraph)
        else:
            if paragraph is None:
                paragraph = {"title": "", "body": ""}
                page["parts"].append(paragraph)
            if paragraph["body"]:
                paragraph["body"] = paragraph["body"] + "\n"
            paragraph["body"] = paragraph["body"] + line
    return chapters


def structure(chapters):
    """两个语言版本要有相同的页数、段落和周期变量，避免切换语言后指向别的步骤"""
    shape = []
    for chapter in chapters:
        pages = []
        for page in chapter["pages"]:
            parts = []
            for part in page["parts"]:
                if not part["body"]:
                    raise ValueError("手册出现空段落 " + page["title"])
                parts.append(part["body"].count("{period}"))
            if not parts:
                raise ValueError("手册出现空页 " + page["title"])
            pages.append(parts)
        shape.append(pages)
    return shape


def write_volume(folder, namespace, language, chapters):
    """将通用章节与附加章节分开，基础版不携带谐振界的教程"""
    directory = folder / "assets" / namespace / "handbook"
    directory.mkdir(parents=True, exist_ok=True)
    value = json.dumps(chapters, ensure_ascii=False, indent=2)
    (directory / (language + ".json")).write_text(value + "\n", encoding="utf-8")


def main(output):
    """打包前检查中英稿，再按版别输出独立资源"""
    chinese = read_chapters("zh_cn")
    english = read_chapters("en_us")
    if structure(chinese) != structure(english):
        raise ValueError("手册的中英文段落或周期变量未对齐")
    for language, chapters in (("zh_cn", chinese), ("en_us", english)):
        write_volume(output / "common", "sapphirelogic", language, chapters[:COMMON_CHAPTERS])
        write_volume(output / "resonance", "sapphirelogic_resonance", language, chapters[COMMON_CHAPTERS:])


if __name__ == "__main__":
    main(Path(sys.argv[1]))
