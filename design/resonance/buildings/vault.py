"""在算盘石座背面开一条窄梯。检修口从正面看不到，也不会占用主板线路"""
from treasure.expedition import VAULT


def store_register(site):
    """支护位于浮岩内部，开盖空间和梯井分别留空"""
    x, y, z = VAULT.point
    entrance = z - 1
    site.box((x - 1, y - 1, z - 2), (x + 1, y + 1, z + 1), "polished_tuff")
    site.put(x, y, z, "air")
    site.put(x, y + 1, z, "air")
    VAULT.place(site)
    for height in range(y, 1):
        site.put(x + 1, height, entrance, "polished_tuff")
        site.put(x, height, entrance, "ladder[facing=west]")
    site.put(x, 1, entrance, "dark_oak_trapdoor[facing=south,half=top,open=false]")
