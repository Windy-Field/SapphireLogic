# 在独立世界实测演算庭

在项目根目录执行。测试会启动真实的 26.4 客户端，测试存档与截图分别放在 `build/resonance/survey/game/saves` 和 `screenshots`。不访问日常实例的存档。

```powershell
.\design\resonance\build.bat
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PcourtSeed=1324
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PcourtSeed=1324 -PcourtBoot
```

## 多人联机

### 两个独立游戏客户端

在项目根目录运行下面的命令。需要本地已有 26.4 开发依赖，两项都使用离线 Gradle 和实际安装包。

```powershell
python -B design/resonance/verification/pair.py --edition basic
python -B design/resonance/verification/pair.py --edition combined
```

[双客户端脚本](pair.py)先在临时世界启动中文房主，再启动英文访客。测试只监听 `127.0.0.1` 的临时端口，使用本机开发身份，不广播局域网。测试入口禁止打开已有存档。两份进程日志放在 `build/verification/multiplayer/link-<版本>-<编号>`。

1. 两人同时打开同一台读带机。访客打第一孔，房主补第八孔，访客播放，房主切换到每拍 20 刻。两端都要读到 `10000001`，只有访客获得播放进度。
2. 两人同时打开同一张装配台。房主用非门配方，访客用异或门配方。分别从自己的背包补料、装配、快速取走成品，再由服务端核对两份背包。
3. 组合版还会把两人送进同一座自然生成的末班站。两端分别从本地实体读取呼号和 UUID，访客右键报台。脚本逐端核对四枚追踪弹由追踪转为锁定，再检查两端是否看到同一个守卫开甲，按键本身不造成伤害。

### 两至四个角色的专项检查

用 26.4 组合版启动一台隔离客户端。测试在内置服务器里用独立账号和内存网络连接登录额外的原版 `ServerPlayer`。每人有自己的背包、菜单、进度、生命、请求视距和血条消息。客户端的地形加载完成回执也要发送，否则初次进服时原版会保护玩家免受伤害。存档、截图和日志在 `build/compat/26.4/Combined/zh_cn/<测试名>/game`。

```powershell
.\gradlew.bat --offline -I design/resonance/verification/court.gradle runClient -PtestEdition -Pedition=combined -PcourtBackground -PcourtSeed=1417 -PcompatLanguage=zh_cn -PvaleLife=PartyStationRescue
```

换用下表中的 `-PvaleLife` 名称即可复测。给名称追加不同后缀可以分开保留各次记录。日志应同时出现 `VALLEY FINISHED failures=0` 和 Gradle 构建成功。守卫场景取自然生成的建筑，按实际朝向计算坐标。长流程中测试角色会定时恢复生命，以便单独核对回合、结算与断线行为。

| 测试名 | 种子 | 核对内容 |
| --- | --- | --- |
| `PartyWorkshop` | 1324 | 两人同开装配台和读带机，分别检查余料、快速移物、旧窗口、共同纸带和个人播放进度 |
| `PartyFactory` | 1324 | 同刻投料与取物、电池与发电机能量总量、独立触电冷却、四位寄存器、三层升降台的个人目的地和相向发车 |
| `PartyTravel` | 1324 | 三人、两座门芯，一人中途重连。检查充能、回程坐标、落点避让及最后一人离开时停机 |
| `PartyPreview`、`PartyPreviewMixed` | 1324 | 两人请求视距分别为 2 和 2，或 2 和 12。依次共访三处展区，核对建造标记、个人超时、旧入口计时、最后一名访客断线再来和单人返回 |
| `PartyWild` | 1324 | 共用商人、龟与獭，跳过创造玩家的连锁电弧，掠风隼换目标后取消旧俯冲 |
| `PartyClock`、`PartyForge` | 1324、1417 | 两人合作，创造玩家近距离观察，本机旁观。核对进出场血条、模式切换、12 刻内连续两次近战分别扣除 60 和 42 点，以及同刻多次触电 |
| `PartyClockCrowd` | 1324 | 四人参战，核对每波发条兵只翻倍，第三拍每次命中三人，四轮各命中三次 |
| `PartyTargets` | 1417 | 按 4、4、4、4、3、2、1 人排七波，逐刻核对追踪弹数、人员轮换、第二组独立移动、重叠爆心和最后一秒的冻结 |
| `PartyStation`、`PartyStationRescue` | 1417 | 四名角色的中途加入、离场、重连、导弹轮换、复用原实体编号重生时旧导弹与钩爪失效、D 与 U 混发、7 加 8 共用首轮上限、18 轮后两种结算与个人纸带进度 |
| `PartyAlbumVolley` | 1417 | 另加 `-PcourtAlbum`，从第一组导弹发射时起每隔两刻拍一张，检查两名队友各自的落点。联机指南使用 `PartyAlbumVolleyTop` 的第 334 和 338 刻 |
| `PartyAlbumWide` | 1417 | 另加 `-PcourtAlbum`，旁观镜头拍摄三场战斗。当前首页采用第 315、650、912 刻的原始画面 |

