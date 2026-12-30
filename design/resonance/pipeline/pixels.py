"""运行谐振界的独立构建脚本时，也从设计目录读取共用的像素工具"""
import sys
from pathlib import Path

DESIGN = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(DESIGN))
from common.pixels import Tile, chunk

__all__ = ["Tile", "chunk"]
