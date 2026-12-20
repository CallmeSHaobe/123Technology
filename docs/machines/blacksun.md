# 黑日系列代码索引

本页用于查找当前实现。修改批次、注册名或存档前，先核对[兼容标识与待验收项](blacksun-refactor.md)。

以下路径相对于 `src/main/java/com/newmaa/othtech`。四台控制器在 `common/machine/`：`OTEStellarSiphon`、`OTEAntimatterBreeder`、`OTELagrangeAnnihilator`、`OTEVacuumPolarizer`。找具体机器的生产规则，先看对应控制器的 `runCycle` 实现。

公共生命周期在 [OTHBlackSunMachineBase](../../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHBlackSunMachineBase.java)。服务端 `onPostTick` 调度预付、暂停、重试和维护；`saveProcess` / `loadProcess` 管理批次、进度和 IO。四台 OTE 分别实现 `saveMachine` / `loadMachine`、`controlSnapshot` 和 `applyMachineControl`。控制台设置描述下一批，已付批次的读数来自开工快照。

## 共用内容：`common/`

| 类 | 职责 |
| --- | --- |
| `OTHItemList` | 微屑、五级凝晶和相位共轭核心的统一入口。配方、掉落、机器和 TST 兼容按名称取用，不传数字 Meta。 |
| `item/itemMisc/ItemBlackSunComponent` | 保留 `blackSunComponents` 注册名，绑定微屑 2、五级凝晶 3 至 7、核心 11。旧材料仅在服务端玩家主背包中转为 GT 物品，保留数量和 NBT；废弃框架 15 不转换。 |
| `materials/SolarMaterials` | 日耀素、日核凝晶和恒星岩的 GT 材料定义。标准形态直接从材料或 GT 矿辞取用；五级凝晶不注册 `gem*` 前缀，避免自动加工绕过升阶。 |
| `blocks/fluids/BlackSunFluids` | 注册七种系列流体和日耀素材料映射，处理客户端图标，按维度和档位计算虹吸来源及流量。 |
| `item/itemsHelper/BlackSunTooltips` | 为组件及关联的 GT 物品补充提示。 |
| `world/BlackSunProgress` | 按 GT 无线团队保存跨维度生产解锁记录，供生产钩子写入、控制台读取。 |

## 结构与读数：`common/machine/`

查结构先看对应 OTE 的 `STRUCTURE` 和 `getStructureDefinition()`。每档的数组按建造顺序列出分片；首件是基础结构，`checkUpgrade()` 通过 `required` 或 `probe` 检查目标档的末件。虹吸阵列追加副塔，湮灭核心逐层叠加；增殖阵列两档共用同一壳体，升级物在槽内；再生器从原形状提取唯一的 `U` 坐标，两档各装一个核心。

`OTHBlackSunMachineBase.readout()` 生成数值快照，各机按需用 `appendReadout()` 补充字段。`appendInfo()` 处理状态、功率和积压，四台 OTE 的 `appendMachineInfo()` 负责扫描器及 WAILA 专属行。控制台通过 `fillConsole()` 读取同一份快照，虹吸订单的字符串格式由虹吸阵列的 `applyConsoleControl()` 解析。

## 机器逻辑：`common/machine/machineclass/blacksun/`

| 类 | 职责 |
| --- | --- |
| `BlackSunBlueprintHost` | 控制器向结构预览提供蓝图升级信息和预览槽物品的接口。 |
| `BlackSunStructure` | 延迟构建并缓存结构，读取压缩形状和相对偏移，提供仓位、方块放置及蓝图材料索引工具。 |
| `BlackSunFrame` | 扫描世界和仓位，向控制器的 `checkUpgrade` 提供 `UpgradeProbe`；校验通过后才写入档位和凭证。负责建造与蓝图预览。 |
| `BlackSunMath` | 产量、能耗、衰变和容量分配等独立计算。 |
| `BlackSunIO` | 操作仓室、ME 和无线电网，处理预扣、结算及积压。 |
| `BlackSunOutputPlan` | 预检并分配输出空间，避免多种流体重复占用同一容量。 |
| `BlackSunConsole` | 解析协议、缓存快照、定时采样。由控制器校验档位和业务条件，界面不直接写加工字段。 |

## 机器提示与贴图

主机分层、物品色板审计和恒星岩层的矿种对照见[像素材质审计与制图约定](../assets/pixel-art.md)。

