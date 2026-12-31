# 蓝晶逻辑 · SapphireLogic

Minecraft Java 版 · Fabric　[下载 1.19.0](#安装与版本) · [玩家指南](docs/Playing.md) · [谐振界](design/resonance/README.md) · [更新记录](docs/Versions.md) · [English](docs/Compatibility.en.md)

蓝晶粉和红石粉都能控制活塞、铁门和漏斗，紧挨着铺也不会互相通电

蓝晶线只分通电（1）和断电（0），只要沿途的区块保持加载，线路再长，信号也不会减弱

**基础版**里可以搭电路、做存储器，还能给纸带打孔，让灯按你排好的节奏闪烁<br>
**组合版**包含全部基础版内容，还能去谐振界修复机关，给云上的计算机编写程序

## 蓝晶电路

### 接通线路

用铁镐或更好的镐开采蓝晶矿石，挖到的第一颗蓝宝石可以和一本书合成《蓝晶逻辑手册》

再把两颗蓝宝石放进合成栏，磨成八份蓝晶粉<br>
用四份做一盏蓝晶指示灯，一份做一只蓝晶拉杆，再用剩下的三份粉把它们连起来

<details>
<summary>矿石和合成配方</summary>

| 中间两块是蓝晶矿石和深层蓝晶矿石 | 暂停手册里的演示，可以转到背面看接线 |
| :---: | :---: |
| [![中间是两种蓝晶矿石，两侧是红石矿石](docs/screenshots/ores.png)](docs/screenshots/ores.png) | [![手册演示一段延时 14 刻的线路](docs/screenshots/handbook/delay.png)](docs/screenshots/handbook/delay.png) |

1. 工作台中央放一块荧石，上下左右各放一份蓝晶粉，合成蓝晶指示灯
2. 同一行紧挨着放两块铜锭，合出四卷精铜丝
3. 拿一卷放在蓝晶粉正下方，合出蓝晶触点，再和普通拉杆合成蓝晶拉杆

</details>

打开拉杆，粉线变成浅蓝色，灯也跟着亮起来<br>
关掉拉杆后，粉线马上变暗，灯却还会多亮 4 刻，所以检查短脉冲时，直接看粉线更准

踩到通电的蓝晶粉会触电，穿上皮革靴或给脚下的线装上[绝缘盖板](docs/Playing.md#触电和绝缘)都能防电

### 逻辑门

再放一只蓝晶拉杆，用[蓝晶装配台](docs/Playing.md#蓝晶装配台)做一个与门<br>
两只拉杆分别接到与门的左右两侧，指示灯接在正面

| 只打开左边的拉杆，灯还没亮 | 再打开右边的拉杆，灯就亮了 |
| :---: | :---: |
| [![与门的右侧输入还没通电](docs/screenshots/wiring-off.png)](docs/screenshots/wiring-off.png) | [![两侧蓝晶线沿台阶接入与门](docs/screenshots/wiring.png)](docs/screenshots/wiring.png) |

两只拉杆都开着时，把与门换成异或门，灯反倒灭了<br>
试着关掉其中一只拉杆，灯又会亮起来，因为异或门只在恰好有一路通电时才输出 1

<details>
<summary>线路交叉和红石灯的接法</summary>

两条线需要[交叉](docs/Playing.md#交叉接线)时，给下层蓝晶粉装上盖板，再对着盖板顶面铺另一条线，两层也可以各拐一个弯

| 两条蓝晶线交叉 | 上层改铺红石粉 |
| :---: | :---: |
| [![蓝晶粉从绝缘盖板上方通过](docs/screenshots/crossing.png)](docs/screenshots/crossing.png) | [![红石粉从盖板上方经过](docs/screenshots/mixed-crossing.png)](docs/screenshots/mixed-crossing.png) |

红石灯只认红石信号，在灯前加一块[红蓝转换器](docs/Playing.md#红石与蓝晶互转)，空手右键切到蓝晶转红石，让红色触点朝向灯

</details>

### 存储单元

把[蓝晶存储单元](docs/Playing.md#蓝晶存储单元)接在拉杆和灯之间，背面接拉杆，正面接灯，左侧再接一只拉杆当时钟

先打开背面的拉杆，再打开左边的时钟，灯就亮了<br>
这时关掉背面的拉杆，哪怕等上几秒，灯也不会灭

![四位寄存器，蓝色晶体和上排灯保存着 1101，下方四个拉杆已改为 0010](docs/screenshots/memory/hold.png)

图中四块存储单元共用左边的时钟，下方的输入已经改成了 `0010`，上面的灯还显示着原来的 `1101`

把时钟关掉再打开，四盏灯才会一起换成 `0010`<br>
时钟从 0 变成 1 的那一瞬间叫作**上升沿**，存储单元只在这一刻写入

<details>
<summary>四位寄存器和接线柱</summary>

把四块存储单元朝同一方向紧贴排开，空手潜行右键点每道接缝旁的铜触点<br>
最左边接时钟，最右边接复位，复位端一通电，整排就会清零

从左往右给四盏灯标上 8、4、2、1，把亮着的数加起来，`1101` 就是 8 + 4 + 1 = 13

| 编译码器用十六进制的 D 表示 13 | 前排接线柱上亮着 8、4、1 |
| :---: | :---: |
| [![编译码器用十六进制 D 表示红石强度 13](docs/screenshots/codec.png)](docs/screenshots/codec.png) | [![接线柱上亮着的数字表示正在传送的信号](docs/screenshots/signal-post.png)](docs/screenshots/signal-post.png) |

两台编译码器之间用一排[四位接线柱](docs/Playing.md#四位接线柱)连起来，四路信号就能一起送到远处，整条线路只占一格宽

</details>

### 时钟和纸带

把时钟拉杆换成紫晶振荡器，蓝色触点对准线路，空手潜行右键启动<br>
默认亮 10 刻、灭 10 刻，正好一秒一轮，存储单元也就每秒记一次输入

想自己安排哪几拍亮、哪几拍灭，可以换用[蓝晶读带机](design/resonance/machine/README.md)

放入一张纸，点第 1、2、4 格打孔，再按「播放」<br>
读头遇到孔就通电，遇到空白就断电，读完第八格又从头开始，输出的信号就是 `1101 0000`

<details>
<summary>调节周期和延时</summary>

| 紫晶振荡器 | 蓝晶读带机 |
| :---: | :---: |
| [![桥头紫水晶台上的振荡器和蓝色触点](docs/screenshots/oscillator.jpg)](docs/screenshots/oscillator.jpg) | [![蓝晶读带机首拍输出 1，速度为 20 刻](docs/screenshots/tape-reader.png)](docs/screenshots/tape-reader.png) |
| 空手右键切换周期，从 2 刻到 160 刻共八档 | 每拍可选 5、10、20 或 40 游戏刻 |

从同一只拉杆引出两条线，只在一条线上接[蓝晶延时器](docs/Playing.md#蓝晶延时器)，调到 20 刻，这一路的灯就会晚一秒亮，也晚一秒灭

</details>

## 谐振界

### 共鸣祭坛

安装 26.4 组合版后，在主世界的平原、森林和热带草原上，偶尔能见到四根青顶石柱<br>
顺着石阶走下去，柱脚的铜匣里藏着一枚门芯碎片

| 主世界的共鸣遗迹 | 祭坛开始蓄能 |
| :---: | :---: |
| [![藏在林间的四柱遗迹](docs/screenshots/altar/sanctum.png)](docs/screenshots/altar/sanctum.png) | [![入夜后四束蓝光点亮中心的门芯](docs/screenshots/altar/charged.png)](docs/screenshots/altar/charged.png) |

用碎片合成[共鸣门芯](docs/Playing.md#共鸣祭坛)，嵌进祭坛中央的凹槽，再在旁边的磨制深板岩上放一台紫晶振荡器<br>
站上门芯，等四次共鸣，就能到达回声谷

### 回声村

石桥西边是回程祭坛，往东过桥就是水轮磨坊

| 桥东的水轮磨坊 | 麦田边的集市 |
| :---: | :---: |
| [![回声谷大水轮、木构磨坊与石桥](docs/screenshots/works/water-mill.jpg)](docs/screenshots/works/water-mill.jpg) | [![麦田边的磨坊师、校钟师、农夫、渔夫和织工](docs/screenshots/market.jpg)](docs/screenshots/market.jpg) |

一颗蓝宝石放进合成栏能磨出四份蓝晶粉，交给磨坊能磨出六份<br>
不过磨成粉就合不回去了，打算找校钟师买读带机的话，记得先留五颗完整的蓝宝石

<details>
<summary>小麦、面粉和水力机械</summary>

一份小麦能磨出一份小麦粉，放进熔炉或烟熏炉就能烤成面包<br>
也可以攒够 18 份小麦，找磨坊师换一颗蓝宝石

| 东岸田庄 | 水工坊 | 蓝晶发电机 |
| :---: | :---: | :---: |
| [![东岸田庄的作物、灌溉渠和沿街摊位](docs/screenshots/farm.jpg)](docs/screenshots/farm.jpg) | [![水道、升降塔和两间露天工位](docs/screenshots/works/waterworks.jpg)](docs/screenshots/works/waterworks.jpg) | [![发电机铜线圈绕着晶芯转动，旁边的蓝晶灯亮起](docs/screenshots/works/dynamo.jpg)](docs/screenshots/works/dynamo.jpg) |

自己搭[水工坊](design/resonance/machine/Waterworks.md)时，让轮轴横跨水道，磨坊侧面的轴承对准轴头，再打开上游的水闸

磨坊离河太远时，用蓝晶电池把发电机的电带给电动机，再给电动机顶面或底面通上蓝晶或红石信号，轴就会转起来

</details>

<details>
<summary>野外生物和沿途地标</summary>

| 白莲浅滩的苇尾獭 | 铜钟守卫和鸣晶蝠 |
| :---: | :---: |
| [![在白莲浅滩等鱼的苇尾獭](docs/screenshots/otter.jpg)](docs/screenshots/otter.jpg) | [![拍摄场中的铜钟守卫和振翅的鸣晶蝠](docs/screenshots/sentries.jpg)](docs/screenshots/sentries.jpg) |
| 喂一条生鱼，它会叼回一件小礼物 | 守卫举锤时后退，鸣晶蝠发声后往侧面躲 |

| 暮铃林的暮铃雀 | 琥珀苇泽的芦背龟 | 风蚀台地的掠风隼 |
| :---: | :---: | :---: |
| ![花丛边的暮铃雀](docs/screenshots/works/bellfinch.jpg) | ![湖岸的芦背龟](docs/screenshots/works/reedback.jpg) | ![山脊边展翅的掠风隼](docs/screenshots/works/gale-kite.jpg) |

| 沿河还能找到别的回声村 | 云层上方的十三号潮汐站 |
| :---: | :---: |
| [![新区域自然生成的磨坊、石桥、鹿舍和田庄](docs/screenshots/village.png)](docs/screenshots/village.png) | [![完整潮汐站，三座桥从断环通向南闸、西馆和东台](docs/screenshots/station.png)](docs/screenshots/station.png) |

在[潮汐站](design/resonance/README.md#从三处野外站点找出十三)补好南闸的断线，再把南闸和东台的拉杆全打开<br>
南闸接的是与门，东台接的是异或门，所以只有南闸的灯会亮

[沿途地标](design/resonance/README.md#沿途地标) · [结构定位](design/resonance/README.md#沿着河谷继续走)

</details>

### 晶体谐振器

把玻璃板放进晶体谐振器，加工谐振透镜需要每轮亮 30 刻、灭 10 刻<br>
振荡器的亮灭时间一样长，所以这里要用到前面那张纸带

把纸带后四格也打成 `1101`，整张纸带就是 `1101 1101`<br>
把读带机接到谐振器的一侧，另一侧留空，调到每拍 10 刻，按「播放」

纸带循环时，末尾的一个孔和开头的两个孔连在一起，正好亮三拍、灭一拍<br>
连续三轮后，空手右键就能取出透镜

<details>
<summary>用振荡器加工紫水晶碎片</summary>

![烟熏炉旁，紫晶振荡器通过一格蓝晶粉带动晶体谐振器](docs/screenshots/works/resonator.png)

把默认 20 刻的振荡器接到谐振器一侧，另一侧留空，三轮后就能取出[谐振晶片](design/resonance/machine/Waterworks.md#晶体谐振器)<br>
用晶片代替紫水晶碎片，一次能合成两台振荡器

</details>

### 演算庭

在云上找到双塔和大算盘，顺着看台两侧的梯子下楼，就能看到按键台和两排灯屏

按 `C` 清零，等按钮弹起，再依次按 `sin`、`3`、`0`、`=`<br>
上排显示算式，等两旁的工作灯熄灭，下排就能读到 `0.50`

| 数字键和运算键 | 30° 的正弦值 |
| :---: | :---: |
| ![用数字键和运算键输入算式](docs/screenshots/number-pad.png) | ![蓝晶指示灯显示正弦和小数结果](docs/screenshots/sine.png) |

<details>
<summary>四则运算和楼上的四行程序</summary>

两位数直接连着按，输入 `1 2 + 3 4 =` 就能算出 46

做除法时，冒号左边是商，右边是余数，5 比 6 小，所以 `5 ÷ 6` 显示 `00 : 05`

| 手册里的 17 ÷ 5 | 演算庭里的 05 ÷ 6 |
| :---: | :---: |
| [![手册显示商 3 余 2](docs/screenshots/handbook/division.png)](docs/screenshots/handbook/division.png) | [![下排灯屏显示 00 : 05](docs/screenshots/division.png)](docs/screenshots/division.png) |

楼上的 24 只拉杆分成四行，每行前两只选运算，后四只填数字<br>
关掉自动杆，复位后每按一次「单步」就执行一行，原来的程序依次算出 05、11、15、13

| 四位计算机的主板 | 第四行执行完，停机灯亮起 |
| :---: | :---: |
| [![双塔、算盘、两侧回廊和中央电路板](docs/screenshots/arithmetic-court.png)](docs/screenshots/arithmetic-court.png) | [![数码屏显示 13，顶部星形停机灯亮起](docs/screenshots/display.jpg)](docs/screenshots/display.jpg) |

有命令权限时可以用 `/function sapphirelogic:resonance/computer` 前往教学站　[操作与接线图](design/resonance/computer/README.md)

</details>

### 引电锻场与钟庭

和平难度下，骑士和巨像会一直沉睡

| [引电锻场](design/resonance/README.md#引电锻场) | [钟庭](design/resonance/README.md#钟庭) |
| :---: | :---: |
| [![执双齿枪和塔盾的铜甲骑士](docs/screenshots/copper-knight.png)](design/resonance/README.md#引电锻场) | [![钟庭双塔和钟摆巨像](docs/screenshots/clock-court.png)](design/resonance/README.md#钟庭) |
| 在机柜前的凿纹铜块上补一份蓝晶粉，再按右边的蓝钮 | 手持紫水晶碎片右键中央的巨像，碎片不会消耗 |

**铜甲骑士**只有触电才会受伤，所以要先揭掉几块绝缘盖板<br>
穿好皮革靴，站在通电的裸线上等它瞄准，看到橙线再往旁边走，骑士就会冲到你刚才站的地方

**钟摆巨像**每轮敲三下钟，找到亮灯的台子，赶在落锤前按下金座上的蓝晶按钮，存储单元就会替你挡下这一击<br>
按钮弹回后，旁边的灯还亮着，等到第四拍，存下的这一击就会打回巨像身上

<details>
<summary>机柜供电和钟面节拍</summary>

| 骑士每触电两次，血条少一格 | 巨像每次起手，钟面上的灯就顺时针走一格 |
| :---: | :---: |
| [![铜甲骑士受到电击](docs/screenshots/forge-shock.jpg)](docs/screenshots/forge-shock.jpg) | [![巨像挥锤，顶部的血条分为四段](docs/screenshots/clock-battle.jpg)](docs/screenshots/clock-battle.jpg) |

锻场的三座机柜每轮各用一次，每次最多供电 10 秒，柜顶的铜灯亮着才能用<br>
从入口往里看，边柜接通入口正中的菱形，中柜接通入口两侧的回纹

钟庭每轮只能存一次，所有玩家每 20 刻合计最多造成 15 点近战伤害，机关回击的 18 点另算<br>
巨像的血条每过一条刻线，钟盘外圈就会出现 4～6 只发条兵

</details>

## 安装与版本

安装 [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更高版本和对应的 [Fabric API](https://modrinth.com/mod/fabric-api/versions)，再从下表选一个 [1.19.0 安装包](https://github.com/Windy-Field/SapphireLogic/releases/tag/v1.19.0)放进 `mods`

| Minecraft Java 版 | Java | 基础版 | 组合版 |
| --- | --- | --- | --- |
| 26.4 | 25 | [基础版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B26.4.jar) | [组合版 26.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-combined-1.19.0%2B26.4.jar) |
| 1.21.1 | 21 | [基础版 1.21.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.21.1.jar) | — |
| 1.20.1 | 17 | [基础版 1.20.1](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.20.1.jar) | — |
| 1.19.4 | 17 | [基础版 1.19.4](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.4.jar) | — |
| 1.19.2 | 17 | [基础版 1.19.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.19.2.jar) | — |
| 1.18.2 | 17 | [基础版 1.18.2](https://github.com/Windy-Field/SapphireLogic/releases/download/v1.19.0/sapphirelogic-basic-1.19.0%2B1.18.2.jar) | — |

基础版和组合版只能装一个，联机时客户端和服务器要用同一版

**升级前先备份存档**，移出旧版 JAR 和独立的谐振界包，去过谐振界的存档请继续用组合版<br>
旧接线端子和飞线已移除，原来靠飞线连接的两端需要用[四位接线柱](docs/Playing.md#四位接线柱)逐格重接

开启结构生成后，去谐振界的新区块才能找到新版演算庭，旧建筑的线路不会改变

<details>
<summary>创造模式物品栏和生存获取途径</summary>

| 蓝晶电路 | 功能机械 | 自然与装饰 |
| :---: | :---: | :---: |
| [![开关、延时器、读带机和门电路](docs/screenshots/editions/circuits.png)](docs/screenshots/editions/circuits.png) | [![手册、装配台和机械](docs/screenshots/editions/machines.png)](docs/screenshots/editions/machines.png) | [![蓝晶矿、植物、小麦粉和十九种刷怪蛋](docs/screenshots/editions/nature.png)](docs/screenshots/editions/nature.png) |

图中是 26.4 组合版，两版的常规物品都有[生存获取途径](docs/Playing.md#生存获取路线)，刷怪蛋只在创造模式里提供

</details>

### 可选模组

装好 [Jade](https://modrinth.com/mod/jade) 后，对准存储单元就能看到它记住的值和当前的时钟信号<br>
用 JEI、REI 或 EMI 可以查看[替代材料](docs/screenshots/alternatives.png)，也能在装配台上[一键填料](docs/screenshots/auto-fill.png)

<details>
<summary>电路读数、装配配方和能源联动</summary>

| Jade 显示存储值 Q 和时钟 CLK | 装配台的真值表入口 | JEI 显示谐振器的配方 |
| :---: | :---: | :---: |
| ![Jade 读出 Q 和 CLK](docs/screenshots/compat/jade.png) | [![蓝晶装配台上的逻辑门原理图和真值表入口](docs/screenshots/assembly.png)](docs/screenshots/assembly.png) | ![JEI 显示三种谐振配方](docs/screenshots/compat/resonator.png) |

组合版还支持[磨坊和谐振器的配方查询](docs/Playing.md#在查看器里查配方)，Tech Reborn 的蓝宝石也能加工，Energized Power 的铜线可以绕制线圈

发电机背面的铜口接电缆，正面的蓝晶线显示机器有没有在转　[兼容范围和安装说明](docs/Compatibility.md)

</details>

---

[构建与发布](versions/README.md) · [实机验证](design/resonance/verification/README.md) · [信号测试](src/signalTest/README.md) · [战利品扩展](design/resonance/treasure/README.md) · [许可证](LICENSE)

截图来自独立测试存档，商人合影、生物近照和战斗演示安排了站位
