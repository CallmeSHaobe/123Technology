# 黑日系列代码索引

本页用于查找当前实现。太阳核心的方块和凝晶注册面向新存档，不迁移旧区块、晶芽、库存、容器、ME 存储及样板。四台主机的注册名、结构和运行状态继续遵循[原有兼容约定](blacksun-refactor.md)。

以下路径相对于 `src/main/java/com/newmaa/othtech`。四台控制器在 `common/machine/`：`OTEStellarSiphon`、`OTEAntimatterBreeder`、`OTELagrangeAnnihilator`、`OTEVacuumPolarizer`。找具体机器的生产规则，先看对应控制器的 `runCycle` 实现。

公共生命周期在 [OTHBlackSunMachineBase](../../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHBlackSunMachineBase.java)。服务端 `onPostTick` 调度预付、暂停、重试和维护；`saveProcess` / `loadProcess` 管理批次、进度和 IO。四台 OTE 分别实现 `saveMachine` / `loadMachine`、`controlSnapshot` 和 `applyMachineControl`。控制台设置描述下一批，已付批次的读数来自开工快照。

## 共用内容：`common/`

| 类 | 职责 |
| --- | --- |
| `OTHItemList` | 微屑、五级凝晶和相位共轭核心的统一入口。配方、掉落、机器和 TST 兼容按名称取用，不传数字 Meta。 |
| `item/itemMisc/ItemBlackSunComponent` | `blackSunComponents` 仅绑定微屑 2、相位共轭核心 11。 |
| `materials/SolarMaterials` | 日耀素、日核凝晶和恒星岩的 GT 材料定义。按需开启形态，用 `NO_RECIPES`、`NO_ORE_PROCESSING` 和 `NO_RECYCLING` 排除通用加工。 |
| `materials/SolarCrystalGrade` | 五级凝晶依次绑定 `gemChipped`、`gemFlawed`、`gem`、`gemFlawless`、`gemExquisite`。等级取决于材料和前缀，不能用 GT 物品的连续伤害值推算。 |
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

主机分层、恒星岩、门和晶灵预览见[像素材质审计与制图约定](../assets/pixel-art.md)。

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

四台主机与超理学上帝机共用 1 像素灰框，透明外缘露出底壳。纯黑底色和灰框保持静止，动画只改变中央图案的局部像素。运行图与辉光图按相同顺序纵向排帧，两份 `.png.mcmeta` 均设 `frametime: 4`。调整动画时同步检查两层的帧数与循环接缝，金属框不参与发光。

| 索引 | 主机 | 运行动画 | 帧数 |
| --- | --- | --- | ---: |
| 0 | 恒星深层物质虹吸阵列 | 琥珀色光点从四向汇入中心 | 6 |
| 1 | 超稳定反物质增殖阵列 | 紫色粒子沿交叉轨道绕行 | 12 |
| 2 | 奇点收束式拉格朗日湮灭核心 | 橙红吸积盘上亮纹流动，中心保持黑色 | 12 |
| 3 | 真空极化再生器 | 青色电弧在对置电极间跳动 | 6 |

![四台黑日主机的正面运行图，按上表顺序离线合成](blacksun-controllers-running.gif)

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

电力聚爆压缩机每批消耗 64 枚当前等级凝晶。仅允许以下四档升阶，TST 处理凝晶矿和粗矿时只给 4 枚破碎、2 枚有瑕疵的凝晶。两版 GT 一体化矿物处理厂将纯净碎矿留给独立筛选机，避免小批量概率取整改变稀有等级产量。

| 升阶 | 产量 | 流体 | 电压 | 耗时 |
| --- | ---: | --- | --- | ---: |
| 破碎 → 有瑕疵 | 16 | 1,024 L DTR | UIV | 10 秒 |
| 有瑕疵 → 普通 | 16 | 1,024 L Protomatter | UMV | 20 秒 |
| 普通 → 无瑕 | 8 | 4,096 L 熔融 SpaceTime | UMV | 30 秒 |
| 无瑕 → 传奇 | 4 | 4,096 L PrimordialMatter | UXV | 60 秒 |

## 太阳核心与日冕之门

