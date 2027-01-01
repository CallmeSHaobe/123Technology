# 123Technology Vibe 开发约定

## 新建或改造 OTE 多方块机器

以 [`_OTEMachinePattern.java`](../src/main/java/com/newmaa/othtech/common/machine/_OTEMachinePattern.java) 为标准骨架。**复制并改名，不注册模板本身，也不把正式机器继承自它。** 将 `OTHMultiMachineBase<T>` 的类型参数、两种构造器、结构定义和方法引用中的模板类统一换成目标类。注册示例看 [`MachineLoader.java`](../src/main/java/com/newmaa/othtech/common/machine/MachineLoader.java)；新增机器选未占用的固定 ID，已有机器不要为了整理命名而改 ID 或内部注册名。

从 23700 开始，机器主机的 GT MetaTileEntity ID 单独顺延。分配新号时核对 GT 注册表，跳过已占用和已预留的机器 ID。核爆电池等独立物品的 Meta 值不占用主机编号。可选依赖缺失时也要保留对应主机的固定编号。

按模板的 `// ===================== 功能块 =====================` 样式组织代码。注释解释单位、限制、为什么如此设计；不要逐句复述实现。新增一整组 GUI、网络或升级逻辑时可以新增同样样式的标题，不把无关方法塞进 `Standard Overrides`。

| 分块 | 放什么 |
| --- | --- |
| `Tuning Constants` | 并行、耗时倍率、耗电倍率、超频、污染；注释写明单位和基准。 |
| `Constructors` | 注册用 `(id, name, regionalName)` 与实例用 `(name)` 两种构造器。 |
| `NBT` | 持久化字段读写；先调 `super`，读写键配对，兼容旧存档。没有自定义字段可以不覆盖。 |
| `Machine Parameters` | 哪张配方表、并行上限、速度与耗电等机器参数；别照抄模板的示例配方表或倍率。 |
| `Processing Logic` | 实际加工、超频、并行计算；运行时数值从机器实例取，不与文案绑定。 |
| `Structure` | 结构检查、普通与生存建造、结构偏移、形状以及 hatch 规则；三条建造/检查路径用同一个结构名和偏移，Tooltip 要与真实要求一致。正式形状不是模板附带的示例结构。 |
| `Tooltip` | 展示机器类型、正文、污染、结构与舱位信息。按需翻译，不缓存文案。不要宣称实现未支持的仓型。 |
| `Standard Overrides` | 如 `newMetaEntity()`；必须返回目标类的新实例。 |
| `Textures` / `Sounds` | 外壳、朝向、运行态贴图和声音；仅客户端用到的覆盖方法按模板标注。 |

## OTE 结构构建

- 正式扫描蓝图放在 `src/main/resources/assets/123technology/structures/ote/<机器类名>_shape<分件名>.shape.gz`。将二维字符串数组编码为 UTF-8 JSON 后用 GZIP 压缩，保留空行和行尾空格，不把扫描数组内联进控制器。用 [ShapeLoader.loadCompressed](../src/main/java/com/newmaa/othtech/utils/ShapeLoader.java) 加载，结构定义按模板延迟构建并缓存，TT 机器使用 `getStructure_EM()`。
- `Transposed Scan` 按原始层序存储，在 `addShape` 处 `transpose` 一次。已是 `[深度][高度][宽度]` 的资源直接传入。检查、普通建造和生存建造复用同一分件名和偏移；沿用模板的生存建造预算，低于 200 时放大 5 倍且不超过 200，原预算达到 200 时保持原值。
- 扫描器标出的特殊 Tile 只说明扫描当时放了什么。若仓位允许替换同类外壳，将其并入对应外壳字符，用 `buildHatchAdder` 和 `buildAndChain` 定义仓型与默认外壳，并单独校验最低仓数。确实要求固定位置的仓才保留专用字符。用实际方块和 Meta 核对搭建提示、Tooltip 和产出路径。

### 大型结构的静默创造搭建

