"""把演算庭的旧版模板安放过程分散到多个游戏刻，沿用原有进度标记"""

ROOT = "data/sapphirelogic/function/resonance/tide_computer/"
BUILD = ROOT + "build.mcfunction"
WAIT = ROOT + "wait_1.mcfunction"
FUNCTION = "sapphirelogic:resonance/tide_computer/"
PROGRESS = "storage sapphirelogic:tide_computer"
PER_STEP = 2
COLD_RETRY_SECONDS = 4


def retry(payload):
    """第一次仍在一秒后检查。冷启动时保留原来的十五次重试，给旧版光照引擎留足时间"""
    source = payload.decode("utf-8")
    task = "schedule function " + FUNCTION + "wait_1 "
    previous = task + "1s replace"
    if source.count(previous) != 1:
        raise ValueError("演算庭的入口重试方式已经改变")
    interval = str(COLD_RETRY_SECONDS) + "s replace"
    return source.replace(previous, task + interval).encode("utf-8")


def save(target, name, lines):
    """交给同一份旧版命令转换器处理目录、提前返回和条件"""
    path = ROOT + name + ".mcfunction"
    content = ("\n".join(lines) + "\n").encode("utf-8")
    target.write(path, content)


def stages(archive, target):
    """每次从第一段未完成的模板开始，已完成的部分不会因为第二个玩家到达而重建"""
    original = archive.read(BUILD).decode("utf-8").splitlines()
    checks = original[:2]
    steps = original[2:-1]
    complete = original[-1]
    if len(steps) % 2 != 0 or "ready set value 1b" not in complete:
        raise ValueError("演算庭建造函数的进度规则发生了变化")

    # 每个模板都有一条放置命令和一条结果检查，两条必须在同一刻完成
    count = len(steps) // 2
    for first in range(0, count, PER_STEP):
        stop = min(first + PER_STEP, count)
        name = "install_" + str(first)
        flag = "{part_" + str(stop - 1) + ":1b}"
        part = steps[2 * first:2 * stop]
        if flag not in part[-1] or "run return fail" not in part[-1]:
            raise ValueError("缺少演算庭建造标记 " + flag)
        # 只有最后一组真正成功后，传送入口才会把等待中的玩家送到面板前
        destination = "function " + FUNCTION + name
        if stop == count:
            part.append(complete)
            checks.append(destination)
        else:
            part.append("schedule function " + FUNCTION + "resume 1t replace")
            gate = "execute unless data " + PROGRESS + " " + flag
            checks.append(gate + " run return run " + destination)
        save(target, name, part)
    save(target, "build", checks)

    # 复用入口的玩家、距离和维度检查，离场后停止建造。重新进入仍可从上次的进度继续
    entry = archive.read(ROOT + "wait_1.mcfunction").decode("utf-8")
    for line in entry.splitlines():
        if line.endswith("run function " + FUNCTION + "poll"):
            save(target, "resume", [line])
            return
    raise ValueError("找不到演算庭的区块检查入口")
