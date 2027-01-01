"""基础版和组合版共享的蓝晶电路进度"""
from progress.tree import NAMESPACE, READER, Tree, operation

GATES = ("and_gate", "or_gate", "not_gate", "nand_gate", "nor_gate", "xor_gate", "xnor_gate")


def circuits(game):
    """从一颗蓝宝石分出布线、装配、记忆和节拍实验"""
    tree = Tree(game, "stone")
    tree.add("circuits", None, NAMESPACE + "sapphire",
             ("蓝晶逻辑", "Sapphire Logic"),
             ("获得一颗蓝宝石", "Obtain a sapphire"),
             tree.collect([NAMESPACE + "sapphire"]))
    tree.add("handbook", "circuits", NAMESPACE + "handbook",
             ("等等，有说明书？", "Wait, There's a Manual?"),
             ("获得一本《蓝晶逻辑手册》", "Obtain a SapphireLogic Field Guide"),
             tree.collect([NAMESPACE + "handbook"]))
    wiring(tree)
    assembly(tree)
    timing(tree)
    return tree


def wiring(tree):
    """让玩家从普通布线走到上下两层独立布线和红蓝互转"""
    tree.add("blue_dust", "circuits", NAMESPACE + "sapphire_dust",
             ("粉墨登场", "Dust the Beginning"),
             ("把蓝晶粉装进背包", "Obtain sapphire dust"),
             tree.collect([NAMESPACE + "sapphire_dust"]))
    tree.add("crossing", "blue_dust", NAMESPACE + "insulating_cover",
             ("上下铺，别串门", "No Sparks Between Us"),
             ("给蓝晶线装上绝缘盖板，再在上面铺一层粉", "Lay dust on top of an insulated sapphire wire"),
             operation(), "goal")
    tree.add("bridge", "crossing", NAMESPACE + "signal_bridge",
             ("自古红蓝出电路", "Roses Are Red, Wires Are Blue"),
             ("获得红蓝转换器", "Obtain a signal bridge"),
             tree.collect([NAMESPACE + "signal_bridge"]))
    tree.add("four_lanes", "bridge", NAMESPACE + "signal_post",
             ("四位一体", "A Bit Crowded"),
             ("获得蓝晶编译码器和四位接线柱", "Obtain a sapphire codec and a four-bit signal post"),
             tree.collect([NAMESPACE + "sapphire_codec", NAMESPACE + "signal_post"]), "goal")


def assembly(tree):
    """装配台认实际产物，拿到别人做好的门不会增加装配计数"""
    tree.add("bench", "handbook", NAMESPACE + "assembly_bench",
             ("装，接着装", "Some Assembly Required"),
             ("获得蓝晶装配台", "Obtain a sapphire assembly bench"),
             tree.collect([NAMESPACE + "assembly_bench"]))
    tree.add("first_gate", "bench", NAMESPACE + "and_gate",
             ("这就算入门了？", "Gate Expectations"),
             ("在装配台亲手装配任意一种逻辑门", "Assemble a logic gate at the bench"),
             operation())
    gates = {}
    for name in GATES:
        gates[name] = {"trigger": "minecraft:impossible"}
    tree.add("all_gates", "first_gate", NAMESPACE + "xor_gate",
             ("七门全过，没挂科", "Certified Gatekeeper"),
             ("亲手装配与、或、非、与非、或非、异或、同或七种门",
              "Assemble AND, OR, NOT, NAND, NOR, XOR and XNOR gates"),
             gates, "challenge", 50)
    tree.add("hold_bit", "bench", NAMESPACE + "memory_cell",
             ("关我什么事？", "I Know What You Did Last Tick"),
             ("存入 1，关掉数据输入，空手查看仍亮着的存储单元",
              "Store a 1, switch D off, then check the lit cell with an empty hand"),
             operation(), "goal")
    tree.add("thirteen", "hold_bit", NAMESPACE + "sapphire_lamp",
             ("装个 13 还得四位", "Four Bits of Bad Luck"),
             ("空手查看从时钟端到复位端依次存着 1101 的四位寄存器",
              "Read 1101 from clock to reset on a four-bit register with an empty hand"),
             operation(), "challenge", 50)


def timing(tree):
    """振荡器和纸带分别展示固定节拍与玩家编排的节拍"""
    tree.add("oscillator", "circuits", NAMESPACE + "amethyst_oscillator",
             ("振振有词", "Good Vibrations"),
             ("获得紫晶振荡器", "Obtain an amethyst oscillator"),
             tree.collect([NAMESPACE + "amethyst_oscillator"]))
    tree.add("delay", "oscillator", NAMESPACE + "sapphire_delay",
             ("刻意拖延", "Better Late Than Lever"),
             ("获得蓝晶延时器", "Obtain a sapphire delay"),
             tree.collect([NAMESPACE + "sapphire_delay"]))
    tree.add("eight_beats", "delay", READER,
             ("有板有眼", "Punch It!"),
             ("在读带机上播放一张既有孔又有空白的纸带",
              "Play a tape with at least one hole and one blank beat"),
             operation(), "goal")
