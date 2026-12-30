"""从 Loom 生成的同一份电路包制作两个独立安装包"""
import json
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

from archive_checks import read_json
from inspect_jar import check_edition

METADATA = "fabric.mod.json"
RESONANCE = "sapphirelogic_resonance"


def prepare_metadata(shared, edition, description, extension):
    """保留共用的存档 ID，确保组合版只接受同一批构建的内部模块"""
    info = read_json(shared, METADATA)
    info["name"] = "SapphireLogic · " + edition.capitalize()
    info["description"] = description
    info["custom"]["sapphirelogic:edition"] = edition.capitalize()
    if edition == "combined":
        info["jars"] = [{"file": "META-INF/jars/" + extension.name}]
        info["depends"][RESONANCE] = "=" + info["version"]
    else:
        info.setdefault("breaks", {})[RESONANCE] = "*"
    return info


def write_file(archive, name, content):
    """使用固定时间，避免仅因打包时间变化而生成不同的文件"""
    entry = ZipInfo(name)
    entry.compress_type = ZIP_DEFLATED
    archive.writestr(entry, content)


def bundle(shared, archive, metadata, extension):
    """保留 Loom 清单和所有共用文件，谐振界在自己的资源包中加载"""
    for entry in shared.infolist():
        if entry.filename != METADATA:
            archive.writestr(entry, shared.read(entry))
    content = json.dumps(metadata, indent=2, ensure_ascii=False)
    write_file(archive, METADATA, (content + "\n").encode("utf-8"))
    if extension:
        write_file(archive, metadata["jars"][0]["file"], extension.read_bytes())


def assemble(edition, description, source, target, extension):
    """先验证临时文件，成功后一次性替换上次构建的同一版安装包"""
    target.parent.mkdir(parents=True, exist_ok=True)
    pending = target.with_suffix(".pending")
    try:
        with ZipFile(source) as shared:
            info = prepare_metadata(shared, edition, description, extension)
            with ZipFile(pending, "w") as archive:
                bundle(shared, archive, info, extension)
        check_edition(pending, edition, info["version"], info["depends"]["minecraft"])
        pending.replace(target)
        print("EDITION OK", target.name)
    finally:
        pending.unlink(missing_ok=True)


if __name__ == "__main__":
    addon = None
    if len(sys.argv) == 6:
        addon = Path(sys.argv[5])
    assemble(sys.argv[1], sys.argv[2], Path(sys.argv[3]), Path(sys.argv[4]), addon)
