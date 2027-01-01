# 蓝晶逻辑信号测试

[交叉线测试](java/dev/sapphirelogic/verification/signals/CrossingCheck.java) 会铺好六种走向的蓝晶和红石上层，检查九组电平和八分之一格的碰撞高度。[触电测试](java/dev/sapphirelogic/verification/signals/ShockCheck.java) 逐刻读取生物的实际生命值。全套铁甲组同时施加抗性提升 V，确认每 10 刻仍会损失 1.32 点生命。另测铁傀儡、皮革靴、盖板、断电、跳过粉线和致死伤害。

测试使用当前工作区的蓝晶电路，不需要谐振界。开始采样前会放置读带机，检查八拍循环、四档计时、前后输出和取出纸带时的断电行为。[延时器测试](java/dev/sapphirelogic/verification/signals/DelayCheck.java)在四个朝向逐档检查 1～20 刻的输入和输出，并排放五块板，分别送入单刻脉冲、持续信号和四刻脉冲。另有一条串联线路用 5 刻与 9 刻两块板核对总延时。然后用[存储单元测试](java/dev/sapphirelogic/verification/signals/MemoryCheck.java)验证四种朝向下的全部 16 个四位数、三格长并排粉线、两刻时钟移位、复位、拆分与重接。单块输出转弯、相邻时钟和四位接线柱的断线与恢复也单独检查。测试模块由独立的 Gradle 启动脚本加载，正常启动和发布包均不包含它。

[宽寄存器和区块测试](java/dev/sapphirelogic/tools/memory/RegisterCheck.java)会检查 64 位整排去重、断缝、采样后拆板和数据端卸载。26.4 另用原版测试玩家核对七种门、双层铺线、寄存器读数和读带机进度。显式加载谐振界后还会检查四个函数入口、结构注册、旧名别名和七项紫色挑战的类型及经验。

## 复测

项目根目录的 PowerShell 可以直接运行下列命令。Python 只使用标准库，Java 环境和六版本构建相同。

| 目的 | 命令 |
| --- | --- |
| 26.4 快速试跑 | `python -B src/signalTest/run.py --versions 26.4 --quick` |
| 只跑指定版本 | `python -B src/signalTest/run.py --versions 1.20.1 1.21.1` |
| 六个版本完整采集 | `python -B src/signalTest/run.py` |
| 批量地形变化补测 | `python -B src/signalTest/run.py --load` |
| 重新统计地形补测 | `python -B src/signalTest/run.py --report-only --load` |
| 从已有六版记录生成报告 | `python -B src/signalTest/run.py --report-only` |
| 按信号保真要求检查已有六版记录 | `python -B src/signalTest/run.py --report-only --strict` |

依赖已经缓存时可加 `--offline`。指定版本采样后，单独生成报告时也传入相同的 `--versions`。每次采样会在 `build/signal-lab` 下创建新的临时测试世界。同一模式和版本的记录会被后一次采样覆盖。

- 常规模式先执行各版 Gradle `check`，再由 Fabric GameTest 服务器生成记录。采集成功只表示试验完整执行，具体异常见报告。
- 严格模式也会检查短脉冲、脉宽变化、方向差异、异或毛刺和端口平移。发现差异后写完报告再返回退出码 2。这次六个版本的常规与地形严格检查都没有触发诊断。
- 快速模式取四角和中心共 5 个位置，适合确认环境和复现部分问题。正式结论使用完整的 256 个位置。

「并排红蓝线」同时记录直连红石灯、经过转换器的红石灯、蓝晶指示灯和漏斗。蓝晶线通电时，直连红石灯始终熄灭，转接的灯亮起，漏斗停止搬运。测试还会在已通电的线路旁放置铁活板门和红石灯，检查放置顺序和旧存档残留的灯光。

## 怎样搭建

每个场景先搭建真实方块，等待 14 刻稳定，再在同一游戏刻内先改变输入，后读各测点。每个测点一刻读一次。同一刻内的先后次序另读预约队列。结果不会反写到逻辑门。100 个区块先同时按下普通蓝晶按钮，确认均在 20 刻松开。若中途区块停止处理预约刻或采样不连续，本次测试无效。

1. [实验调度](java/dev/sapphirelogic/verification/signals/Experiment.java) 将普通试验放在四组互不接触的高度，平移与接线柱试验等所有其他场景结束后再开始。
2. [场景清单](java/dev/sapphirelogic/verification/signals/TestPlan.java) 收录 52 种配置。每种配置对同一批原点分别朝北、东、南、西摆放。每版 53,248 次搭建。
3. [测试夹具](java/dev/sapphirelogic/verification/signals/Circuit.java) 的坐标表示向前和向右的格数。旋转时以整套电路为单位，门的朝向和各支路同时变化。
4. [队列记录](java/dev/sapphirelogic/verification/signals/QueueReading.java) 只读服务器原有的预约。到期刻和优先级相同时，较小的子序号排在前面。
5. [校验](report/checks.py) 独立检查输入、双输入门、地形、信号隔离和转换。[诊断](report/analysis.py) 对比方向、平移和排队次序。[严格模式](report/regression.py) 给出回归条件。

## 文件

完整报告在 `build/signal-lab/full/Report.html`，快速模式使用 `quick` 目录。浏览器可以离线切换版本、方向和实验，按游戏刻查看电平，点击位置图复查坐标。

| 文件 | 用途 |
| --- | --- |
| `signals.csv` | 每行是一处测点从第 0 刻到最后一刻的原始读数，每个字符对应一刻。十六级信号用 0 至 f 表示 |
| `queue.csv` | 两个预约的到期刻、优先级和子序号。顺序为 first 或 second。missing 表示有一方没排队，different 表示不可直接按子序号比较 |
| `report.xml`、`complete.txt` | Fabric 原始结果和该版本完成标记 |
| `compare.csv`、`metrics.json` | 六版对比和详细统计 |
| `Evidence.zip` | 原始数据、对比表和交互页面的合并归档 |

每条记录的 `x,y,z` 是试验锚点。跨区块统计包含线路和设备占用的水平区块。测试区域不是连续铺满的地图，位置图按原点对 16 取余排格。比较平移的两次试验时，除指定的一格外，其他坐标一致。

## 远处石块对照

补测在单独的 `build/signal-lab/load` 下生成 `load.csv`、`load.json` 和 `Terrain.zip`。每种条件有四个方向，每方向 256 台。每台三次触发，只有第二次附近改变石块。脚本同时复核第一次、第三次与无改动基线一致，并检查旁置组的石块没有落进任何一台检测器的水平范围。补测与快速模式分开运行。

[本次测试结论与复现步骤](Findings.md)
