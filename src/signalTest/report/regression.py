"""严格模式检查信号保真与位置无关性。采集模式也会展示相同的诊断结论"""


def warnings(info):
    """根据同一版实测结果指出仍需处理的项目，避免把已知异常硬编码成正确答案"""
    findings = []
    total = info["samples"]
    if info["binary"]["differences"] > 0:
        findings.append("双输入门与逐刻真值表不一致")
    for name, count in info["devices"].items():
        if count:
            findings.append(name + " 信号不一致")
    if info["stable"]["hold"] != total * 4 or info["stable"]["clock"] != total * 4:
        findings.append("长脉冲锁存或反馈时钟不稳定")
    for name, count in info["integrity"].items():
        if count:
            findings.append(f"{name} 有 {count} 份完整波形不符")
    tests = info["results"]
    for gap in (0, 1, 2, 5):
        name = "gap_" + str(gap)
        if min(tests[name]) < total:
            findings.append(f"两非门间 {gap} 格时出现单刻脉冲丢失")
        if min(tests[name + "_wide"]) < total:
            findings.append(f"两非门间 {gap} 格时两刻脉宽改变")
    for name in ("edge_1_1", "edge_-1_1", "edge_1_3", "edge_-1_3"):
        if len(set(tests[name])) > 1:
            findings.append(name + " 有方向差异")
    if max(tests["split_1"]) > 0 or max(tests["split_-1"]) > 0:
        findings.append("等深分流异或门出现假脉冲")
    for change in ("repeat", "reverse", "east", "south", "up"):
        if info["placements"][change]["changed"] > 0:
            findings.append("端口检测器的对照产生不同波形 " + change)
    return findings