| 系列 | 原方块 ID 数 | 现方块 ID 数 | 注册名和 meta |
| --- | ---: | ---: | --- |
| 岩石 | 4 | 1 | `solarworld_rock` 的 0–3 依次为普通、炽热、砖、母岩 |
| 植物 | 5 | 1 | `solarworld_flora` 的 0–4 依次为日冕晶花、辉光晶苔、星髓晶藤、磁枝晶、日核晶莲 |
| 晶簇 | 5 | 1 | 仅保留 `solarworld_large_cluster`，移除四个附着阶段 |
| 矿石 | 3 | 1 | 日耀素和凝晶复用 GT 的 Stone 大矿，镄使用 GT++ 的 `BlockBaseOre`，注册名为 `oreFermium` |
| 其余太阳核心方块 | 5 | 5 | 柱、楼梯、半砖、双层砖和绝对领域发生器 |
| 日冕之门 | 4 | 1 | `corona_gate` 的 0–4 依次为待机、激活、创造、返程、相位校准器。只提供待机和创造物品 |
| 机器结构件 | 2 | 2 | `solarCasing` 的 0–13 及单独渲染的 `solarCrystalWindow` |

按新增独立方块 ID 计，太阳核心从 22 减至 9，门从 4 减至 1，合计节省 16 个。GT 原有矿块不重复计数。注册表中的具体数字 ID 取决于整合包与配置。

母岩需要精准采集，不随机生长。压缩微屑时母岩用量为 0。天然大型晶簇掉落 8–16 枚普通凝晶、4–8 份凝晶粉，另有两个独立判定，50% 掉 1–2 枚无瑕凝晶，5% 掉 1 枚传奇凝晶。晶灵只在凝晶矿、母岩或天然大型晶簇附近满足晶体生成条件。

### 矿脉和跨维度限制

- [SolarOreVeins](../../src/main/java/com/newmaa/othtech/common/dimensions/solar/SolarOreVeins.java) 和 Ross123b 共用 `AntimoniaGTOreVeinReg.register`。现有 NEI 与 VisualProspecting 桥读取同一份 GT 矿脉定义，维度仅为 `solarcore`。保留通用矿脉概率 0 和关闭自动鸿蒙之眼配方的设置。
- `OTHDimensionDef.generatesOre()` 仅在太阳核心关闭 GT 通用矿石生成，避免重复扫描小矿和缓存空矿脉。虚空采矿开关保持开启。`SolarOreIsland` 复用上下层天然矿岛的位置、厚度和装饰随机序列，按群系选择矿层。镄只在重元素区出现。中心所在区块发出 GT 矿脉事件。景观岛、遗迹及落点半径 512 格内不生成野外矿脉。区块构造后恢复完整 GT 元数据，天然镄用 1，放置镄用 0。
- 镄矿石与镄粗矿各可研磨出 2 份粉。矿石物品沿用 GT++ `ItemBlockOre` 的辐射处理，材料辐射等级为 5。精准采集得到普通放置态，放回后无法重复享受时运加成。
- `InstituteLanding` 记录四角的剩余补给。每处共放 256 块日耀素矿、128 块凝晶矿、8 块母岩和 8 个大型晶簇。不覆盖已有建筑，重新到访只补放尚未发出的部分。
- `SolarVoidMinerMixin` 在采样权重写入前过滤三种矿、粗矿和粉，额外矿池也受限。`SolarOres.load` 只为太阳核心建立一份独立主矿池，总权重 10,000，日耀素 667、镄 267、凝晶 1。异星渔场同时检查材料和具体物品形态，包含 GT++ 分别注册的小堆和小撮镄粉。
- `SolarEyeStorageMixin` 在鸿蒙之眼 DD 配方计算概率前过滤 GT 和 GT++ 材料。`SolarEyeRecipe` 以过滤后的 DD 总产量按累计权重取整，保留 Sc 的 1.5 倍原始恒星物质。镄的工业聚变路线不参与矿池过滤。

### 回归检查

运行 `gradlew.bat compileJava blackSunCheck blackSunNbtCheck solarBlockCheck`。前三项覆盖主代码、公式、动画、组件绑定、超大堆叠和控制器 NBT。最后一项检查方块、掉落、门芯和晶灵栖息条件，还会在独立 JVM 中运行两项矿脉回归。

- [SolarIslandCheck](../../src/regression/blacksun/blocks/SolarIslandCheck.java) 用三种替代材料调用正式注册逻辑，检查重复注册、同名冲突、群系选矿和四个矿层。矿岛采样从 GT 矿脉读取密度和材料，使用替代方块标记三种矿物，按实心格计量并检查区块接缝。
- [SolarProspectingCheck](../../src/regression/blacksun/blocks/SolarProspectingCheck.java) 模拟探矿地图只收到一条矿脉、丢失主矿反查条目和丢失名称条目。每次修复后核对重复注册不会增加条目。仅在离线测试进程内移除索引。

[SolarRegistryCheck](../../src/regression/blacksun/forge/SolarRegistryCheck.java) 需要 Forge 完成注册。在开发环境用 `-PcheckSolarRegistry=true` 启动 `runServer` 或 `runClient`，选择隔离的工作目录和新世界。普通 `check` 只编译该测试模组，发布包不包含它。

