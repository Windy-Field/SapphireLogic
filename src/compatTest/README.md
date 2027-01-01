# 可选模组的独立实机检查

从项目根目录运行。测试入口复用 [26.4 隔离客户端](../../design/resonance/verification/court.gradle)，装配台由服务器检查，查看器和 Jade 使用客户端自己的注册表。所有用例使用新世界，不向日常启动目录复制插件。

## 准备依赖

将需要验证的 **26.4 Fabric** 运行包放到 `build/compat/26.4/mods`，或者使用 `--mods` 指向单独的测试目录。按模组 ID 识别文件名。目录里允许有多种查看器，单次只选择指定的模组。不要放入其他版本或同一模组的多个文件。

| 场景 | 需要额外准备的运行包 | 检查目标 |
| --- | --- | --- |
| `none` | 无 | 不装可选插件时仍可打开和装配 |
| `jade` | Jade | 从 Jade 注册表读取实际提示，同时核对延时器的 1 刻和 14 刻读数 |
| `memory` | 无 | 打开装配页、原理图、真值表并测试拼接存储单元 |
| `world` | 无 | 检查水工坊没有教学牌，放置演算庭面板，用当前字体测量控制标签和遗迹手记 |
| `extension` | JEI、MezzConfig | 模拟额外工作站、分类重名、物品缺失和配方重复 |
| `jei` | JEI、MezzConfig | 真实工作站、配方数量、填料和锁定 |
| `rei` | REI、Architectury、Cloth Config | 同上 |
| `emi` | EMI Port Forward | 同上 |
| `mill`、`resonator` | Tech Reborn | 外部蓝宝石的真实投料和出料 |
| `power` | Tech Reborn、Energized Power | 供电、铜缆、储能箱和绕组配方 |
| `mixed` | JEI、MezzConfig、Jade 和上述两个能源模组 | 联动分类、共用标签和存储单元装配 |
| `album`、`album-rei`、`album-emi` | 对应查看器及其前置、Jade | 打开各查看器自带的页面，使用正常标签截图 |

## 运行

```powershell
python -B src/compatTest/run.py none
python -B src/compatTest/run.py jei rei emi --jade
python -B src/compatTest/run.py jei --edition basic
python -B src/compatTest/run.py extension --edition basic --jade
python -B src/compatTest/run.py power mill resonator mixed
python -B src/compatTest/run.py album album-rei album-emi --language en_us
python -B src/compatTest/run.py memory --edition basic --language en_us
python -B src/compatTest/run.py world --language en_us
python -B src/compatTest/run.py world --language zh_cn
```

已有缓存时可加 `--offline`。基础版只测试本体。启动器默认使用 `en_us`，可通过 `--language zh_cn` 切换到中文。每次检查都要读回客户端实际选择的语言。查看器场景还会测量当前字体下每条配方说明的宽度。

日志和截图放在 `build/compat/26.4/<版别>/<语言>` 下。每次运行会初始化该场景的测试选项并新建世界。日常游戏和其他测试的设置保持不变。

[测试材料](resources/data/sapphirelogic_resonance/tags/item/mill)只在查看器检查时加载。甜菜必须能出现在谷物原料中，燧石同时匹配两条规则，不能出现在任一配方里。拍摄和实际供电、加工测试不加载这组额外材料。

六个版本的正式安装包使用 `gradlew.bat check verifyResonance prepareRelease` 检查。该命令不会发布到远端，也不会自动替你运行第三方客户端。
