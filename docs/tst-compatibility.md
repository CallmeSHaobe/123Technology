# TST 互斥注册与结构方块审计手册

基线：GT5-Unofficial `5.09.54.265`，Twist-Space-Technology-Mod `0.8.0`。以下为源码审计，不是整合包实测。修改前先确认[依赖声明](../dependencies.gradle)，提交前做[双环境验收](#双环境验收)。

## 注册规则

以 `ModsEnum.TwistSpaceTechnology.isModLoaded()` 为唯一分支条件，在各注册入口判断。不要以 Gradle 参数、单个流体是否存在、物品是否为空或某张配方是否缺失来推断模组状态。

| 入口 | 有 TST | 无 TST 时的替代分支 |
| --- | --- | --- |
| [OTHMaterials.registerAll](../src/main/java/com/newmaa/othtech/common/materials/OTHMaterials.java) | 不创建材料、流体、单元，不分配替代材料 ID | 在材料列表末尾注册 `OTHLiquidMana`，流体 `othliquidmana` |
| [AbstractSanctumContent](../src/main/java/com/newmaa/othtech/common/materials/AbstractSanctumContent.java) | 只取 `liquid mana`，中间有空格 | 只读 OTH 材料的 `mFluid` |
| [MachineLoader](../src/main/java/com/newmaa/othtech/common/machine/MachineLoader.java) | 使用 TST 魔力仓 18979，不注册 23604 | 注册 `OTHManaHatch` 23604，标准 GT 输入仓，10 Mana/L，50 L/t |
| [ItemRegister](../src/main/java/com/newmaa/othtech/common/item/ItemRegister.java) | 不初始化占位 Meta，保留原有其他 Meta | `MetaItemOTH` 66-70 依次为神经元件、基板、帆片、框架、凭证，仅预留身份 |
| [RecipeLoader](../src/main/java/com/newmaa/othtech/recipe/RecipeLoader.java) | 不实例化 `RecipesMana`，不加转换配方或并行产线 | [RecipesMana](../src/main/java/com/newmaa/othtech/recipe/RecipesMana.java) 注册仓合成、魔力单元注魔与返还、异界蜂巢提取 |

有 TST 但其流体缺失时，`RecipesAbstractSanctum` 记录错误并停止导入，不能改用 OTH、忽略成本或补注册。`OTHItemList` 中声明枚举不代表已注册，不得在另一分支调用未设置条目的 `get()`。原有面向 TST 的太阳矿石、戴森球 Mixin 是集成逻辑，不是替代内容。

Forge 使用 `before:TwistSpaceTechnology`，不强制安装。开发运行默认不引入 TST，使用 `-PwithTst=true` 启用；完整客户端锁文件仍会安装它。不要在同一存档直接切换模组组合，两个分支的流体和仓没有自动迁移。

## 首轮审计：TecTech 机械方块

方块为 `TTCasingsContainer.sBlockCasingsTT`，注册名 `gt.blockcasingsTT`。GT5U 的 `tectech/thing/casing/BlockGTCasingsTT.java:38-57` 负责绑定 Meta 到 `CustomItemList`，不代表有生存配方。项目机器目录直接引用了 11 种 Meta。以下 4 种在 GT5U 源码未找到产出，在 TST 找到明确产出。无 TST 时由 [RecipesTSTPatch](../src/main/java/com/newmaa/othtech/recipe/RecipesTSTPatch.java) 补方；有 TST 时不实例化这个配方池。

| Meta / 名称 | TecTech 枚举 | TST 产出位置 | 单次加工 |
| --- | --- | --- | --- |
| 6 遏制场发生器 | `eM_Containment_Field` | `GTCMMachineRecipes.java:959` | 组装机，10 号电路，UHV，60 秒，4 个 |
| 9 时空扭曲机械方块 | `eM_Spacetime` | `GTCMMachineRecipes.java:718` | 装配线，研究 7 号分子线圈，UHV，512 秒，1 个 |
| 10 传输机械方块 | `eM_Teleportation` | `GTCMMachineRecipes.java:1186` | 装配线，研究等离子锻炉，UMV，120 秒，1 个 |
| 12 终极分子机械方块 | `eM_Ultimate_Containment` | `DSPRecipePool.java:216` | 组装机，UMV，300 秒，1 个 |

TST 源码相对 `com/Nxer/TwistSpaceTechnology/recipe/`：`craftRecipe/machine/GTCMMachineRecipes.java`、`machineRecipe/expanded/DSPRecipePool.java`。入口在 `RecipeLoader.java:95,125`。不要把 `gt.blockcasings2:8` 与上述 TT:6 混同，也不要因为 TST 输出 TT:13、14 就假定本项目结构需要它们。

### 受影响的结构

下表按结构定义的字符列出。`buildAndChain` 表示舱位可以用该外壳填充，不等同于每格强制使用该外壳。具体数量应对解压后的形状和舱位规则复核。

| 机器 | 固定位置（字符 → Meta） | 舱位外壳 |
| --- | --- | --- |
| [OTELargeBin](../src/main/java/com/newmaa/othtech/common/machine/OTELargeBin.java) | G → 6 | 无此类缺口 |
| [OTEMegaEEC](../src/main/java/com/newmaa/othtech/common/machine/OTEMegaEEC.java) | J → 6，K → 9 | 无此类缺口 |
| [OTEMegaQFT](../src/main/java/com/newmaa/othtech/common/machine/OTEMegaQFT.java) | I → 9，J → 10，K → 12 | 无此类缺口 |
| [OTESunFactory](../src/main/java/com/newmaa/othtech/common/machine/OTESunFactory.java) | H → 6 | [I → 12](../src/main/java/com/newmaa/othtech/common/machine/OTESunFactory.java) |
| [OTEMegaIsaForge](../src/main/java/com/newmaa/othtech/common/machine/OTEMegaIsaForge.java) | D → 10 | [E → 12](../src/main/java/com/newmaa/othtech/common/machine/OTEMegaIsaForge.java) |
| [OTEBBPlasmaForgeModule](../src/main/java/com/newmaa/othtech/common/machine/OTEBBPlasmaForgeModule.java) | V → 10 | P → 12 |

另有 [RecipesMain:443](../src/main/java/com/newmaa/othtech/recipe/RecipesMain.java#L443) 使用 16 个 TT:9 作输入。修复结构时不能只改结构检查而忽略控制器生产链。

### 排除项与替换表

GT5U `tectech/loader/recipe/Assembler.java:82,94,111,2704,126` 分别产出 TT:0、1、2、3、4；`AssemblyLine.java:81,60` 产出 TT:7、8。另一组 `sBlockCasingsBA0:10/11/12` 可在 `gregtech/loaders/postload/recipes/BECRecipes.java:471,491,511` 找到 `addBec` 产出。它们不应因编号相同被重复补方。

| 原输入 | 无 TST 时的输入 | 方块与数量 |
| --- | --- | --- |
| `SpaceWarper` | 韭菜盒子 `LeekBox` | TT:9 ×8，TT:10 ×24 |
| `StellarConstructionFrameMaterial` | 铱锇钐合金粉 `dustIrOsSmM` | TT:12 ×1，TT:10 ×4 |
| `ParticleTrapTimeSpaceShield` | NeI 合金粉 `dustLookNEIM` | TT:10 ×32 |

TT:6 无替换。TT:9 和 TT:10 分别扫描 2 和 24 小时，均为 30 EU/t。保留 TT:9 的 16 个输入槽，不合并重复的板和透镜。TT:10 仍消耗 4 个 TT:12。不得把缺失焊料改为普通焊锡。四条配方均使用 GT5U 原方块，不能用占位物替代正式输入。

### 其他配方

| 用途 | 有 TST | 无 TST |
| --- | --- | --- |
| 深度精工戴森群模块 | `MetaItem01:9` ×16 和 `:17` ×4 | NeI 合金粉 ×16 和铱锇钐合金粉 ×4，产量仍为 16,384 |
| Aleph 计算矩阵 | `MetaItem01:26` ×4 | NeI 合金粉 ×4 |
| TST 汉堡 | `ProofOfHeroes` ×1 | 韭菜盒子 ×1 |
| 虚空枢纽高级配方 | `ingotAxonium` ×256 | `ingotOTHAxonium` ×256 |
| 太阳工厂 TST PCB | 产出 `MetaItem01:30` | 不注册该条，继续注册后续配方 |

这些替换只在无 TST 时生效。安装 TST 后如果注册表缺项，跳过并记录对应配方，不切换到低成本输入。新增补方前仍要复核其他附属模组和整合包脚本是否提供相同路径。

## 焕律璨金与灵韵合金

仅在没有 TST 时，`OTHMaterials` 在魔力后追加 [AxoniumMaterials](../src/main/java/com/newmaa/othtech/common/materials/AxoniumMaterials.java) 的 `OTHAxonisAlloy` 和 `OTHAxonium`。`MachineLoader` 注册金属块和 23605 至 23610 六档导线，`ClientProxy` 设置焕律璨金渲染器，`RecipeLoader` 加载 [RecipesAxonium](../src/main/java/com/newmaa/othtech/recipe/RecipesAxonium.java)。安装 TST 时这些注册全部跳过；缺少 `ingotAxonium` 时不得用粉末或 OTH 锭回退。

属性来源：TST 0.8.0 `common/material/MaterialsTST.java:67,95`。灵韵合金熔点 13000 K、高炉 13200 K、加工 UIV；焕律璨金熔点 23000 K、高炉 26000 K、加工 UMV，额外生成等离子体和纳米蜂群。两者禁用自动高炉配方，后者禁用自动真空冷冻。金属块参考 `common/init/BlockRegister.java:538`，外观复用 GT 红钢和红合金贴图。导线按 `MaterialFix` 的 1/2/4/8/12/16 倍规格注册，单倍 100 万 A，电压 `Integer.MAX_VALUE`，零线损、无触电、无包皮版。

| 来源与机器 | 无 TST 时的配方 | 加工条件 |
| --- | --- | --- |
| `MaterialFix` 合金冶炼炉 | 电路 6，DRAGON_METAL、HYPOGEN、Creon、Ichorium、Terbium、Shirabon 粉依次 5、3、2、1、1、1 → 1728 L 熔融灵韵合金 | UMV，720 秒 |
| `MaterialFix` 气体高炉 | 灵韵合金粉 ×1 → 普通锭 ×1；电路 11，气体基量 1000 L | UMV，13200 K，720 tick 按氦气倍率换算 |
| `FusionReactorRecipePool:52` 聚变 | 熔融灵韵合金 144 L + Protomatter 1000 L → 熔融焕律璨金 144 L | UEV，64 tick，启动 60 亿 EU |
| GT5U `ProcessingIngot:63` 流体固化 | 每 144 L 熔融金属浇铸 1 锭 | GT 自动生成，不重复补方 |
| `MaterialFix` 流体提取 | 焕律璨金粉 ×1 → 熔融焕律璨金 144 L | UHV，240 tick |
| `MaterialFix` 神铸等离子体 | 焕律璨金粉 ×1 或熔融焕律璨金 144 L → 等离子体 144 L | MAX，25 秒，等级 2，单步 |
| `MaterialFix` 超越等离子混合 | 电路 20，前五种金属等离子体依次 5000、3000、2000、1000、1000 L，熔融 Shirabon 和 PrimordialMatter 各 1000 L → 焕律璨金等离子体 120000 L | MAX，45 秒 |
| `NanoForgeRecipePool:34` 纳米锻炉 | 焕律璨金块 ×8，UU 物质 200 万 L、PhononMedium 4000 L、无限等离子体 8000 L，加下列替代物 → 纳米蜂群 ×2 | MAX，等级 3，750 秒 |

纳米锻炉的 `EnergyFluctuationSelfHarmonizer`、`CoreElement` 分别换成黄桃和 `dustSnAsM`，均为零数量催化剂。`AnnihilationConstrainer`、`PerfectEngravedEnergyChip`、`InformationHorizonInterventionShell` 分别换成韭菜盒子 ×1、铱锇钐合金粉 ×4、NeI 合金粉 ×16。验收时检查无 TST 的浇锭、压块和纳米蜂群产线，有 TST 时检查 OTH 两种材料、金属块、六档导线和配方均未注册。

## OTE 无线充电器

[OTEWirelessCharger](../src/main/java/com/newmaa/othtech/common/machine/OTEWirelessCharger.java) 两档均采用转置扫描, 底层前侧正中为主机, 空格不检查。建造时 1 张蓝图选 T1, 2 张及以上选 T2。成形时主机正后方一格的固定方块区分两档 (T1 为 A, T2 为 M), 只在完整校验该档结构和能源仓后应用参数限制。旧 3×3×3 不再成形。

[T1 特斯拉线圈](../src/main/resources/assets/123technology/structures/ote/OTEWirelessCharger_shapeT1.shape.gz) 为 13×10×9, 偏移 `(6, 9, 0)`。扫描中的 `F` 已合并到 `C`, 47 个基座位中至少一个替换为普通、多安或激光能源仓, 不限后侧。

GT5U `5.09.54.265` 的 `Casings.java:970-983` 中 C/D/E 的枚举名与实际物品名错位。结构按 `BlockGTCasingsBA0.java:48-58` 的实际 Meta 匹配, 扫描枚举只作对照。下表的 BA0 指 `TTCasingsContainer.sBlockCasingsBA0`。

| 位置 | 扫描枚举 | 实际方块 | 原生产出 |
| --- | --- | --- | --- |
| A ×37 | `EVMachineCasing` | `sBlockCasings1:4` EV 机械方块 | `MTERecipeLoader.java:2230` 钛板与扳手工作台合成 |
| B ×8 | `EVSuperconductorPrimaryTeslaWindings` | BA0:3 EV 初级绕组 | `Assembler.java:194` EV 超导双线、云母绝缘箔、熔融铂 |
| C ×47 | `ZPMSuperconductorPrimaryTeslaWindings` | BA0:6 特斯拉基座 0-46 个, 能源仓 1-47 个 | `Assembler.java:136` 镍锌铁氧体板与框架 |
| D ×78 | `TeslaBaseCasing` | BA0:7 特斯拉环 | `Assembler.java:145` 铝箔与铝框架 |
| E ×7 | `TeslaToroidCasing` | BA0:8 特斯拉次级绕组 | `Assembler.java:155` 绕组元件、云母绝缘箔、熔融银。元件由 `Assembler.java:2435` 用琥珀金细线、镍锌铁氧体环和环氧树脂组装 |

[T2 浑天仪](../src/main/resources/assets/123technology/structures/ote/OTEWirelessCharger_shapeT2.shape.gz) 为 25×19×21, 偏移 `(12, 18, 0)`。底座前后各 6 个 `H` 位, 合计至少一个普通、多安或激光能源仓。其余 `H` 位使用超能机械方块, `P` 不可换仓。以下 TT 指 `TTCasingsContainer.sBlockCasingsTT`, 对应 `BlockGTCasingsTT.java` 的实际 Meta。

| 位置 | 实际方块 | GT5U 原生产出 (`tectech/loader/recipe/`) |
| --- | --- | --- |
| P ×374, H ×12 | TT:0 超能机械方块, 合计 374-385 个 | `Assembler.java:82` 组装机输出 `eM_Power`, LuV |
| M ×321 | TT:4 分子机械方块 | `Assembler.java:126` 以超能机械方块等组装 `eM_Containment`, UV |
| W ×86 | TT:7 分子线圈 | `AssemblyLine.java:81` 研究 `eM_Hollow`, 装配线每次输出 4 个 `eM_Coil` |
| G ×108 | `BlockQuantumGlass.INSTANCE:0` 量子玻璃 | `Assembler.java:51` 分子机械方块、强化玻璃及熔融特林金属 (缺失时为锇) |

TecTech `MainLoader.java:67` 调用 `BaseRecipeLoader.run()`；后者在安装 NewHorizonsCoreMod 时注册组装机和装配线配方, 项目 `dependencies.gradle` 已引入该依赖。上述路径均不依赖 TST, 两个分支共用原生配方, 无需补方。此为源码核对, 不代表已在游戏内验证。

## 珍妮纺线机・超导版

[控制器 23621](../src/main/java/com/newmaa/othtech/common/machine/OTESuperconductorWire.java)在有无 TST 时均使用同一套原生结构。TT:0、TT:4 和 BA0:6 至 8 的产出见上表。舱底中心使用 TT:4，旧试搭底座仅保留注册供旧档读取。

| 部件 | 无 TST 时的取得途径 |
| --- | --- |
| BA0:5 LuV 初级绕组 | GT5U 的 TecTech `Assembler` 在 LuV 组装机中用 8 根 LuV 超导双线、28 张云母绝缘箔和 144 L 熔融铟制作 1 个。可先用原组装机路线生产超导线。 |
| 40 块同级部件装配线外壳 | 最低 UV（Meta 7）。GT5U 的 `ComponentAssemblyLineMiscRecipes` 用 ZPM 外壳研究后在装配线制作 UV 外壳。`BECRecipes.addBec` 提供 UMV 外壳（Meta 11）。 |
| 84 块同级加热线圈 | GTNH Core Mod 的 `AssemblerRecipes.makeCoilRecipes` 用 8 根白铜双线、12 份硅酸铝棉、288 L 熔融锡和 3 号电路组装白铜线圈。 |
| 98 块同级玻璃 | 使用 `GTStructureUtility.chainAllGlasses`，可用下节的 GT 强化玻璃。更高等级的配方需要相应等级玻璃。 |

[快速超导制造](../src/main/java/com/newmaa/othtech/recipe/RecipesSuperconductorWire.java)从组装机复制符合条件的单倍成品线配方，保留原生产路线，无需注册 TST 替代物或补方。

## 大型超理学反应器

[中环蓝图](hyperology.md#大型超理学反应器)使用 88 块 GT 强化玻璃。GT5U 5.09.54.265 的 `Casings.ReinforcedGlass` 和 `BlockGlass1` 均指向 `sBlockGlass1:10`。`ProcessingPlate.registerPlateAlloy` 在合金炉中用 1 份 `plateAlloyCarbon` 加 3 块玻璃或 3 份玻璃粉产出 4 块，4 EU/t、20 秒，无需 TST。其余 B 至 G 均为 OTH 自有方块，使用 `hyperologyCasings` 的 Meta 0、3、4、5、6、8。[RecipesHyperology](../src/main/java/com/newmaa/othtech/recipe/RecipesHyperology.java) 在两种环境共用的加载流程中登记 IV 主机和[九种专用方块](hyperology.md#机械方块组装)的组装机配方，无需 TST 补方。双环境验收时检查鉲箔、熔融聚甲烷、两种合金及[首批锑刚石](hyperology.md#合金与锑刚石生产)的实际获取路径。

## 特大锑场发生器

[钆铍机械方块](hyperology.md#机械方块组装)使用 `hyperologyCasings:9`。普通和无单元搅拌机均可用钆粉与铍粉合成钆铍合金粉。BW 提供熔炼和压板配方，IV 组装机用合金板、钨钢框架、聚甲烷板和熔融焊锡制作机壳。材料和机壳在有无 TST 时走同一注册路径。现有中环蓝图仍用钚锑合金机械方块，不能用钆铍机械方块替换。

[八塔蓝图](hyperology.md#特大锑场发生器)的数字字符直接对应 `hyperologyCasings` 的 Meta 0 至 9。下表按 GT5U 5.09.54.265 和 NewHorizonsCoreMod 2.9.99 的注册与配方源码核对外部方块。两种环境均使用原生方块和配方，无需 TST 替代物或补方。

| 字符与数量 | 方块与实际 Meta | 无 TST 时的产出路径 |
| --- | --- | --- |
| A ×2,000 | 一体化框架 III，`blockCasingsTieredGTPP:7` | GT++ `RecipesMachinesTiered`，ZPM 组装机，20 号电路，输出 `GTPP_Casing_ZPM` |
| B ×512 | 计算机机械方块，`sBlockCasingsTT:1` | TecTech `Assembler`，ZPM 组装机用超能机械方块等制作 `eM_Computer_Casing` |
| C ×32 | ZPM 元件装配线机械方块，`componentAssemblylineCasing:6` | Good Generator `ComponentAssemblyLineMiscRecipes`，扫描 LuV 机壳后用装配线以 LuV 功率制作 `Compassline_Casing_ZPM` |
| D ×1,232 | ZPM 特斯拉初级绕组，`sBlockCasingsBA0:9` | TecTech `Assembler`，ZPM 组装机用 ZPM 超导双线、云母绝缘箔和熔融硅岩制作 `tM_TeslaPrimary_6` |
| E ×64 | Trinium 线圈，`sBlockCasings5:10` | NHCore `com.dreammaster.gthandler.recipes.AssemblerRecipes`，ZPM 组装机，3 号电路，输出 `Casing_Coil_Trinium` |
| F ×32 | ZPM 钒氧化还原电池，`blockCasings3Misc:6` | GT++ `RecipesMachinesCustom`，LuV 组装机用 LuV 电池、铱合金板、电路、超导线和氩气升级 |
| G ×6,026 | 锇强化硼硅玻璃，`bw_glasses[0]:5` | BartWorks `FluidSolidifier`，ZPM 流体固化机，每块基础硼硅玻璃消耗 1,152 L 熔融锇 |
| H ×512 | 聚变机械方块 Mk-II，`sBlockCasings4:8` | GT `gregtech.loaders.postload.recipes.AssemblerRecipes`，LuV 组装机升级初级聚变机壳，输出 `Casing_Fusion2` |

TecTech 的两条组装机配方依赖项目已引入的 NHCore。D 位按 `BlockGTCasingsBA0` 的实际注册检查，`Casings.ZPMSuperconductorPrimaryTeslaWindings` 在此版本会误取基座 Meta 6。双环境验收时应检查用基座替换绕组或拆掉任一玻璃后都不能成形。控制器自身的合成配方待定。

## 微型宇宙收藏家的展柜（星翼 V2）

[展柜](../src/main/resources/assets/123technology/guidenh/_zh_cn/microcosm/structure.md)使用原生 BA0:11 强化空间外壳和 BA0:10 强化时间外壳。GT5U 5.09.54.265 的 `BECRecipes.addEyeOfHarmonyCasings` 为两者分别登记每批 4 个的配方。星翼、环梁和灯带使用下表中的三种正式材料。32 个可选仓位允许用 BA0:11 封住，八个球心留空。两个环境均无需替代注册或补方。

[RecipesMicrocosmCabinet](../src/main/java/com/newmaa/othtech/recipe/RecipesMicrocosmCabinet.java) 在两个环境均注册两条 UXV 组装机配方、控制方块装配线和主控 BEC 配方。不依赖 TST 专属材料，不给调试盘加配方。

- 2026-12-28 在含 TST 0.8.3 和无 TST 两套 GTNH 2.9.0 隔离服中核对。23626 用 AE2 人造宇宙物品元件，23627 用 AE2FC 人造宇宙流体元件，两者在太空组装机产出。进阶存储输入仓 (ME) 由组装机制作。拉格朗日稳定器、引力透镜矩阵和视界汇流阀均有黑日装配线配方。
- 无 TST 时，控制方块用到的机械奇点和最终棱镜来自艾萨锻炉，磁物质框架、承重分配机械方块和两种势能方块有组装机配方。主控的两种星门水晶可从神之锻炉取得。四种星门方块由 Avaritia 的 `ExtremeCraftingManager` 提供，已逐个核对 `stargateRing:0/1`、`stargateBase:0` 和 `stargateController:0`。安装 TST 时还能在它的终极合成展示表中查到这四项。普通星门辐射防护板和历史版本 `PolychromeGatePlate` 是不同物品，后者有装配线配方。
- 两个环境的主控均为 2,013,265,912 EU/t、199,999,980 tick，核对 16 个输入槽、16 个纳米蜂群等级和四种纠缠态物质。深度精工照常导入装配线和 BEC。两种环境均未发现配方竞争。

| 字符与数量 | 方块 | 无 TST 的制作路线 |
| --- | --- | --- |
| `@` ×98 | 微型宇宙控制方块 `123technology:microcosmControl:0` | 在 UMV 扫描仪研究收纳总线，120 秒。UXV 装配线使用专用仓和总线各 1 件等 16 项物品及 4 种流体，200,000 tick 产 16 块。 |
| `y` ×41,038 | 白矮星物质块 `gregtech:gt.blockmetal9:6` | 原生鸿蒙之眼可产熔融白矮星物质，铸锭后每 9 锭用 UXV 压缩机压成 1 块，196 tick。 |
| `z` ×10,515 | 无尽冷却机械方块 `gregtech:gt.blockcasings8:14` | GT5U `PCBFactoryRecipes` 用 1 个 Hypogen 框架、2 个无尽转子、6 张铥板和 1,152 mB 熔融时空在 UMV 组装机制作 1 块，200 tick。 |
| `*` ×163 | 日核凝晶导光板 `123technology:solarCasing:5` | [黑日系列](machines/blacksun.md)的太阳核心提供日耀素和日核凝晶。[RecipesBlackSun](../src/main/java/com/newmaa/othtech/recipe/RecipesBlackSun.java) 第 13 条用普通和无瑕凝晶、2,304 mB 日耀素等在 UMV 组装机制作 4 块，240 tick。 |

2026-12-28 在含 TST 0.8.3 的隔离服和未安装 TST 的独立新世界读取 GT 配方表，两边均有表中 y、z、* 三种材料的产出，白矮星物质块另有挤压机路线。三个配方均不需要展柜本身。含 TST 的存档副本已验证换材成形和原盘续作。无 TST 环境仅核对注册，未实测建造与生存生产。

## 双环境验收

`compileOnly` 始终保留 TST；`-PwithTst=true` 额外引入开发运行依赖，默认关闭。`-PwithTst=false` 不会移除实例中已有的 JAR，也不改整合包锁文件。检查实际加载日志、运行类路径和发布元数据。公共类不能在签名或静态初始化时强制解析可选类型。

- **安装 TST**：用备份存档核对注册 ID、液态魔力、太阳矿石与戴森球限制。比较主配方、电路、太阳工厂、虚空枢纽和深度精工的输入输出、NBT、研究条件、耗时、功率和注册次数。不要只对比总数。
- **不安装 TST**：在新世界验证客户端与专服启动、NEI 和生产。检查可选输入缺失不会导致少扣或空配方，零数量催化剂保持原语义。交叉测试 GTNL 开关，不用原存档做缺模组试验。

## 复查流程

1. 从机器目录检索 `ofBlock`、`buildAndChain`、`newAnyOrCasing`、`Pair.of` 和自定义结构辅助类，记录方块实例、Meta、形状字符及替代条件。不要用贴图索引代替 Meta。
2. 在实际版本的 `sources.jar` 中由方块注册反查物品枚举，同时查原始 `ItemStack`、字符串注册名、循环和辅助函数。区分输出、输入、研究物、展示配方及注释。检查配方池是否被调用。
3. 下一批核查 `sBlockCasingsDyson:1/5/9`、太空电梯外壳及动态分级结构。未查到 GT5U 输出不代表一定由 TST 提供；继续查 GTNH Core、其他模组及整合包脚本。
4. 在隔离实例分别检查实际加载列表、NEI 产出、生产、成形和存读档。有 TST 时确认 OTH 魔力流体、仓、占位物及补方全部缺席；无 TST 时验证魔力池双向守恒、圣所扣料和结构方块从原料到成形的完整路径。记录实测版本和结果后才把源码判断升级为运行结论。