双客户端检查覆盖本机连接、双语界面和实际发包。专项检查覆盖服务端多人逻辑和逐连接收包。两组均未模拟公网丢包或大型服务器负载。六个游戏版本的专用服务器电路测试另见[信号复测](#在独立服务器复测信号)。

## 十进制演算室

运行 `./gradlew.bat -Pedition=combined check verifyResonance`。验证先核对现有方块的类型、灯位、导线、门脚、上坡净空和存储单元，再按游戏刻推演接线表。四则各覆盖一万对输入，平方、开方、正弦和余弦各覆盖 100 个输入。每一组都跑正常按键、连续四刻按键和交错间隔三种时序。重复同一枚按钮时要留足弹起时间。每组从等号按下开始计时，核对结果灯没有闪过错误笔画，计入工作灯的 4 刻余亮。另测 864 组中途清零后立即输入下一题的组合。

| 实机方案 | 检查内容 |
| --- | --- |
| `CalculatorFast`、`CalculatorNormal` | 检查按键的视线和操作距离，再分别按 4 刻和 25 刻间隔输入。工作灯第一次熄灭时就检查全部笔画和符号，10 刻后再读一次。查日志中的 `CALCULATOR TIME` 对比 22 道题的耗时 |
| `CalculatorPreviewRemainder` | 依次按 0、5、÷、6、=，检查输入灯和商 0 余 5 的两组输出灯，再俯拍数字键盘 |
| `CalculatorPreviewSine` | 从固定教学入口建站，留下 sin 30° 的读数和一本手册，供试玩副本使用 |
| `CalculatorNormalCancelSineReview` | 用 `-PcourtReview=ValleyReview1161` 重开隔离副本，先核对保存的正弦算式。按 99 × 99 和等号，13 刻后在工作灯亮着时清零，按钮弹起后立即输入 12 + 34，随后检查其余按键 |
| `PostBaseline`、`PostReview` | 主线跨区块转两次弯并升高，副线紧贴主线。检查 0 到 15 的每路输出、底接红石粉、断线补线、双编码端、反向传输和重载。把首轮存档复制到复测目录后用 `-PcourtReview=ValleyReview1170` 重开 |
| `CrossingTracks` | 在基础版与组合版核对上层装卸、两路电平、盖板防护、双拐角、混合交叉和掉落。从客户端左键拆线，在服务器回包之前检查交叉点仍在原位，再核对服务器保留的下层 |

不指定 `-PvaleLife` 时，分别找四种朝向的自然建筑。上层单步时，下层计算 67 + 99，清零后在上层自动运行时再算 99 × 99。两题都要在等号后 80 刻内读到正确答案。布线器只在生成模板时运行，发布包不包含布线器或按键测试代码。

## 触电与三座挑战建筑

在项目根目录执行下列命令。把最后的测试名称换成表内对应的名称。普通守卫战斗检查只保留关键画面。钟庭检查先等中心区块开始模拟实体，再核对巨像的登记和节拍。测试名加上 `Hud` 可保留血条和快捷栏，配合 `-PcourtAlbum` 可以截取 1824 × 1140 的画面。要逐刻查看出场、攻击和退场动作，可在测试名后加 `Reel`，例如 `ForgeBattleFullReel`。使用 `-PcourtBackground` 时，客户端进入测试后隐藏窗口，保留服务端游戏刻和实际渲染画面。截图放在各自的 `build/compat/26.4/<版本>/<语言>/<测试名>/game/screenshots` 目录。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PtestEdition -Pedition=combined -PcourtBackground -PcourtSeed=1324 -PcompatLanguage=zh_cn -PvaleLife=ForgeBattleFull
```

| 测试名 | 检查内容 |
| --- | --- |
| `VenueHintsHud` | 进入末班站、钟庭和锻场，核对生存、创造、和平下的开战小字。用实际的靠近、右键和通电触发战斗，分别检查小字消失 |
| `ListenerStation` | 在真实模板上分两路步行过桥，乘坐两部升降台，按 D、R、U 各采 104 刻波形，核对每处连续 40 刻的长划 |
| `ListenerGuard` | 生存和创造模式都检查挖掘、改线、活塞、边界放置、原版爆炸、读带机、名册、禁止生成和唯一登记。用 `-PcourtReview` 打开测试存档副本会对比原守卫编号，再检查清除后不能手工补刷 |
| `ListenerHookHud` | 九种站位和动作覆盖 D、R、U、高桥、横移闪避、下层站定、直行被拦、拉断钢缆和进入值班室。逐刻检查两钩落点、初伤、两次持续伤害和提前脱离。与齐射冲突时另取一轮 |
| `ListenerBlastHud` | 裸装站定、锁定时横移、进出值班室、跑到原爆心以外再站定。逐刻比对两枚追踪弹和固定弹，复查玻璃、未点燃的 TNT 和箱内物品 |
| `ListenerRun` | 发射后用真实移动键横移。第一波和第三波继续直行，第二波锁定后转弯。分别核对主弹与预判弹的范围、实际伤害和提前量。加 `-PcourtFilm` 记录第三人称画面 |
| `ListenerRescueSprint`、`ListenerBattleSprint` | 先测试超时、答错、应答后不攻击及只打七点，要求同轮再打八点。临时放柱检查绕行。18 轮后自动进入 120 血求救，再检查箭、魔法、爆炸和近战。两种结局都只发一项挑战 |
| `ListenerMotion` | 近看六足支撑、机械发报、导弹预警、开甲与回位。从站台正面检查两侧同时放钩。加 `-PcourtFilm` 可以按游戏刻时间戳记录动作 |
| `Progress` | 用四位寄存器存入 1101，再空手读数。拍摄原版紫色挑战提示后，在测试副本中展开所有节点，核对两页进度的标题、连线和图标 |
| `Journey` | 在新版组合包里分批取得材料，走短名称传送入口，再访问三处群系和五座自然建筑，检查原版进度判定 |
| `InsulationHud` | 测试玩家水平走上盖板和原地安装时的抬升高度，检查每 10 刻的实际扣血、保护 IV 与抗性提升 V、图标、受击位移、铜铁混穿和皮革靴。也可用 `-Pedition=basic` |
| `ForgeBattle`、`ForgeBattleKiln` | 两种屋架和机柜正面的按键距离，435 格带盖线路、三处修复和两格余量，满额后反复回收补线、揭盖、闪避。撞柱后检查斜向绕行、正面绕行、同排双柱和紧贴柱背四个落点 |
| `ForgeBattleFull` | 补线后在三柜之间轮换供电，诱导冲锋，核对 60 次电击、180 点生命、透镜掉落和挑战进度 |
| `ForgeProtection`、`ForgeProtectionOld` | 用锻场入口存档的副本逐格揭盖、再挖、核对掉落、活塞、流水和爆炸，最后收回三处补线。前者测 435 格，后者用于 1.15.0 和 1.15.1 的 355 格旧布局 |
| `ForgeClock`、`ForgeClockKiln` | 在一次性测试副本里逐刻量三柜输出，核对 7 个上升沿、200 刻供电和机房保护。取下末级与门后检查不会自动断电，再用橙钮切断 |
| `ForgeClockDelay`、`ForgeClockDelayKiln` | 只在测试副本中把每柜的十四只非门换成一块 14 刻延时器，重新量取地面线、柜顶接线柱和计数器的通电时长 |
| `ForgeTimer`、`ForgeTimerResume` | 在穹顶副本里只修中柜，通电后保存。再读这份副本，确认重复按键不续时，到期后轮换到边柜 |
| `ArenaClock`、`ArenaForge` | 分别打开钟庭或锻场的入口副本。实测场内和跨界用蛋、发射器、指令、传送、场外试打、结算和管理员重开 |
| `ArenaLegacy` | 使用 1.17.0 双骑士现场副本，验证两份实体数据均保留，只有原守卫接管机关 |
| `ForgePlan`、`ForgePlanKiln` | 俯看两种线路，只在客户端隐藏屋架。检查单路修复、六种换区顺序、同刻操作和每刻亮线数，再试半场边界与门的替换 |
| `ForgePreview`、`ForgePreviewKiln`、`ClockPreview` | 留下未开始挑战的试玩世界。复查时用 `-PcourtReview=ValleyReview1170` 指向已解压的测试副本 |
| `ClockImpact`、`ClockSignal` | 核对 32 刻与 24 刻两档节拍、十二盏时标灯与铜指针、场地保护、原版近战结算和远程免疫。`HammerChecks` 每四分之一刻读取实机模型的关节矩阵，核对金色小锤面着地时的四角高度和锤柄朝向。在三拍中分别存招，测试跳跃、半血换速、分波召唤、停摆和掉落。场上满员时不再出兵，击败或重置后只清走本场士兵 |
| `ClockSquadReel`、`ClockSquadReopen` | 前者读取 `ClockPreview` 的副本，实战中给首批发条兵记号。再把这份战斗现场复制给后者，核对载入后保留波次、腾出四个位置后续波出兵、三波结束不补刷、退场不清走独立个体。两轮都用 `-PcourtReview=ValleyReview1170` |
| `SoldierHud` | 读取鸣石林与铜锈荒原的原版刷怪表，在实际地形找落点。近战测试覆盖电叉的十刻预警、后退躲避、金属增伤、皮革靴、触电图标、同时命中与掉落 |
| `Rays` | 用浮空栈台的真实拉杆和指示灯检查逐光鳐的移动 |

### 报务员模型检查

运行 `./gradlew.bat -I design/resonance/verification/court.gradle checkSignalmanModel -Pedition=combined`。检查前后两块眼窗的实际灯座、两轮 SOS 的逐刻开关、D、R、U 的八位灯样和退场熄灯。每游戏刻另取四个姿态，将可见零件转换到统一坐标，检查同向矩形是否共面或离得过近。只共用一条边的零件不会误报。

[实体间隙检查](src/GrapnelClearance.java) 从每个零件烘焙后的六个面恢复尺寸与朝向。比较前腿、胸甲、滑轨、腕座、双钩和钢缆时，用分离轴定理检查两个方盒是否相交。保留轴销与铰链等装配连接。另放入宽 0.6 格、高 1.8 格的玩家碰撞箱和两层桥板，分别模拟正面、斜向、贴身、拉近和下落。靠站时另以 4.5 格净距测试步行接近、开合甲、SOS 齐射、停机和接回，并检查收音盘和展开的腕座是否都在镜头可见范围内。该检查只在验证任务中运行。

### 末班站实测记录

1.21.0 在 26.4 组合版的独立存档中完成了下列检查。每次发报随机选站，可重复出现同一封来报。测试中的 22 次询问包括刻意安排的超时、错报、未攻击和只打 7 点四次重试。

| 用例 | 观察结果 |
| --- | --- |
| `ListenerBattleSprintPier`，种子 1417 | 完成 18 轮后自动进入 120 血的 SOS。箭、魔法、爆炸、近战分别造成 23、19、17、25 点伤害，最后用魔法击破。全程 54 组齐射，其中 SOS 5 组，逐刻核对追踪和锁定 |
| `ListenerRescueSprintClearance`，种子 7869 | 近战 7 点后重试，过量攻击只再扣 8 点。中后方的 R 站按钮和原始 A 带均不能救援。第八孔补好后完整接收 80 刻，原机留下。全程 54 组齐射，其中 SOS 5 组 |
| `ListenerStationC`，种子 1417 | 两部吊篮各往返一次。按每刻 0.21 格水平位移，左右站之间双向各 268 刻，两侧至中后方各 159 刻。三份连续电平都符合十刻短点和四十刻长划 |
| `ListenerBlastHudGuide`，种子 1324 | 四波飞行均为 30 刻，间隔为 147、137、141 刻。裸装站定、锁定后横移、进值班室、移动后站定分别损失 8、0、0、8 点生命。两枚弹在第 9 刻仍能追踪，第 10 刻到落地保持原位。玻璃、TNT 和箱内纸张完好 |
| `ListenerBlastHudPredict`，种子 1417 | 逆时针旋转 90 度的站台上，四轮伤害分别为 8、0、0、8。第二轮中前两枚导弹改变落点，第三枚保持原位。飞行均为 30 刻，三次间隔为 131、159、132 刻 |
| `ListenerRunFinalClaw`，种子 7869 | 三波预判弹分别在主弹前方 3、6、4 格锁定。两次直行均离开主弹范围，被预判弹击中各损失 8 点。第二波等到锁定后转弯，未受到伤害 |
| `ListenerHookClearance`，种子 1417 | 命中均在发射后第 22 刻。D、R、U 站跌落 5 格，高桥跌落 8 格。预判钩提前约 4.73 格抓住直行玩家。初伤 6 点，第 10、20 刻各再扣 2 点。横向挣脱和进入值班室均只受初伤 |
| `checkSignalmanModel` | 扫描 7,684 个姿态、33,771,972 个面，检查腕座收放、靠站开甲和炮膛后坐叠加，未发现共面重叠或间隔小于 0.025 模型像素的平行面。双钩与邻近零件、玩家和台沿共做 540,067 次精确相交检查，未发现穿插。展开和收拢时的机身与腕座均在可见范围内 |
| `ListenerGuardA` 与读档副本 | 重新进入后守卫编号不变，原装教学牌与旧栅栏移除，箱子与线路仍在。清除后无法手动补刷，未触发进度 |
| `VenueHintsHudC` 和 `VenueHintsHudEnglish` | 中英文客户端均能在开战前看到一行激活方法，三场开战后均为空。另核对了报务员的创造模式提示、和平难度和离场 |

## 演算庭

[Survey](src/Survey.java) 在普通新世界调用原版结构定位，从入口向不同象限寻找四种朝向的演算庭，每个朝向实测一座，逐一确认真实结构记录、边界和旋转。检查期间只用命令调整观察位置和游戏模式。测试不会执行教学站放置函数。

只想检查初次加载时用第二条启动命令。它不碰复位键，用 [CircuitProbe](src/CircuitProbe.java) 对照每一只门的输入与实际输出，并检查相连粉线两端的电平，能定位跨区块台阶的断点。

[Panel](src/Panel.java) 直接按动蓝晶按钮、拉动拉杆，核对设备数和灯位。每个点都要单步、停机、复位并自动运行。最后回到第一座，拨入进借位程序再恢复。组件数量与坐标是独立的验收基准，改设计时要同步核对。客户端退出以后，Gradle 检查本次游戏日志，超时、中断、误读或漏测都会失败。

备份完成后的 `build/resonance/survey/game/logs/latest.log`。生成与这份试玩世界坐标吻合的图纸时，执行下列命令。

```powershell
python -B design/resonance/atlas/export.py --court-log build/resonance/survey/game/logs/latest.log
```

`build/resonance/atlas/plans/CloudCourt.html` 对应第一座自然演算庭，`Computer.html` 对应固定教学站。两份图纸使用同一张接线表。

## 读档和核对

将已关服的试玩存档复制或解压为隔离目录中的 `saves/CloudReview1`，副本根目录需要有 `level.dat`。演算庭副本使用 CloudReview 加数字的目录名。加载副本后先核对玩家所在维度和站位，再按第一次的程序逐灯复查。自动模式期间按游戏刻保存无声演示帧。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PcourtReview=CloudReview1
```

## 回声谷居民与野生生物

下面的命令只用 `build/resonance/field/game` 中的隔离世界。先构建组合版，再从项目根目录执行。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=1
```

[进村试验](src/FieldVisit.java) 从地面入口建村，检查两次到访的居民数量。使用交易菜单的付款格和结果格完成四笔交易，检查两家原有店铺的货币、扣款及蓝晶粉拒收情况。摄影临时摆放的个体不计入入住数量。

[行为试验](src/FieldBehavior.java) 只在隔离的测试场中进行。检查回礼与休息、返回岸边、自卫和脱离、潜行避敌、报险、抬锤提示、退开闪避与留在范围内受击。

[栖息地试验](src/HabitatSurvey.java) 用游戏的实际群系、生成表、落点、光照和碰撞箱规则查找有效候选点，不保证玩家到达时一定已有生物。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Welcome
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Album -PcourtReview=ValleyReview1
```

第一条只建村和清点居民，得到可用于试玩的初始存档。将关服后的世界另存为隔离目录下的 `saves/ValleyReview1`，再执行第二条。读档试验检查出生点和商品库存，在测试副本中调用工作站补货逻辑，核对补货间隔，随后到种子 1324 的四处候选位置拍摄。只更改副本，原存档不参与交易或摄影。

## 昼夜、传送、商人和战斗

这些模式共用 Gradle 测试入口，替换最后的模式名即可切换。应先构建组合版。每次测试有独立的存档，均不应使用个人游玩存档。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Dawn
```

| 模式 | 现场验收 |
| --- | --- |
| `Dawn` | 主世界生存传送、时钟 2 倍速、白天拒眠、夜间入睡、跨日、五位村民的床与工作站、回到入口 |
| `Dawn` 同时检查 | [振荡器](src/ClockTrial.java)的八档波形、[农田](src/FarmTrial.java)的收割与补种、[矿石](src/MineralSurvey.java)的实际数量 |
| `Trade` | 真实建村标记就绪后再检查五张货单，逐笔取走商品，检查支付和库存。合影和睡姿在副本里安排 |
| `Combat` | 隔离区内先检查遮挡、闪避、三段伤害与中立目标保护，再对启用 AI 的铜钟守卫和鸣晶蝠记录蓄力和命中游戏刻 |
| `Delay` | 在主世界用工作台合成延时器，实测调档、短脉冲和存档恢复。以副本重开后核对断电、支撑和掉落 |
| `Handbook` / `HandbookFull` | 在背包和工作台合成蓝晶逻辑手册，检查每页或每步，随后用主手、副手重开，核对翻页与物品索引 |
| `HandbookClicks` / `HandbookClicksCompact` | 用游戏判定的左键操作开关、导航、目录和关闭按钮，分别检查常规和小窗口下的图标边距 |
| `HandbookPause` | 暂停后切换章节、条目、物品、翻页和滚轮，停留 90 刻后比较前后画面，再恢复播放 |
| `HandbookMotion` | 连续记录物品开合与书内演示，基础版显示纸带，组合版显示水轮 |
| `CircuitAlbum` | 开关分别接入与门左右两端，拍摄通电前后的台阶线路。另拍两种矿石、红石强度 13 的译码和单比特转换 |
| `BenchAlbum` | 在带配方查看器的隔离客户端里切换与门、与非门并填料，再打开替代材料页。画面采用正式安装包的物品标签 |
| `Icons` | 分别打开蓝晶电路、功能机械、自然与装饰，核对物品完整性、重复项、蛋的排列和原版分类隔离 |
| `Eggs` | 在临时平台逐枚用主手和发射器生成生物，核对实际类型与数量 |
| `Memory` | [存储单元](src/MemoryTrial.java)的装配、图纸切换、拼接与四位保持。[十六位测试](src/WideRegister.java)单独检查交错输入、红石隔离、拆除支撑和掉落。传入测试世界副本后检查时钟高电平下读档、重新写入和复位 |
| `Survival` | 从矿物和可采材料出发，用服务器配方匹配、装配配方与加工条件核对物品来源 |
| `Altar` | 检查村庄回程祭坛、空地补建和箱子保护，确认离开不会关闭玩家的时钟 |
| `Sanctum` | [定位遗迹](src/SanctumSurvey.java)，[正常开箱、匹配配方、安装门芯和振荡器、往返](src/SanctumTrial.java)，核对未安装振荡器时无法出发 |
| `SpawnReturn` | [十一种回程情况](src/SpawnReturnTrial.java)，覆盖无记录、有效入口、拆除入口、有效床、拆床、地毯、异维度出生点、岩浆块、封闭入口，以及创造模式回程命令的两种落点 |
| `ReturnUpgrade` | 读取一份 1.10.0 回声谷副本，检查原址升级、门芯、振荡器与旧入口失效后的回程 |
| `Trip` | 从测试入口实际触发跨维度传送，在谷内正常保存。再用存档副本验证重启后仍返回个人入口 |

`Trip` 第一次测试在主世界远离出生点的位置搭祭坛。先走下祭坛、拆除火把，最后完成四个周期。把日志中 `COURT WORLD` 对应的世界复制到同一测试目录下的 `ValleyReview9`，再运行下列命令。新副本名称不要与现有副本重名。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=TripReturn -PcourtReview=ValleyReview9
```

### 主世界共鸣遗迹

以下命令在独立世界测试组合版安装包。地形抽样每个种子检查 1,024 个候选区域和 81 个出发位置。表内距离按水平格数计算，样本无法保证每个出生点都在同一范围内。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PtestEdition -PvaleLife=Sanctum -PcourtSeed=41817
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PtestEdition -PvaleLife=SpawnReturn
```

| 26.4 种子 | 通过地形筛选 | 出生点到遗迹 | 距离中位数 | 90% 分位数 |
| ---: | ---: | ---: | ---: | ---: |
| 1324 | 118 | 165 | 209 | 444 |
| 20261227 | 103 | 306 | 355 | 679 |
| 41817 | 131 | 314 | 240 | 508 |

## 远方选址、重访和读带机

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Wild -PcourtSeed=1324
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Outpost -PcourtSeed=1324
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Supplies -PcourtSeed=1324
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Islands -PcourtSeed=1324
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Reader
```

[选址检查](src/SpacingAudit.java) 先把世界种子交给原版散布器，比较 2,800 个候选区块的实际结构边界。只计算选址的部分不会保存整片地形。[实地检查](src/WildTour.java) 再按原版定位结果进入两座村庄、两座潮汐站，检查五位商人、工作站、124 格农田、河床、三座桥和解谜奖励。重访后检查人数及领箱记录。

### 1.7.0 抽检记录

表内为原版选址器返回的结构记录，三个种子各抽 2,800 个候选区块。边界检查包含村庄的缓坡、固定桥头与教学站，各组覆盖的地图范围不同，表中数量不能直接换算为每平方公里的密度。

| 世界种子 | 接受的结构 | 其中村庄 | 完整潮汐站 | 演算庭 | 边界交叠 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1324 | 1,488 | 7 | 89 | 54 | 0 |
| −781234519 | 1,431 | 6 | 80 | 62 | 0 |
| 20261227 | 1,460 | 9 | 89 | 54 | 0 |

此外每个种子实地访问两座村庄和两座完整潮汐站，然后返回第一座村庄和第一座潮汐站。农田有 124 格耕地，五个职业各一人。错误输入 12 不发奖，输入 13 点亮 99 盏环灯，断开后剩 18 盏常亮装饰灯。拆去回信箱后再通电或离开再返回，均不应补发。

[独立遗迹](src/OutpostTour.java) 使用原版定位接口走访五座地面站点、晶簇露岩和七种小浮岛。检查进门台阶、驿站床铺、通向风向台的两段楼梯、桥洞和水下桥墩。有箱子时检查开盖空间和战利品表，没放箱子时检查填充材料和方块实体。

[补给抽样](src/SupplyTour.java) 从游戏注册表读取村庄、浮空栈台和潮汐站的结构处理器，各抽取 4,096 个坐标。同一位置重复处理的结果必须一致。随后在两个固定入口重试首次建造和旧版补给函数，确认柜位和原有建筑保持原样。

[浮岛实地抽样](src/IslandSample.java) 在相隔 1,792 格的 24 个位置分别定位七种独立小岛，读取真实区块里的箱子和填充方块。同一个箱位只计一次。

### 1.14.2 补给抽检

26.4 的测试世界使用种子 `1324`。每种小岛各找 24 座，168 座都在不同的位置，实际有 28 座放着补给。下表记录这一趟的结果。每处独立抽取，所以连续遇到几座没有补给的岛也很常见。

| 悬晶岛 | 铃树岛 | 浮空栈台 | 悬晶拱门 | 中继站 | 记忆库 | 观测台 |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 7 | 4 | 3 | 6 | 3 | 2 | 3 |

另取 4,096 个坐标交给游戏中的结构处理器。浮空栈台和完整潮汐站的普通浮岛补给都保留了 820 个箱子，村庄的普通柜位保留了 1,419 个。两个固定入口各重试 12 次补给函数，原来的箱子和空位均未改变。

[读带机检查](src/ReaderTrial.java) 从客户端手持物品放置机器，打孔后调到 20 刻并在首拍存盘。把新生成的测试世界另存为 `ValleyReview10`，重启后检查供电、档位和拆机掉落。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=ReaderBack -PcourtReview=ValleyReview10
```

### 楼梯通行

`Stairs` 读取正式模板中的方块状态，把两端的楼板与上方遮挡一并铺进隔离测试场。以站立玩家的碰撞箱从上下两端分别走过每一列踏步，抬脚和碰撞均由游戏处理。17 份模板中共识别出 40 条连续通道和 213 级踏步。屋顶、座椅和拱肩不计为上楼路线。

| 测试名 | 使用的测试副本 | 验证内容 |
| --- | --- | --- |
| `LoftFixed` | 修复前已经建村的入口世界 | 补修两块旧楼板，双向走完两列，再模拟玩家重新铺板 |
| `LoftEdited` | 上一步保存的同一副本 | 再次读档后玩家新铺的板仍在 |
| `LoftWild` | 修复前 `Wild` 的野外村庄世界 | 从真实地基和旋转还原磨坊位置，验证两列双向通行 |

`Loft` 系列只在 `-PcourtReview=ValleyReview编号` 指定的临时存档副本执行。测试会修改方块，请勿使用日常游玩世界。

### 测试实际安装包

加上 `-PtestEdition` 后，测试会从类路径排除开发目录，用刚打好的 JAR 检查模组来源、维度、发电机、读带机以及两种矿石的工具和时运掉落。基础版和组合版的独立目录分别是 `build/editions/tests/Basic/game` 和 `build/editions/tests/Combined/game`。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PtestEdition -Pedition=basic -PvaleLife=ReaderBasic
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PtestEdition -PvaleLife=ReaderCombined
```

等客户端关服后，将测试新建的世界复制为目标版测试目录的 `saves/ValleyReview10`，重新执行对应命令并加上 `-PcourtReview=ValleyReview10`。机器分别保持单步和自动状态，检查重载后每 20 刻前进一拍、程序不变且拆机仅掉一张纸带。可以将基础版样本复制到组合版目录验证升级。

## 水工坊、能源与群系

每个方案启动一个独立的 26.4 客户端。以下命令在项目根目录运行，测试之间等上一项关服。测试世界保存在 `build/resonance/field/game/saves`，不读取开发客户端日常使用的 `run/saves`。

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Frontier
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Animals
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Mill
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Drive
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Sluice
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Lift
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=PowerSolo
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=Workshop
```

| 方案 | 验收内容 |
| --- | --- |
| [Frontier](src/FrontierWalk.java) | 定位三个真实群系，各查 101 × 101 格。取样只计目标群系的成熟植株。在原地采收、重复右键、施肥、挖取 |
| [Animals](src/WildlifeTrial.java) | 自然生成候选位置与行为分开检查。关闭生物破坏时暮铃雀不改变花龄，芦背龟只掉一份芦穗，掠风隼俯冲前给玩家反应时间 |
| [Rooms](src/RoomTour.java) | 检查回声谷八个柜位、磨坊二层楼板、信标塔灯座和水工坊的后排工具架 |
| [Mill](src/MillVisit.java)、[Wild](src/WildTour.java) | 在入口和野外村庄沿着大轮检查五段轴与磨机。入口磨坊只放入一份小麦，不另放水或动力 |
| [Drive](src/DriveTrial.java) | 静水、逆流、对顶、堵轮、拆轴、红蓝制动、漏斗、同轴磨制和断轴后恢复加工 |
| [Resonator](src/ResonatorTrial.java) | 振荡器、纸带、两侧接线、常亮、错频、同周期不同波形、满仓、漏斗、旧物取回、拆机和两种原版炉子烘焙 |
| [ResonatorUpgrade](src/ResonatorUpgrade.java) | 读取 1.8.0 水工坊试玩存档副本，检查原位朝向、旧面包和接上振荡器后的加工 |
| [Sluice](src/SluiceTrial.java) | 四个朝向、挡水和放水、原有水源恢复、玩家与障碍物保护、拆除清理 |
| [Lift](src/LiftTrial.java) | 三站手选、角点地址 0 和 1、上升沿、途中过障、主动离开、目标拆除和空车清理 |
| [PowerSolo](src/PowerTrial.java) | 铜口方向、撤销和提交、每刻限流、红蓝隔离、功率分摊、异地磨麦、禁止循环发电、断轴、满电比较器 |
| [Workshop](src/WorkshopTour.java) | 由正常模板在湖上搭工坊，演示水渠、机械磨坊、烟熏炉、晶体谐振器、吊篮和电池。结束时把玩家留在甲板上 |

### 真实模组联动

当前版的查看器、Jade、外部材料和供电测试共用[联动测试入口](../../../src/compatTest/README.md)。下面保留单独指定能源模组路径的用法。

组合版内嵌 [Team Reborn Energy API](https://github.com/TechReborn/Energy) 5.0.0。测试另外安装了 [Tech Reborn 6.3.0](https://modrinth.com/mod/techreborn/version/yzLJiqcQ) 和 [Energized Power 3.0.17](https://modrinth.com/mod/energized-power/version/Za0jfLAn) 的 26.4 Fabric 发行包。不要把测试用的第三方模组加入本体资源。

把这两份 JAR 放在项目的 `build/resonance/compat` 中，可执行以下测试。只测一个模组时使用 `PowerTech` 或 `PowerEnergized`，参数只提供相应文件。复核能源库单独加载时可以用 `PowerAPI`，参数只提供官方 `energy-5.0.0.jar`。

```powershell
$folder = Resolve-Path "build/resonance/compat"
$tech = Join-Path $folder "TechReborn-6.3.0.jar"
$energized = Join-Path $folder "energizedpower-3.0.17+26.4.x-fabric.jar"
$mods = $tech + [IO.Path]::PathSeparator + $energized
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=PowerBoth "-PpowerMods=$mods"
```

[联动用例](src/GuestGrid.java) 先把外部储能箱直接接到发电机，检查「本机初始电量 + 期间发电量 − 本机剩余电量」是否等于箱子实际增加的电量。再用模组自己的铜缆物品铺两段线，用储能箱的输出面给蓝晶电动机充电。以下是同一场试验的读数，各列的测量时段不同。

| 26.4 实装模组 | 储能箱直接接收 | 手持电池单次接收 | 穿过两段铜缆后，箱内电量 | 电动机收到 |
| --- | ---: | ---: | ---: | ---: |
| Tech Reborn | 70 刻，1,096 E | 32 E | 520 E | 760 E |
| Energized Power | 47 刻，376 E | 2 E | 552 E | 824 E |

### 在独立服务器复测信号

在上面两份科技模组的基础上，额外加载构建出的谐振界 JAR，用项目已有的信号实验检查服务器端加载和通断、方向、短脉冲。日常运行不带试验代码，测试实例在 `build/signal-lab` 下。

```powershell
$addon = Resolve-Path "build/resonance/sapphirelogic-resonance-1.21.0+26.4.jar"
$loaded = $addon.Path + [IO.Path]::PathSeparator + $mods
.\gradlew.bat -I src/signalTest/lab.gradle check runServer -PsignalSuite=quick "-PsignalMods=$loaded"
python -B src/signalTest/run.py --versions 26.4 --quick --report-only --strict
```

### 读档与连续拍摄

测试关服后只复制对应试验世界到同一保存目录下的新文件夹 `ValleyReview` 加数字。给 `PowerReopen` 或 `WorkshopReview` 传 `-PcourtReview=ValleyReview180`。前者复核满电与比较器，后者检查教程存档的物品、两台机器电量、磨麦进度和升降台。两者需要分别使用自己的副本。普通工坊复查还会触发资源重载，确认缩小贴图重新上传成功。

`ClockArcReel` 加上 `-PcourtFilm` 会以每秒 5 刻拍摄上弦、落锤和退场，画面文件名带有实际世界时间。普通战斗的节拍不变。

`Mill`、`Workshop` 和 `WorkshopReview` 加上 `-PcourtFilm` 可在选定机位连续保存实际渲染帧。拍摄时服务器降至每秒八刻，结束前恢复二十刻。文件名末尾记录千分之一游戏刻，剪辑时按正常游戏速度换算。普通启动不安装录制回调。

### 运动部件与帧间隔

运行 `-PvaleLife=Motion` 会在独立世界中设置三个观察点和 8 × 8 组设备。每组一只水轮机、一段传动轴、一座磨坊和一台发电机。开始和结束时都要确认 256 个部件实际在转。近处和远处均使用八条直边，轮箍相邻两段共用顶点，镜头移到轮心之外时仍按整个转轮的范围判断是否可见。

在自己的测试实例里记录帧间隔时，可先固定窗口和帧率上限。两次必须使用相同设置，验收完成后恢复原设置。此次使用原版资源、四级缩小贴图和 150 帧上限，关闭垂直同步及云。没有改动日常实例的选项。

[帧间隔记录](src/FrameMeter.java)和[连续截图](src/TourRecorder.java)使用不同的时间段。测量期间保持正常游戏速度，先让每个机位预热，再统计相邻渲染帧之间的时间。服务器另取最近 100 个游戏刻。下表为改用八边形前的第一轮优化，来自同一台电脑、同一种子、1440 × 900 的隔离开发客户端。该客户端的帧数还受窗口状态和驱动限制，数值用于对照，不代表其他硬件的帧率。

| 机位 | 帧间隔中位数，毫秒 | 帧间隔第 95 百分位，毫秒 | 服务器每刻中位耗时，毫秒 |
| --- | ---: | ---: | ---: |
| 正面 40 格 | 41.54 → 33.21 | 45.13 → 37.44 | 5.11 → 4.62 |
| 背对机组 | 34.48 → 33.19 | 37.01 → 36.57 | 4.78 → 4.42 |
| 正面 57 格 | 39.58 → 33.65 | 42.19 → 37.07 | 5.05 → 4.74 |

给基准与修改后的两次运行分别加 `-PcourtFilm`，用不同的方案名区分截图。要保留当前代码并复用同版旧包，在基准测试中加入 `-PmotionReference=旧版谐振界的JAR路径`。该选项只对 Motion 方案生效，日常启动不读取测试包。以下示例只读取本机已有的截图。

```powershell
java "-Djava.awt.headless=true" design/resonance/verification/measure/FrameChanges.java build/resonance/field/game/screenshots MotionBase MotionSmoothB
```

[亮度检查](measure/FrameChanges.java) 每个机位取 48 个等间隔游戏刻，比较 46 组三帧序列。单轮取右侧避开左边落水。只有同一像素先亮后暗或先暗后亮，并且两次亮度差都至少为 12，才计一次。正常转动的轮廓也会计入，所以应结合相同距离的实机画面判断。

| 观察区域 | 优化前 | 优化后 |
| --- | ---: | ---: |
| 大轮 20 格 | 1.4989% | 1.3074% |
| 大轮 54 格 | 1.2626% | 0.3649% |
| 大轮 98 格 | 1.1286% | 0.0601% |
| 机组 57 格 | 0.7844% | 0.3853% |

### 八边形轮箍的最终对照

换成八边形后，分别用 `MotionReference` 载入优化前的安装包、用 `MotionFinal` 测试当前包。两次机组均有 256 台设备在运行。验收端会在录制时释放鼠标，自动检查相机站位与朝向。中途移动视角的一轮已丢弃。

| 同机位连续三帧 | 修改前 | 八边形版本 |
| --- | ---: | ---: |
| 大水轮 20 格 | 1.4850% | 1.5427% |
| 大水轮 54 格 | 1.2597% | 0.3661% |
| 大水轮 98 格 | 1.1049% | 0.1366% |
| 机组 57 格 | 0.8386% | 0.3101% |

20 格处没有测到下降。这个指标会把正常的轮缘和铜包角扫过画面也算进去，两版轮廓不同，不能直接当成材质闪烁概率。远景和整排机组的反复跳变均减少。

| 观察方向 | 帧间隔中位数，毫秒 | 第 95 百分位，毫秒 | 服务器每刻中位耗时，毫秒 |
| --- | ---: | ---: | ---: |
| 正面 40 格 | 44.75 → 33.65 | 48.27 → 36.90 | 4.78 → 4.89 |
| 背对机组 | 34.44 → 33.01 | 39.33 → 36.76 | 4.69 → 4.73 |
| 正面 57 格 | 37.85 → 33.30 | 42.32 → 37.38 | 4.96 → 4.96 |

服务器耗时接近，主要收益在客户端。测试只用开发机和原版资源，未覆盖所有显卡和光影包。

### 采集密度复核

种子 1324，保持定位起点与搜索范围一致。暮铃林、琥珀苇泽和风蚀台地分别搜索 101 × 101 格，统计群系边界内的目标成熟植株。三处依次从 82、211、331 株降为 17、50、69 株。这是样本区的变化，不能直接换算成全维度平均密度。

回声谷单独统计模板高度 64～68 的地面花草，调整后从 705 株降到 305 株。构建验证还会检查建筑避让、各生长阶段的材质、机件掉落、配方和能源库版本。

## 独立预览数据包

```powershell
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=PreviewGround
.\gradlew.bat -I design/resonance/verification/court.gradle runClient -PvaleLife=PreviewLogic
```

两次测试都不加载谐振界内部模块。测试客户端将所选 ZIP 中的内容作为唯一一份谐振界资源包载入，检查独立时钟、自然村庄与农田。蓝晶逻辑版还检查两种高空建筑的底面高度。预览世界分别保存在 `build/resonance/preview` 下。

所有现场验证只在显式传给 Gradle 的独立启动配置中生效。完整游戏文件、生成的存档和截图都不进入正式模组 JAR。