服务端启动后逐条核对 GT 和 NEI 中的日耀素、镄、日核凝晶矿脉，检查维度、权重、分层和 NEI 概率。安装 VisualProspecting 时额外检查矿脉名称、维度和主矿索引。三种矿石都要能区分天然与放置状态，并拒绝小矿及非 Stone 母岩。

随后检查虚空采矿主池和额外池、渔场、鸿蒙之眼、镄聚变、四档升阶消耗、筛分概率、微屑催化剂和 Sc 方块装配。检查所有已启用的 GT 配方和工作台产出，TST 的展示页单独检查候选输入。成功时日志出现 `Solar registry checks passed`。区块存读和采矿事件还需在世界里验证。

### 开发环境核对结果

补齐矿脉校验后，在两个隔离新世界复核了真实注册表。一组同时加载 TST 和 VisualProspecting，另一组两者均未加载。两组的 GT 和 NEI 都只有三条太阳核心矿脉，维度均为 Sc，日耀素、镄和凝晶的权重依次为 55、28 和 17。使用相同种子在每组抽查 12 座矿岛，中心区块内均统计到 1,421 格日耀素矿、815 格凝晶矿和 78 格镄矿。安装 VisualProspecting 的一组还逐岛核对了生成事件对应的地图缓存。

以 `4382f30` 和本次重构代码在 GTNH 2.9.0 开发依赖、GT5-U 5.09.54.265 下分别加载隔离世界。下表来自未安装 TST 时的实际注册表。其他整合包的矿物列表会影响 DD 总量，Sc 按同一轮 DD 总量分配，数值不写死在配方里。

| 鸿蒙之眼每批 | 原 DD | 现 DD | 原 Sc | 现 Sc |
| --- | ---: | ---: | ---: | ---: |
| 配方矿物总量 | 816,117,561 | 817,778,199 | 816,117,561 | 817,778,199 |
| 日耀素粉 | 1,895,657 | 0 | 54,435,041 | 54,545,806 |
| 镄粉 | 0 | 0 | 21,790,339 | 21,834,678 |
| 日核凝晶粉 | 1,895,657 | 0 | 81,612 | 81,778 |

虚空采矿 DD 权重仍为 343，Sc 权重仍为 10,000。检查了 Sc 以外的 45 份鸿蒙之眼配方、异星渔场 0–10 级矿粉池和全物品池，未发现三矿直接产出。两条 GT++ 镄等离子体聚变配方仍可查到。

未安装 TST 的独立服务端扫描了 211 张 GT 配方表和 42,480 条工作台配方。凝晶的六个产出入口为筛分、微屑压缩和四档电力聚爆。另启 TST 0.8.0 后扫描了 253 张 GT 配方表和 42,765 条工作台配方，凝晶只多出一条矿物处理展示页。该页将矿块和粗矿写在同一候选槽 `mOreDictAlt[0]`，普通输入列表为空。直接查询处理厂，两种日核凝晶原料均产出 4 枚破碎和 2 枚有瑕疵凝晶，五级宝石本身都不被接受。两种日耀素原料各得 8 份粉。

6 个种子共采样 12,736 座矿岛、14,635,555 个实心格。上下层分别验证，以下按实心格数合并。每格前一项为原散矿概率，后一项为新矿层的实测占比。

| 群系 | 日耀素 | 镄 | 凝晶 |
| --- | ---: | ---: | ---: |
| 普通 | 7% → 7.015% | 0 | 0.6% → 0.597% |
| 重元素 | 11.8% → 11.790% | 1.8% → 1.806% | 0.6% → 0.594% |
| 凝晶富集 | 2.4% → 2.408% | 0 | 5.2% → 5.210% |

半径 1–3 格的 5,394 座小岛均有矿核。23 组四区块接缝正反顺序一致。独立服务端与集成服务端分别检查了 GT 探矿事件、VisualProspecting 缓存、天然与放置态矿石存读、落点占位补放及开采后不再补回。

客户端在测试世界用预设研究所记录生成已绑定的门芯，右键装入待机门，往返后拆门。背包收回 1 个门芯，地上没有第二份。创造门也完成往返。另见 [NEI、机壳连接开关和晶灵姿态截图](../assets/pixel-art.md#机壳与晶灵)。未覆盖从触发研究所事故开始的完整游玩流程、多人联机和四台整机的全线生产。

用 `verify_structures.py --workspace ..` 和 `verify_institute.py ../第七研究所/精修版` 分别核对了 8 份主机结构工程和两份研究所原图。两张原图各 5,791,744 格，方块与 meta 一致。研究所模板只将校准器换为 `corona_gate` 的 meta 4，224 个区块的布局和事件时序未变。