四台 OTE 在各自的 `createTooltip()` 里构建普通页与结构页，`getStructureDescription()` 提供建造提示。两处共享本机的 `structureHints()`，按当前语言查表，不缓存译文。增殖器中英文正文行数与分隔位置不同，不能按固定行数读取。虹吸机的输入仓可选，只有湮灭器支持普通种子总线。

资源包按 [传统 OTE 语言键](../vibe.md#传统-ote-语言键) 迁移。原机器索引 0、1、2、3 分别对应虹吸阵列 `sdmsa`、增殖阵列 `saba`、湮灭核心 `sclac`、再生器 `vpr`。下表旧键省略 `oth.blacksun.` 前缀；新键直接替换旧键，不保留双份译文。

| 原键 | 新键 |
| --- | --- |
| `machine.<i>`、`gui.title.<i>` | `ote.tn.<id>`、`ote.tn.<id>.short`，主机名同时用于结构页控制器标签 |
| `tip.<i>.type`、`tip.<i>.quote`、`tip.<i>.<n>` | `ote.tm.<id>.0`、`ote.tm.<id>.1`、`ote.tm.<id>.<n+1>`，分隔行也计入编号 |
| `panel.<i>`、`tip.<i>.structure.<n>` | `ote.cm.<id>.0`、`ote.cm.<id>.<n>`，第 0 行说明控制器位置 |
| `setting.<i>.<n>`、增殖器 `mode.<n>` | `ote.tm.<id>.setting.<n>`、`ote.tm.saba.mode.<n>`，沿用实际索引 |
| 虹吸 `all`、`gui.single`、`ordered`、`gui.mode<n>` | `ote.tm.sdmsa.mode.0` 至 `.2`，说明用 `ote.tm.sdmsa.mode.<n>.hint` |

共用建造提示使用 `oth.hint.blacksun.*`；终端公共文字、状态、HUD、NEI 和组件说明仍使用原系列键。语言短代号不参与 MTE 注册、NBT、流体名或通信协议。

`ClientProxy.init()` 调用 `OTHBlackSunMachineBase.registerFronts()`，按 `Layout.index()` 注册 [四组正面贴图](../../src/main/resources/assets/123technology/textures/blocks/blacksun)，每帧 32×32。`front<i>_0` 为静态待机面板，`front<i>_1` 为完整运行动画，`front<i>_1_glow` 逐帧提取运行图的亮部。基类 `getTexture()` 在日耀素磁轭上叠加对应面板，仅运行时追加辉光层；关闭 GT 辉光也必须能看见运行面板。非正面只显示机壳。

四台主机共用冷灰八角框和铜色护角，透明外缘露出底壳。运行图与辉光图按相同顺序纵向排帧，两份 `.png.mcmeta` 均设 `frametime: 4`。调整动画时同步检查两层的帧数与循环接缝，金属框不参与发光。

| 索引 | 主机 | 运行动画 | 帧数 |
| --- | --- | --- | ---: |
| 0 | 恒星深层物质虹吸阵列 | 琥珀色光点从四向汇入中心 | 6 |
| 1 | 超稳定反物质增殖阵列 | 紫色粒子沿交叉轨道绕行 | 12 |
| 2 | 奇点收束式拉格朗日湮灭核心 | 橙红吸积盘上亮纹流动，中心保持黑色 | 12 |
| 3 | 真空极化再生器 | 两道青色电弧在对置电极间跳动 | 6 |

## 操作界面：`common/machine/gui/blacksun/`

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

`recipe/blacksun/BlackSunPreview` 只注册 NEI 示例，不参与实际扣料。系列合成配方看 `recipe/RecipesBlackSun`，凝晶升阶看 `recipe/solar/RecipesSolarCrystal`。普通凝晶制凝聚液需要 256 个，微屑压缩需要 16,777,216 个，两处都用 `OTHItemList.get` 配合 `itemInputsUnsafe`，不能经过会把数量截到 64 的 `GTUtility.copyAmount`。

世界内特效在 `client/effects/`，外部模组接入在 `mixin/BlackSun*Mixin`。`gradlew.bat blackSunCheck blackSunNbtCheck` 分别执行公式、周期与动画回归，以及隔离的组件绑定、超大堆叠和控制器 NBT 兼容检查。
