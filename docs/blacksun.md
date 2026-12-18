# 黑日系列代码索引

本页描述当前实现。与传统 OTE 的对比、重构记录和验收条件见[黑日计划：代码评估与重构方案](blacksun-refactor.md)。

以下路径相对于 `src/main/java/com/newmaa/othtech`。四台控制器在 `machine/`：`OTEStellarSiphon`、`OTEAntimatterBreeder`、`OTELagrangeAnnihilator`、`OTEVacuumPolarizer`。找具体机器的生产规则，先看对应控制器的 `runCycle` 实现。

公共生命周期在 [OTHBlackSunMachineBase](../src/main/java/com/newmaa/othtech/machine/machineclass/OTHBlackSunMachineBase.java)。服务端 `onPostTick` 调度预付、暂停、重试和维护；`saveProcess` / `loadProcess` 管理批次、进度和 IO。四台 OTE 分别实现 `saveMachine` / `loadMachine`、`controlSnapshot` 和 `applyMachineControl`。控制台设置描述下一批，已付批次的读数来自开工快照。

## 共用内容：`common/`

| 类 | 职责 |
| --- | --- |
| `item/itemMisc/ItemBlackSunComponent` | 组件注册、meta 和物品形态映射。 |
| `blocks/fluids/BlackSunFluids` | 注册七种系列流体和日耀素材料映射，处理客户端图标，按维度和档位计算虹吸来源及流量。 |
| `item/itemsHelper/BlackSunTooltips` | 为组件及关联的 GT 物品补充提示。 |
| `world/BlackSunProgress` | 按 GT 无线团队保存跨维度生产解锁记录，供生产钩子写入、控制台读取。 |

## 机器逻辑：`machine/machineclass/blacksun/`

| 类 | 职责 |
| --- | --- |
| `BlackSunBlueprintHost` | 控制器向结构预览提供蓝图升级信息和预览槽物品的接口。 |
| `BlackSunStructure` | 读取形状资源，定义结构分片、核心、仓室类型和建造顺序。 |
| `BlackSunFrame` | 扫描世界和仓位，向控制器的 `checkUpgrade` 提供 `UpgradeProbe`；校验通过后才写入档位和凭证。负责建造与蓝图预览。 |
| `BlackSunPresentation` | 按当前语言生成机器说明与建造提示，注册正面贴图。 |
| `BlackSunMath` | 产量、能耗、衰变和容量分配等独立计算。 |
| `BlackSunIO` | 操作仓室、ME 和无线电网，处理预扣、结算及积压。 |
| `BlackSunOutputPlan` | 预检并分配输出空间，避免多种流体重复占用同一容量。 |
| `BlackSunConsole` | 解析协议、缓存快照、定时采样。由控制器校验档位和业务条件，界面不直接写加工字段。 |
| `BlackSunReadout` | 将控制器 `readout()` 提供的数值和注册名格式化为机器信息和 WAILA 文本。 |

## 操作界面：`machine/gui/blacksun/`

| 类 | 职责 |
| --- | --- |
| `BlackSunGui` | 组装 ModularUI 窗口、GT 诊断、特效、确认和取消按钮、输入框及同步通道。 |
| `BlackSunBoard` | 管理页面、输入、点击、编辑与指令发送。 |
| `BlackSunDisplay` | 选择业务页，绘制公共读数、编辑器、选择框和滑条，格式化物料与数值。 |
| `StellarSiphonPage` | 虹吸模式、动态来源分页、订单与强化。 |
| `AntimatterBreederPage` | 种子、介质、产物配比和 16 腔分配预览。 |
| `LagrangeAnnihilatorPage` | 燃料、端口权重、注能、质量及维护。 |
| `VacuumPolarizerPage` | 极化度、保留量、目标产物和降级。 |

## 配方与外部入口

`recipe/blacksun/BlackSunPreview` 只注册 NEI 示例，不参与实际扣料。系列合成配方看 `recipe/RecipesBlackSun`。世界内特效在 `client/effects/`，外部模组接入在 `mixin/BlackSun*Mixin`。`gradlew.bat blackSunCheck blackSunNbtCheck` 分别执行公式、周期与动画回归，以及隔离的控制器 NBT 兼容检查。