[特大锑场发生器](hyperology.md#静默创造搭建)和[超理学上帝机](hyperology.md#超理学上帝机)的九个控制器已接入。控制器在 `construct` 中仅为非投影请求调用 [OTHCreativeBuild.submit](../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHCreativeBuild.java)。提交返回 `false` 时仍执行原来的 `buildPiece`，让 NEI 等模拟世界同步得到完整结构。保留生存搭建、结构定义及 GT 正常成形检查，不向 StructureLib 注入 Mixin。

上帝机九份蓝图独立提交。中枢负责八座通用浮岛和分段外环，八种副塔仅负责各自塔身。每台只有正面 68 个 H 位允许换仓。默认放置钆铍机械方块，开启自动装仓后按分件最多尝试 1 至 4 个必需仓，无线仓及七、八号的仓室手动放置。`hyperologyStarCheck` 用 StructureLib 的四向坐标变换检查八塔与八岛的全部组合、仓位、阶段材料和各塔的上帝锑冠机械方块数量。`creativeBuildCursorCheck` 对照九份蓝图和特大锑场发生器蓝图核对静默搭建的位置、跳步和重试。

- [CreativeBuildCursor](../src/main/java/com/newmaa/othtech/common/machine/machineclass/CreativeBuildCursor.java) 按 `getStructureFor` 的编译结果推进，记录数组下标和局部坐标，沿用原分件偏移与 `ExtendedFacing`。任务只驻留内存，服务器主线程在 tick 末尾轮转，每轮每台最多推进 64 个元素。全服共享每 tick 5 ms 软预算及 2,048 个放置位置上限。单个方块回调和 GT 自身的复检可能超过时间预算。
- 只接入确认过 `couldBeValid` 能准确识别默认机壳的结构。该接口默认返回真，带副作用的 `check` 也不能用作逐格预检。遇到方块实体一律保留。仓位需显式指定创造放置策略。GT 的仓室元素在尝试放置后会触发整机复检，不能在所有候选位反复试放。八塔的 16,996 个候选位默认复用原链尾机壳，开启自动装仓才限次调用 GT 仓室元素。
- 修改跳步或升级 StructureLib 时，运行 `gradlew.bat creativeBuildCursorCheck`，用 [CreativeBuildCursorCheck](../src/regression/creative/CreativeBuildCursorCheck.java) 对照八塔和上帝机九份蓝图的四个水平朝向。游戏内另验重复点击、已装仓室、区块卸载、旋转取消、多台并建和完工复检。

## Java 类命名

**按类的职责和所在包命名，不给所有类统一加 `OTE`。** 新类用 `UpperCamelCase`，公开顶层类名与文件名一致。项目已有缩写按同一功能族保留原拼法，例如 `EIO`、`BB`、`ME`、`NBT` 和 `Ross123b`；同一机器的主机、模块、GUI 和辅助类尽量使用一致的功能词干。

| 类的职责 | 项目惯例 | 现有例子 |
| --- | --- | --- |
| GT 机器、模块、仓室 | `OTE<功能名>`；按实际职责加 `Module`、`Hatch` 或 `Bus` 等后缀。多方块在 `common/machine`，单方块在 `common/machine/single`，仓室在 `common/machine/hatch`。 | [`OTEEIO`](../src/main/java/com/newmaa/othtech/common/machine/OTEEIO.java)、[`OTEBBPlasmaForgeModule`](../src/main/java/com/newmaa/othtech/common/machine/OTEBBPlasmaForgeModule.java)、[`OTESpeakingStone`](../src/main/java/com/newmaa/othtech/common/machine/single/OTESpeakingStone.java)、[`OTEEssentiaStockingInputBusME`](../src/main/java/com/newmaa/othtech/common/machine/hatch/OTEEssentiaStockingInputBusME.java) |
| 机器界面、基类与辅助逻辑 | 专用界面通常 `<机器或功能名>Gui`；共用基础设施沿用 `OTH<职责>`；机器专用计算和业务逻辑用 `<功能><职责>`，不强加前缀。 | [`OTEBBPlasmaForgeGui`](../src/main/java/com/newmaa/othtech/common/machine/gui/OTEBBPlasmaForgeGui.java)、[`OTHMultiMachineBase`](../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHMultiMachineBase.java)、[`VoidNexusCalculator`](../src/main/java/com/newmaa/othtech/common/machine/machineclass/voidnexus/VoidNexusCalculator.java) |
| 方块、物品、实体 | 游戏对象类优先 `Block<名>`、`Item<名>`、`Entity<名>`；承载方块物品栏行为的类优先 `ItemBlock<名>`。方块的 TileEntity 和 GT 的 MetaTileEntity 看实际基类，不凭 `OTE` 或 `TE` 前缀判断。 | [`BlockDeepSeikoCasing`](../src/main/java/com/newmaa/othtech/common/blocks/deepseiko/BlockDeepSeikoCasing.java)、[`ItemBlockDeepSeikoCasing`](../src/main/java/com/newmaa/othtech/common/blocks/deepseiko/ItemBlockDeepSeikoCasing.java)、[`ItemDeepSeikoToken`](../src/main/java/com/newmaa/othtech/common/item/itemMisc/ItemDeepSeikoToken.java)、[`EntityAyanami`](../src/main/java/com/newmaa/othtech/common/entity/EntityAyanami.java) |
| 配方、注册和兼容 | 配方池用 `Recipes<功能>`；集中登记用 `<对象>Loader` 或沿用同包的 `Register` / `Registrar`；兼容类用 `<模组或功能>Compat`，放对应 `common/compat` 子包。 | [`RecipesAbstractSanctum`](../src/main/java/com/newmaa/othtech/recipe/RecipesAbstractSanctum.java)、[`MachineLoader`](../src/main/java/com/newmaa/othtech/common/machine/MachineLoader.java)、[`ThaumcraftResearchCompat`](../src/main/java/com/newmaa/othtech/common/compat/thaumcraft/ThaumcraftResearchCompat.java) |
| 渲染、世界生成和 Mixin | 渲染器沿同包的 `Render<对象>` 或 `<对象>Renderer`；世界生成沿 Minecraft 的 `WorldProvider<维度>`、`ChunkProvider<维度>` 等角色名；Mixin 用 `<目标或职责>Mixin`，可保留同组既有的 `OTHMixin` 后缀。 | [`RenderDogColored`](../src/main/java/com/newmaa/othtech/common/render/misc/RenderDogColored.java)、[`WorldProviderRoss123b`](../src/main/java/com/newmaa/othtech/common/dimensions/ross123b/WorldProviderRoss123b.java)、[`VoidNexusStructureScanMixin`](../src/main/java/com/newmaa/othtech/mixin/VoidNexusStructureScanMixin.java) |

`_OTEMachinePattern` 的下划线只用于标识模板；`ItemAdder_Basic`、`OTH_RecipeMapBackend` 等是历史例外，不作为新类命名样式。现有类不为整齐批量改名。**Java 类名不等于运行时标识**：类名调整不应连带修改注册名、MTE ID、物品 meta、NBT 键、语言键或资源路径；确需改名时检查 Mixin 配置、反射引用和存档兼容。

## 传统 OTE 语言键

先按用途分组，再写**同一个固定的、唯一的小写短代号**，最后是行号或用途后缀。用 [艾萨锻炉 `mifo`](../src/main/java/com/newmaa/othtech/common/machine/OTEMegaIsaForge.java) 作实际参考，不要用 Java 类名自动生成语言键。

| 用途 | 新代码写法 | 示例 |
| --- | --- | --- |
| 主机显示名 | `ote.tn.<id>` | `ote.tn.mifo`，供注册名文案和结构页控制器标签共用；本约定不要求改写 GT 主机名的加载方式。 |
| Tooltip 类型/标题 | `ote.tm.<id>.0` | `ote.tm.mifo.0` → `addMachineType()`。 |
| Tooltip 正文 | `ote.tm.<id>.<n>`，从 `1` 起 | `ote.tm.mifo.1` → `addInfo()`；已有编号不为了排序而重排。 |
| 搭建说明 | `ote.cm.<id>.<n>`，从 `0` 起 | `ote.cm.mifo.0` → `getStructureDescription()`；通用标题复用 `otht.con`。 |
| 机器模式 | `ote.tm.<id>.mode.<index>`，用实际模式索引 | `ote.tm.mifo.mode.0`；GUI 和聊天可用同一语言键。 |

通用舱位文字优先复用 `oth.hint.any_input_bus` 等现有键。每个新键同时补 `en_US` 与 `zh_CN`，保留同一套参数编号和类型。保留九合一、DeepSeiko 等现有旧键和短代号，避免破坏已有资源包。不要替同一台新机器再造一套并行键名。

Tooltip 和搭建提示按[颜色与格式](localization.md#颜色与格式)使用 `OTHChatFormatting`。整行用 `AQUA + BOLD + text(key)`，句内变色用 `format(key, DARK_RED, RED)` 配合 `%1$s`、`%2$s`。普通页、结构页和建造提示都要核对。固定品牌署名保留完整原文和配色，直接在 Java 写 `GREEN + "123Technology - …"`，不加入 lang。

沿用模板在具体机器类上的 `@IMetaTileEntity.SkipGenerateDescription`，让 GT 的悬浮提示读取实时描述。用 [`OTHLocalization`](../src/main/java/com/newmaa/othtech/utils/OTHLocalization.java) 在 `createTooltip()` / `getStructureDescription()` 里查表，静态字段可以保存键或前缀，但不能保存译文、译文数组或构建好的 Tooltip。详细约束和切换语言验证见[本地化说明](localization.md)。

## 开工：确认基线和验收条件

- 在 **123Technology 自己的 Git 仓库**核对根目录、分支、HEAD、远端和工作区状态，别把外层工作区或旧功能分支当成目标基线。保留已有未提交改动。按当前 [依赖声明](../dependencies.gradle)、目标整合包和实例实际加载的 JAR 确认版本；方块、meta、流体和 API 用对应版本的源码、开发 JAR 或注册表核对。
- 先把故障现象和目标规则拆开，写出一条成功条件和一条拒绝条件。例如「缺少任一前置或材料时，购买不解锁，库存不变」。新机按 `MachineLoader → MTE / newMetaEntity → OTHItemList → 语言与资源 → 成形 → 真实配方 → 出料 → 存读档` 打通；标准加工优先用 `RecipeMap` 和 `ProcessingLogic`。
- 控制器负责编排，配方池负责注册，公式集中在计算层，GUI 读取服务端状态并发操作请求。变量名写出单位和归属，如 `requiredEUt`、`moduleStoredEU`、`intervalTicks`。保留已发布的 MTE ID、物品 meta、模式索引、升级节点位和 NBT 键；只在满足加载条件时接入可选依赖，材料解析失败时记录具体配方与缺项，不注册残缺配方。

## 多方块、配方与状态的常见陷阱

| 检查点 | 实现和验收要求 |
| --- | --- |
| 结构坐标与档位 | 核对 StructureLib 实际数组约定：直接传入通常是 `[C 深度][B 高度][A 宽度]`，用 `transpose` 时检查转换结果。拿控制器锚点和非对称位置验证旋转、偏移和展开步长。档位映射供成形、建造、提示和 NEI 共用；检查同字符全部位置及各字符能否匹配同一档。依规则允许跨档共用块，不允许错阶混搭。BartWorks 扩展 meta 查对应 TileEntity；同时核对仓类型、最少数量和默认外壳。 |
| 首次扣料 | 先追到基类的首次实际扣料；成功的 `doCheckRecipe()` 可能已经消费输入。把电力、结构、并行、催化物和升级前置的拒绝条件放到扣料前。先无副作用预检，总计同一库存的所有消耗；提交时沿用计划或重新核验。测试缺一项、跨仓凑齐、重复点击，以及失败后库存不变。 |
| 普通仓、ME 和样板 | 分别验证，不假定存储仓、ME 虚拟库存、样板的事务 API 相同。标准 GT 路径由样板仓自己的完整输入参与匹配，不假定外部流体仓能补齐。动态配方复制必要的输入 NBT，缓存键保留匹配所需的 meta / NBT；NEI 预览用 `fake` 配方，与执行路径共用成本或热值，不进入正式加工。 |
| 升级与出料 | 服务端验证条件、扣料，再写节点；区分「已解锁」和「当前生效」。按照实际写入量结算，仓满或部分写入时保留剩余量和 NBT；重试只写余量，有积压时限制继续生产。测满仓、部分出料和存档恢复。 |
| 电力与呈现 | 分清 EU、EU/t、容量和补电周期；依赖主机持续供电的模块按实际间隔和持续功率测。公式检查边界、溢出、取整点和上限。GUI、WAILA 与 NEI 读真实运行数据；Tooltip 保留建造及操作信息。改贴图或特效时检查前面和侧面、开关机、远近视角。 |

### 超大流体产出

- 用 [`LongFluidAmounts`](../src/main/java/com/newmaa/othtech/utils/LongFluidAmounts.java) 把 `FluidStack` 或计算后的 mB 累加到 `Map<FluidId, Long>`。同种流体且 NBT 相同才合并；不用 `FluidId.createWithAmount` 作键。用 `scaled` 做并行/批次缩放，用 `writeToNBT` / `readFromNBT` 存取，不把总量拆成 `FluidStack[]`。
- 用 [`LongFluidEjection`](../src/main/java/com/newmaa/othtech/utils/LongFluidEjection.java) 的 `fits` 预检有效输出仓，配方完成后用 `transfer` 出料。控制器负责存档、满仓重试和是否允许丢弃余量；开启防虚空时不能把未写入量当作已产出。GUI 和 Waila 每种流体同步一份身份和一个 `long`，不回填 GT 的 `mOutputFluids`。可参考 [T4 太空钻机](../src/main/java/com/newmaa/othtech/common/machine/OTETileEntityModulePumpT4.java)。

## 机器案例索引

以下是排查入口，不是写死的规格。档位、成本、节点和视觉效果以当前需求及源码为准。

- **大型源质发电机**：[控制器](../src/main/java/com/newmaa/othtech/common/machine/OTELargeEssentiaGenerator.java)、[GUI](../src/main/java/com/newmaa/othtech/common/machine/gui/OTELargeEssentiaGeneratorGui.java)、[燃料](../src/main/java/com/newmaa/othtech/common/machine/machineclass/EssentiaGeneratorFuel.java)、[Thaumcraft 兼容](../src/main/java/com/newmaa/othtech/common/compat/thaumcraft/EssentiaGeneratorCompat.java)。验各档位、可选仓位的默认外壳、生存建造和 NEI 替换列表；分别测源质输入、助燃剂和调试仓。界面显示实际发电、要素分类与结构等级，并在游戏背景里看文字对比度。
- **虚境链接矩阵**：[主机](../src/main/java/com/newmaa/othtech/common/machine/OTEVoidNexusMatrix.java)、[热值](../src/main/java/com/newmaa/othtech/common/compat/thaumcraft/VoidNexusFuelProfiles.java)、[计算](../src/main/java/com/newmaa/othtech/common/machine/machineclass/voidnexus/VoidNexusCalculator.java)与[超频](../src/main/java/com/newmaa/othtech/common/machine/machineclass/voidnexus/VoidNexusOverclock.java)。核对 C/D/E/G/H 全部位点，别漏掉 D 玻璃和 G 扩展 meta；成形和生存建造共用等价规则。[结构扫描](../src/main/java/com/newmaa/othtech/mixin/VoidNexusStructureScanMixin.java)如需缓存，缓存非空相对坐标；异步仅处理不可变数据，实际放置回世界线程。改呈现时检查[前脸贴图](../src/main/java/com/newmaa/othtech/common/machine/machineclass/voidnexus/VoidNexusControllerTextures.java)和[客户端特效](../src/main/java/com/newmaa/othtech/client/OTEVoidNexusClientEffects.java)的启停与远近视角。
- **虚境升级与灵能具象化模块**：从[升级表](../src/main/java/com/newmaa/othtech/common/compat/thaumcraft/VoidNexusUpgrade.java)、[NEI 预览](../src/main/java/com/newmaa/othtech/recipe/RecipesVoidNexusUpgradePreview.java)与主机 `tryPurchaseUpgrade` 对照前置和成本。普通总线可跨仓累计材料，同物品的重复项合计，NBT 按要求匹配。排查[灵能模块](../src/main/java/com/newmaa/othtech/common/machine/OTEPsionicManifestationModule.java)「没开工却扣了料」时，比较预检、实际匹配、额外超频流体和主机补电，不把能源仓储量等同控制器自身储量。用[出料队列](../src/main/java/com/newmaa/othtech/common/machine/machineclass/voidnexus/PsionicOutputQueue.java)检查重试；[ME 源质仓](../src/main/java/com/newmaa/othtech/common/machine/hatch/OTEEssentiaStockingInputBusME.java)单独核对过滤、掉线、缓存、AE 抽取和提交。
- **奈隆圣地**：[机器](../src/main/java/com/newmaa/othtech/common/machine/OTEAbstractSanctum.java)、[跨模组配方转换](../src/main/java/com/newmaa/othtech/recipe/RecipesAbstractSanctum.java)、[Thaumcraft 研究注册](../src/main/java/com/newmaa/othtech/common/compat/thaumcraft/ThaumcraftResearchCompat.java)。用同物品不同 NBT 的输入验动态结果；分别测「普通 ME 总线 + 流体仓」和「含物品及流体的样板」。区分催化物匹配量、实际扣除量和并行缩放。研究验各自的前置、直接解锁与研究笔记路径；注魔验中心物 NBT、部件对称及同等级电路的匹配。

## Windows 构建、验收与 PR

1. **构建环境**：从实际仓库运行 `gradlew.bat`，以 [Wrapper](../gradle/wrapper/gradle-wrapper.properties)、[Daemon JDK](../gradle/gradle-daemon-jvm.properties)和项目 toolchain 为准，不把三者混为一谈。[依赖声明](../dependencies.gradle)中的 `gtnhDev` 从[版本表](../gradle/gtnh-2.9.0.properties)读取版本。新增依赖或升级整合包时，核对 DreamAssemblerXXL 的 `releases/manifests/<版本>.json`，按小写名称查找 `mods` 中的 `version_tag`，写入版本表时保留 Maven artifact ID 的大小写。缺依赖优先从仓库声明的来源补齐。不得已才用单次 init script 注入经核对的坐标、版本和 classifier，不提交机器相关缓存或临时替代脚本。
2. **格式和打包**：Java 用 Spotless。仅处理本次文件时，给 `-PspotlessIdeHook=` 传逗号分隔的绝对路径，并确认日志确实处理了目标文件；钩子返回零不等于跑了完整 `spotlessCheck`。复查 `git diff --check`、差异范围与完整编译。Forge 交付包用 `reobfJar`，核对 `mcmod.info`、Mixin refmap（如适用）和预期类；只有明确要求 NO-GIT 包时才为构建进程设置 `VERSION=NO-GIT-TAG-SET`。
3. **实机和报告**：用[隔离的 GTNH 调试客户端](../README.md#调试完整-gtnh-客户端)而非用户原来的 `.minecraft`。`runFullGtnhClient` 用 `run/` 持久化实例与存档，下载缓存留在 `build/`。查当前实例的 `logs/latest.log`、必要时查 `logs/fml-client-latest.log`，沿成形、匹配、首扣、运行、出料定位第一处偏离。分别记录格式化、完整编译、打包、客户端启动、实际游戏验证；单测或编译成功不等于实机通过。交付 JAR 核对源码基线、时间、大小、SHA-256 和实例实际加载路径；JAR 被占用时先查锁定路径，获授权后才关闭客户端。
4. **Git 与 PR**：按指定上游分支核对基线，只暂存任务相关文件，保留已有历史。按用户授权推送到 fork 或开 PR，不默认发布；推送后用 `git ls-remote` 验证远端 SHA。遇到 promisor remote 缺对象先确认浅/部分克隆及上游是否可达；必要时只给相关 Git 进程设置用户指定的代理，仍缺对象再考虑补历史或把所需提交移植到完整克隆。
