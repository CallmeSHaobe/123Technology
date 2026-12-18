# 黑日计划：代码评估与重构方案

状态：**前五阶段已迁移，第六阶段已完成隔离客户端、独立服务端与打包检查。旧世界、联网 ME 和玩家交互仍待验收。** 2026-12-18，基线为 `bd_new` 的 `8276010`。查找现有类请看[黑日系列代码索引](blacksun.md)，开发约定见 [Vibe](vibe.md) 和[本地化说明](localization.md)。

**结论：保留四台独立 OTE 和黑日的预付周期，把重复的机器生命周期收进一个公共基类，把业务状态还给各自的控制器。** 判断重构是否有效，看修改一台机器是否还需要理解另外三台的字段和控制编号，不以删了多少个类为目标。

## 为什么重构

评估依据是本地 Git 的实际合并树。[原 PR #323](https://github.com/CallmeSHaobe/123Technology/pull/323) 的合并提交是 `c061b45`。`4c7eff9` 拆出四台 OTE，`c48de3e` 进一步整理 GUI、物品、流体和公共逻辑。当前基线还包含 #324（`103a791`）的数值、NEI 和特效调整。**重构前后的行为对照以 `8276010` 为准，不能用原 PR 的数值替换当前版本。**

| 方面 | 原 PR | 重构前（8276010） | 建议 |
| --- | --- | --- | --- |
| 机器身份 | 同一个 `OTEBlackSun` 通过 `kind` 注册四次 | 独立控制器、构造器、泛型和 `newMetaEntity()` | 保留当前做法，不恢复单类分派 |
| 机器生命周期 | 一个控制器集中处理 | 四个控制器重复转发给 `Frame` 和 `Runtime` | 统一调度、存档和通用接口 |
| 加工与状态 | `BlackSunProcess` 集中处理四种业务 | 算法拆进四个内部 Process，字段、设置及存档仍共用 | 每台机器持有自己的字段和算法 |
| GUI | 同一套编号、命令和绘制分派 | 包已归位，协议仍与内部状态紧耦合 | 先保持协议，再按机器拆页面 |
| 计算和出料 | 独立数学、预扣和容量规划 | 保留并补充了公式回归 | 保留独立计算和 IO，避免重新复制 |

在该基线上，排除内部 Process、统一具体控制器类名后，四台机器各有 33 个外层 `@Override` 方法，其中 32 个实现相同。反过来，旧 `BlackSunProcess` 却让再生器也持有并保存黑洞质量、种子库存和虹吸订单。这两处应一起处理：只抽基类会留下混合状态，只拆状态会留下四份生命周期。

### 与传统 OTE 的区别

[标准模板](../src/main/java/com/newmaa/othtech/machine/_OTEMachinePattern.java)、[艾萨锻炉](../src/main/java/com/newmaa/othtech/machine/OTEMegaIsaForge.java)和 [DeepSeiko](../src/main/java/com/newmaa/othtech/machine/OTEDeepSeiko.java) 主要通过 `RecipeMap`、`ProcessingLogic` 和 GT 循环执行配方。黑日的 `checkProcessing()` 返回 `NO_RECIPE`，`runMachine()` 为空；加工由公共基类的 `onPostTick()` 调用各控制器的 `runCycle()`，原 `BlackSunRuntime.tick()` 已移除。

黑日一次结算整段周期，可在开工时交付产物；进度条不代表结束时还要再发一次。停机能暂停已付款进度，但维护仍会发生。无线电量可能超过 `long`，流体量可能超过 `int`。因此不强行改成普通配方机。更合适的参考是[虚境链接矩阵](../src/main/java/com/newmaa/othtech/machine/OTEVoidNexusMatrix.java)和[灵能具象化模块](../src/main/java/com/newmaa/othtech/machine/OTEPsionicManifestationModule.java)：控制器解释业务，独立计算和出料工具解决具体问题。

## 目标职责

[OTHBlackSunMachineBase](../src/main/java/com/newmaa/othtech/machine/machineclass/OTHBlackSunMachineBase.java) 继承 `OTHMultiMachineBase<T>`，不注册基类，不继承模板。公共基类负责何时开始、暂停、恢复、重试和维护；不通过 `switch (kind)` 决定生产哪种物料。

| 控制器 | MTE ID | 周期 | 本机负责的规则和持久化状态 |
| --- | ---: | ---: | --- |
| [OTEStellarSiphon](../src/main/java/com/newmaa/othtech/machine/OTEStellarSiphon.java) | 23600 | 20 tick | 团队与维度占用、抽取模式、强化、并行上限、目标、订单和分配余数。占用租约维持现有世界内语义，不随掉落物转移。 |
| [OTEAntimatterBreeder](../src/main/java/com/newmaa/othtech/machine/OTEAntimatterBreeder.java) | 23601 | 20 tick | 种子总量和活跃量、16 腔分配、激发与介质、疲劳、冻结和解冻、取整余额、回流。 |
| [OTELagrangeAnnihilator](../src/main/java/com/newmaa/othtech/machine/OTELagrangeAnnihilator.java) | 23602 | 100 tick | 点火、质量、反应端口和权重、混合相位、注能、空无余数、维护余额与衰变。 |
| [OTEVacuumPolarizer](../src/main/java/com/newmaa/othtech/machine/OTEVacuumPolarizer.java) | 23603 | 20 tick | 空无吸收、以 0.5 V 为单位的 `halfV`、深度、保留量、目标配方、解锁检查和反物质降级。 |

公共层持有周期计时、上批实付功率与并行、批次快照、特效开关和 IO。保留 [BlackSunMath](../src/main/java/com/newmaa/othtech/machine/machineclass/blacksun/BlackSunMath.java)、[BlackSunIO](../src/main/java/com/newmaa/othtech/machine/machineclass/blacksun/BlackSunIO.java) 和 [BlackSunOutputPlan](../src/main/java/com/newmaa/othtech/machine/machineclass/blacksun/BlackSunOutputPlan.java) 的职责。预扣不是自动回滚：部分抽出的流体进入 `reserved`，已经结算但未交付的流体进入 `pending`，两者不能混用。

数字只在需要兼容的边界保留。比如 `controls[2]` 在四台机器中分别代表极化强化、超稳定比例、第一种正物质和并行档位；业务代码应使用具名字段或访问方法。枚举应显式映射旧 ID，不用 `ordinal()` 作为存档或网络编号。

## 实施顺序

前三阶段只迁移职责，**不改平衡、配方、结构资源、GUI 布局或网络格式**。每阶段单独核对差异并通过相应验收后再继续。

### 第一阶段：固定行为基线

先扩展 [BlackSunCheck](../src/regression/java/com/newmaa/othtech/machine/machineclass/blacksun/BlackSunCheck.java)，并为需要真实 GT、AE 和世界对象的场景保留隔离存档。以同样的初始库存和设置记录每周期的输入、无线 EU 变化、内部库存、实际交付、积压和下一次开工时刻。

| 场景 | 预期结果 |
| --- | --- |
| 20、100 tick 周期在首 tick、中途、末 tick 暂停和读档 | 已付款批次只完成剩余进度，不再扣料、扣电、发电或重复交付；改设置只影响下一批。 |
| 旧存档没有 `batchPower` | `remaining` 不能当成已付款进度；有 `retry` 用它，没有则按旧倒计时等待。失败重试期间不重复执行同一段维护。 |
| 同一 ME 网络的多个输入仓、实际抽取不足、抽取后扣电失败 | 模拟不重复计数；已抽部分可在读档后抵扣，未结算批次不发产物。 |
| 两种流体争用空仓、ME 部分接收、超过 `int` 的批量 | 不重复计算容量，按实际接收量减少 `pending`，重试只交余量；增殖器回流不同时记入两个队列。 |
| 虹吸订单、增殖器冻结、湮灭点火、再生器吸收 | 同队同维度占用有效；冻结解冻费用不变；整批成功才扣点火种子；吸收空无和后续转换分开核账。 |
| 结构损坏、跨区块卸载、拆机重放 | 已确认档位不倒退；不访问已卸载仓室；破损湮灭核心只能从此前合法绑定且仍有效的输入仓维护。 |

验收：明确区分纯计算回归和实机记录。没有覆盖的场景标为待测，不用编译成功替代物料守恒或旧档验证。

### 第二阶段：收回公共生命周期

1. 将四份相同的 GT 接口和 `BlackSunRuntime` 的调度、共用 NBT、进度、WAILA 及特效同步移进公共基类。保留具体机器的两种构造器、`newMetaEntity()`、结构定义、Tooltip 和 `@IMetaTileEntity.SkipGenerateDescription`。
2. 只保留一个结算入口。先维持 `super.onPostTick()` 顺序和启动检查，不同时启用 GT 普通配方循环。区分已付款运行、停机维护和失败等待，保留增殖器在已付款期间尝试回流的时机。
3. 同步调整 IO、GUI、读数和客户端特效对 Runtime 的引用。保留蓝图接口和 `BlackSunFrame` 的结构行为，确认无调用方后再移除 Runtime。

验收：注册实例、放置实例、NEI 虚拟世界和真实世界分别检查；同一批次只结算一次，GUI、WAILA、特效与实际开停一致，服务端不加载客户端渲染类。

### 第三阶段：状态归属与旧档兼容

1. 按上表逐台迁移内部 Process 的字段、默认值、边界校验和 `runCycle()`。控制器直接实现加工与维护方法，计算层只返回计划，不写世界。
2. 公共 NBT 负责批次和 IO，各控制器只写自己的业务字段。读取旧的全量存档时忽略其他机器的冗余字段，保留旧键、单位、索引和缺字段默认值。覆盖未设置精确并行、旧种子目标、冻结库存、混合相位和小数余额。
3. `BlackSunConsole` 复用 `readout()` 的快照，各机用 `fillConsole()` 和 `appendMachineInfo()` 输出本机数据。原 `BlackSunReadout` 的公共格式化并入基类，专属读数回到控制器。保留服务端权限与范围校验、快照缓存和 ME 采样间隔；显示层不得直接修改业务字段。

验收：用四台旧控制器分别执行“旧档读取 → 保存 → 再加载 → 继续一批”，比较实际物料、电量和状态。新档不再写入其他机器的专属字段；不得因为重构改变已结算批次或清空预扣和积压。

### 第四阶段：结构、提示和注册

`BlackSunFrame` 先检查基础结构，通过 `UpgradeProbe` 区分已锁定部件的必检和新档位的试探。`checkUpgrade` 只返回候选档位，仓位检查通过后才确认升级。部分加载时不尝试升档。

| 机器 | 升级规则与蓝图数量 |
| --- | --- |
| 虹吸阵列 | 控制器检查累加分片。1 主塔，2 追加两侧副塔。 |
| 增殖阵列 | 控制器检查相位共轭核心，升档后缺核心报错。两档共用结构，2 只预览升级槽，不自动装入核心。 |
| 湮灭核心 | 控制器逐级检查已锁定分片，不跳过中间结构。1 / 2 / 3 依次为 UMV / UXV / MAX。点火种子和损坏时的维护输入资格由本机决定。 |
| 再生器 | 控制器检查同位替换核心，不要求新旧核心共存。1 / 2 选择 UMV / UXV 核心，先移除原核心再建造。 |

四台 OTE 在本机声明每档的建造清单，`getStructureDefinition()` 只绑定实际使用的方块与仓位。`BlackSunStructure` 缓存偏移，`BlackSunFrame` 按同一清单执行创意和生存建造。`createTooltip()` 和 `getStructureDescription()` 在本机声明尺寸、仓位和升级提示。`OTHBlackSunMachineBase` 共用正面贴图注册与运行态选择。`BlackSunFluids.initialize()` 在组件注册后、太阳核心初始化前注册七种流体；`ClientProxy` 在纹理拼接时调用流体类注册图标。未增加结构材料或修改 TST 互斥规则。

### 第五阶段：终端与业务页

`BlackSunGui` 复用 GT 窗口、诊断面板、物品栏和 ModularUI 输入框，诊断、特效、确认、取消使用独立按钮。`BlackSunBoard` 管理本地编辑和手势；`BlackSunDisplay` 负责公共读数和页面选择，四个客户端页面各自维护业务绘制和动态热区。保留滚轮、拖动、右键重置与动态流体选择。

保留 `bs.state` JSON 快照和 `bs.command` 单项绝对值指令。功率仍是有符号十进制串；快照缓存 4 tick，输入采样间隔 10 tick。特效图标跟随服务端确认的值。

### 第六阶段：集成与清理

已核对源码引用和重混淆 JAR，移除的 `BlackSunRuntime` 和 `BlackSunProcess` 无残留。保留结构预览、WAILA、特效和 NEI 使用的接口与工具。检查详情见文末。

## 不可变的兼容标识

- 上表的 MTE ID 和同名内部注册名，见 [MachineLoader](../src/main/java/com/newmaa/othtech/machine/MachineLoader.java)。`Layout` 的 0 至 3 仍供结构凭证、翻译、预览和渲染使用。
- `oth.blackSun.process` 及其 `controls`、`remaining`、`retry`、`paused`、`batchPower`、`batchParallel`、`lastBatch`、`lastFlows`、`pending`、`reserved`、`effects`、`tier` 和各机专有键。`batchPower` 继续存有符号十进制字符串，不缩成 `long`。
- `oth.blackSun.verifiedFrame`、`oth.blackSun.verifiedPorts`、`oth.blackSun.serviceBinding` 仅属于世界中的机器。掉落控制器可携带档位和加工状态，不携带成形凭证；NEI 虚拟世界不写入真实机器的掉落状态。
- `oth_black_sun_team_v1` 和团队首产位、`blackSunComponents` 的 meta、流体注册名与结构资源路径。首产记录不随控制器交易转移。四台主机语言键已单独迁移到[传统 OTE 短代号](blacksun.md#机器提示与贴图)。

## 单独跟踪的问题

| 证据 | 结论与处理 |
| --- | --- |
| 已用编译后的 `SiphonLoad` 复算 | 仅订购 1,000 L/s 元始物质，电力和仓容充足时，两档都是普通和强化各需 1 并行、产量及 EU 相同。开启强化且有足量极化液时，`preferBoost` 平局选强化，控制器仍请求 10 / 40 L。先记录现状，是否改为平局优先纯电另行决定。 |
| 源码与语言资源对照 | 第四阶段已补正中文 `ote.tm.sdmsa.4` 的“每个团队”。专用状态能显示缺料等原因，GT 通用结果仍只区分成功与 `NONE`。 |
| 独立服务端日志 | `RecipesBlackSun` 加载期间 GT 记录 `EUt > Practical Voltage`，例如 134,217,728 对 125,829,120 EU/t。加载器继续执行到 `BlackSunPreview` 并完成启动。未逐条核实配方可用性；本轮不改配方电压或平衡。 |
| 待实测 | `BlackSunFrame` 每 100 tick 错峰强制复查。增殖器和 MAX 湮灭核心分别为 42,263 和 42,645 个结构单元（含控制器）。先测服务端耗时；结构规模本身不能证明 TPS 下降，也不能据此移除复查。 |

## 可重复的离线检查

在仓库根目录执行：

```powershell
.\gradlew.bat --offline blackSunCheck blackSunNbtCheck compileJava reobfJar
python src/regression/blacksun/verify_structures.py
```

评估基线通过编译、原有数学和动画回归及仓库内结构检查。重构后重复检查，并新增以下覆盖：

- `blackSunCheck`：20 / 100 tick 周期首、中、末及边界暂停恢复，失败重试与停机维护，缺少付款标志时的旧倒计时，虹吸小订单强化平局。检查对象是生产代码中的 `CycleClock` 与计算类，未模拟仓室或电网。
- [blackSunNbtCheck](../src/regression/blacksun/nbt/BlackSunNbtCheck.java)：在单独 JVM 用测试父类替代需要 Forge 启动环境的 `OTHMultiMachineBase`，加载实际编译的黑日基类、四台 OTE、IO 和 Minecraft NBT。用合成的旧全量标签执行读取、写出、再加载，核对本机键、九位控制值、缺字段默认值、有符号大功率、预扣与积压、结构凭证不随掉落物转移及部分指令边界。测试父类仅在该任务的类路径生效，不加入模组源码集。
- 扩展 `blackSunNbtCheck`：16 组升级路径覆盖分片缺失、未完整加载、核心移除和同位替换；检查候选档位不提前写回、动态列表和大数反序列化、长度不一致及截断快照回退。
- `verify_structures.py`：检查仓库内七份结构资源、升级关系、中英文提示编号连续性和公共按钮键。未传 `--workspace`，未与外部 GTStructure 工程逐格比较。

## 第六阶段集成记录

2026-12-18，在 `build` 下用独立工作目录和临时 Forge 测试模组运行开发环境 `runClient` 与 `runServer`，未加载玩家存档。以下为当次运行记录，不是上述 Gradle 回归任务自动覆盖的场景。

| 检查 | 结果与边界 |
| --- | --- |
| 客户端 | GT 注册表 23600 至 23603 对应正确，结构定义和蓝图可加载，七种流体图标非空。用合成状态调用四个业务页的绘制入口；英文切换简体中文并重载资源后，普通说明与建造提示均变化。未模拟玩家操作完整窗口。 |
| 独立服务端 | 新世界正常启动、保存和停服。用 GT 创建真实控制器实例，读取含冗余字段的合成旧标签，核对已付剩余 9 tick、保存与再加载后的档位和蓝图。未在世界中搭建完整机器。 |
| 普通仓和无线账目 | 直接连接 GT 仓室实例，单个空仓不能同时容纳两种流体；输入 1,000 L 扣 400 L，扣 2,000 EU，待交付 100 L 经存读和两次刷新只交付一次。 |
| 预扣和积压 | 预扣 100 L 抵用 150 L 请求，实际再抽 50 L。8,000 L 待交付遇到仅余 7,900 L 的普通仓，读档后只补交 100 L 到 ME 输出缓存；另测 3,000,000,001 L 分段交付，重复刷新不多发。未接入在线 AE 网络。 |
| 团队占用 | 两个不同 UUID 加入同一 GT 团队。在同一世界不同坐标，第一台虹吸机结算订单后，第二台返回 `occupied`。不等同于两个在线玩家同时操作。 |
| 发布包 | 含公共基类、四个页面、七份结构、终端贴图、七套流体贴图与动画及双语资源；不含旧调度类、旧加工类、测试父类替身或探针。 |

**剩余验收**：用真实旧世界副本逐台续跑下一批并对账；在线 ME 同网争用、实际玩家并发；整机成形、破损、区块卸载和非破坏式建造；NEI 虚拟世界掉落、完整 GUI 输入和 WAILA / 特效同步。
