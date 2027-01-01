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

上帝机一号、二号按注册表生成拆构配方。TST 0.8.0 的 `MaterialsTST.Dubnium` 绑定 `Element.Db`，启用 TST 时自动识别其原生粉，新增一对配方。无 TST 时跳过该元素，不注册替代粉或补方。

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
| `@` ×98 | 微型宇宙控制方块 `123technology:miscCasings:1` | 在 UMV 扫描仪研究收纳总线，120 秒。UXV 装配线使用专用仓和总线各 1 件等 16 项物品及 4 种流体，200,000 tick 产 16 块。 |
| `y` ×41,038 | 白矮星物质块 `gregtech:gt.blockmetal9:6` | 原生鸿蒙之眼可产熔融白矮星物质，铸锭后每 9 锭用 UXV 压缩机压成 1 块，196 tick。 |
| `z` ×10,515 | 无尽冷却机械方块 `gregtech:gt.blockcasings8:14` | GT5U `PCBFactoryRecipes` 用 1 个 Hypogen 框架、2 个无尽转子、6 张铥板和 1,152 mB 熔融时空在 UMV 组装机制作 1 块，200 tick。 |
| `*` ×163 | 日核凝晶导光板 `123technology:solarCasing:5` | [黑日系列](machines/blacksun.md)的太阳核心提供日耀素和日核凝晶。[RecipesBlackSun](../src/main/java/com/newmaa/othtech/recipe/RecipesBlackSun.java) 第 13 条用普通和无瑕凝晶、2,304 mB 日耀素等在 UMV 组装机制作 4 块，240 tick。 |

2026-12-28 在含 TST 0.8.3 的隔离服和未安装 TST 的独立新世界读取 GT 配方表，两边均有表中 y、z、* 三种材料的产出，白矮星物质块另有挤压机路线。三个配方均不需要展柜本身。含 TST 的存档副本已验证换材成形和原盘续作。无 TST 环境仅核对注册，未实测建造与生存生产。

### 展柜与上帝机共用的机械方块

两套隔离服均已核对 [`miscCasings`](../src/main/java/com/newmaa/othtech/common/blocks/misc/BlockMiscCasings.java) 的组装机、装配线产出和 StructureLib 放置条件。上帝机的 `J` 只接受 Meta 0，展柜的 `@` 只接受 Meta 1。两者都参与 GT 机器更新，掉落保留 Meta。

无 TST 隔离服另用旧版生成的世界验证了 `divineAntimonyCrownCasing` 和 `microcosmControl` 的迁移。跨区块放置的机壳、箱内物品和重启后首次访问的远处区块均转换正确，物品数量、自定义名称和附加 NBT 保持不变。将旧注册名的命名空间改为 `123Technology` 的副本也通过了检查。

## 超理学上帝机

[浮岛复合体](hyperology.md#超理学上帝机)使用九份蓝图。两种环境均按 [RecipesHyperology](../src/main/java/com/newmaa/othtech/recipe/RecipesHyperology.java) 和 [RecipesHyperologyStar](../src/main/java/com/newmaa/othtech/recipe/RecipesHyperologyStar.java) 登记，未新增 TST 替代物或补方。H 默认使用钆铍机械方块。0 到 F 对应超理学机壳的十六进制 Meta。岛面金框的中心标记使用铌钛镁激发机械方块，副塔绕组和支架按所属阶段取材。

[中枢结构](../src/main/java/com/newmaa/othtech/common/machine/OTEHyperologyPart.java)的 I、K 使用 GT5U 5.09.54.265 的原生方块，J 为上帝锑冠机械方块。中枢含八岛和断环，三种机壳从 UHV 开始用于全部九份结构。有无 TST 均可用 GT5U、NewHorizonsCoreMod 2.9.99 和本模组的配方制作。

| 中枢用量 / 满配总用量 | 方块与实际 Meta | 无 TST 时的产出路径 |
| --- | --- | --- |
| I 与 P ×34,030 / 75,894 | 中子素稳定机壳 `sBlockCasings10:8` | NHCore `AssemblerRecipes`，UV 组装机 16 号电路，UHV 机壳 ×1、ZPM 场发生器 ×1、硅岩合金框架 ×4 和螺丝 ×24，产出 4 个。UHV 机壳用 8 块中子素板配 8 号电路组装 |
| J ×23,741 / 37,397 | 上帝锑冠机械方块 `123technology:miscCasings:0` | NHCore 的 LV 组装机配方用 6 块 Stellite 板和 1 个 Nitinol 60 框架做 1 个激光约束机壳 `sBlockCasings10:1`。每 32 个配 8 颗皇冠锑、4 块钆铍机壳、1 个 UHV 电路和 510 L 激发态锑，在 UHV 组装机中用 100 tick 制成 32 个锑冠机壳 |
| K ×7,014 / 21,278 | 活性中子素压缩机壳 `sBlockCasings10:7` | BartWorks `Assembler` 在 LuV 组装高级防辐射机壳。NHCore `ChemicalBathRecipes` 在 UV 用 1,152 L 熔融中子素浸洗成普通中子素机壳 `sBlockCasings10:6`，再由 `PolarizerRecipes` 在 UV 磁化，产出 1 个 |
| L / M / N / O 共 374 / 374 | 原版萤石 `minecraft:glowstone:0` | GT5U `CompressorRecipes` 用 4 份萤石粉压缩，2 EU/t、15 秒。也可在 `FluidSolidifierRecipes` 用方块模具和 576 L 熔融萤石凝固，4 EU/t、12 tick |

中枢蓝图有 33,998 个 I 位和 32 个 P 位。P 位默认搭建中子素稳定机壳，可换成任一副机控制器。满配时每座副塔有 3 个 I 位和 1 个控制器与底座重合。表中中枢用量含 32 个空位机壳，满配总量已扣除 8 个替换件及 24 个重复机壳。

主塔内灯只用原版萤石搭建。L、M、N、O 灯位分别允许保留旧版中子素稳定机壳、激光约束机壳、钆铍机械方块和罗丹线圈 IV。各位置只接受对应的旧方块或萤石，空位不能成形。表中按新建时全部使用萤石计数。

| 阶段 | 新增结构材料 | 组装机批次的主要投入 |
| --- | --- | --- |
| UHV | A 罗丹 IV ×16、D 粒子管道 ×32 | 罗丹 III ×16 + UHV 发射器，或钚锑合金管道 ×32 + 锑场束流器 ×4 |
| UIV | B 罗丹 V ×16、E 超临界拘束 ×16 | 罗丹 IV ×16 + UHV 场发生器 ×4，或铌钛镁激发机械方块 ×16 + 工业聚能锅 ×8 |
| UXV | C 罗丹 VI ×16、F 观测机壳 ×16 | 罗丹 V ×16 + UMV 发射器，或超临界拘束 ×16 + UMV 传感器 |

每批另需 4 块钆铍机壳、1 个对应阶段电路和 510 L 激发态锑。旧机壳用原有组装机路线。七号使用罗丹 IV 和钚锑合金机壳，八号使用罗丹 V 和超临界拘束机壳。两种环境共用 GT 原生束流仓和管道。

[控制器制造](hyperology.md#控制器制造)在两种环境共用同一套配方。中枢和 1、2、7、3、4 号各用一种研究样品，凭数据棒上装配线。GT 的 `Casing_MAX` 对应中子素 UHV 外壳。UHV 用 UEV 和 UHV 电路，UIV 用 UMV 和 UIV 电路，末两槽接受对应矿辞。UHV 的扫描仪、离心机、电磁分离机、物质生成机、复制机和极化机均可在工作台合成。三号装配用 24 台大型反应器，四号用 8 台特大锑场发生器，研究样品另计。两塔均使用 UIV 场发生器。三号和八号需要的稳定重子容纳单元、三号需要的稳定轻子容纳单元由 GT 束流合成器生产，七号即可供束。

8 号在 UMV 的 BEC 装配，最高纳米蜂群等级为 5。5、6 号在神之艾萨锻炉的艾萨锻炉模式制造，均为 UXV，基础耗时 4 小时，直接使用四种原始流体。三台均直接使用同档场发生器。GT5U 5.09.54.265 的 `ResearchStationAssemblyLine` 中，UMV 和 UXV 场发生器分别需要 UXV 和 MAX 电路。末两槽还要高一档和同档电路包，每包折合 16 个电路。五号使用三号塔的棍木聚合前驱体和黑日的拉格朗日稳定器，六号使用日核凝晶导光板和引力透镜矩阵。[黑日配方](../src/main/java/com/newmaa/othtech/recipe/RecipesBlackSun.java)中，导光板由组装机生产，稳定器和透镜矩阵由装配线生产。两种环境均不注册替代物或补方。

有无 TST 均由 BW 注册[皇冠锑和电黄金](hyperology.md#大型专属反应)，Meta 分别为 12349、12350。用八塔给大型反应器提供 5,100 Bs，UHV 即可先做皇冠锑，再用一颗宝石和氦气制取八锭电黄金。九份蓝图的 J 位只接受上帝锑冠机械方块。旧版激光约束机壳可拆下用于组装。UXV 聚合每批消耗电黄金 64 锭、73,728 L 黑日空无和 1,000 L 简并夸克胶子等离子体。等离子体沿用八号塔的 GT 流体，观测使用 GT 时空、永恒和队伍账户中的 419,840,000 RP。详见[棍木自动化](hyperology.md#棍木自动化)。空无沿用 UMV 拉格朗日湮灭核心的产物，两种环境都需核对该控制器的装配线配方。

`gradlew.bat hyperologyStarCheck` 检查各建设阶段的材料界限。开发服务端在不同工作目录分别带 `-PcheckHyperologyRegistry=true -PwithTst=false` 和 `-PcheckHyperologyRegistry=true -PwithTst=true` 启动，查看 `Hyperology star checks passed` 及实际 TST 状态。该测试在 Forge 启动后核对同档机器外壳、UHV 整机、黑日部件和束流零件来源、各塔关键部件数量、跨级电路与电路包、六种主机研究样品的唯一性、数据棒读写、八号 BEC 的纳米蜂群与凝聚态生成配方、两条棍木主机锻炉配方的唯一匹配与原始流体用量、深度精工仅导入六条装配线和一条 BEC 主机配方、九台控制器无组装机捷径、十七种超理学机壳的组装机产物、J 位搭建材料、三种 GT 机壳及中间产物的组装、浸洗和磁化配方、萤石的压缩和凝固配方、六张配方表、八号塔两档随机性实验、棍木跨塔交接所需的流体和单批扣料。仅启用此检查时，Gradle 从专服类路径排除只供客户端使用的 Angelica。

2026-12-29 在含 TST 和无 TST 的两套隔离开发服中验证中枢和八座副塔成形。七号通过两条各 87 根的普通直管向八号供束，实测产出 1,000 L 简并夸克胶子等离子体。另向输入仓注入对应门槛的质子包，核对其余 14 种模式的粒子类型和数量。测试覆盖缺一路输入、断场暂停、存读档、切换配方、流体堵塞和双路同步交付。测试直接设置场强与储能，未覆盖客户端操作和持续供电。

2026-12-28 在含 TST 和无 TST 的两套隔离开发服中核对注册表，并在独立测试世界放置实体方块和仓室。两边均验证七台控制器成形、缺失岛面标记时中枢拒绝成形、重复副塔接替、双场点火、普通无线输出限幅、原子拆构和断场后继续生产海珀珍。棍木链验证了缺电黄金、空无少 1 L、观测输出堵塞、中枢存读档和旧观测塔缓冲迁移。另用拒绝提交的 ME 测试总线核对回滚。四朝向和全部岛位组合由蓝图回归覆盖。该轮没有逐项操作客户端投影、生存搭建或完整 AE 网络。

前厅平台和四角下锥沿用原有材料与配方。蓝图回归检查四个方向的下锥位置、主控和仓位前方的净空、两道金边的四个转角、32 个机位与八种副塔的配合、374 盏内灯和 7,647 个可站立位置的模拟方块光。圆角改造前的四向机位版在有无 TST 的隔离服中各搭建一座中枢和六座副塔，副机覆盖四种朝向。两边均通过机位替换、已有控制器保护、空洞与错误方块拒绝、生存补位扣除一块机壳、40 tick 巡检、停机断开和重连。面板状态核对了服务端同步值，未检查客户端排版。

以下光照实测记录对应改造前的八锥结构。

空心版在两套隔离服中额外验证了分段搭建后的[光照恢复](../src/main/java/com/newmaa/othtech/common/machine/machineclass/hyperology/TempleLighting.java)。周边区块载入后复检，7,253 个脚下有支撑、上方有一格净空的内腔位置实测最低方块光为 8。拆掉一盏灯或换成错误的旧机壳会阻止成形，补回萤石后恢复。旧八岛版保留实心内填料时，仍需按新蓝图更换所有 J 位。

锑冠机壳版在两套隔离服中用结构元素放置了 39,762 个 J 位方块，七台均能成形。抽查中枢顶盖，正常掉落为锑冠机壳。改放激光约束机壳时无法成形。用模拟玩家做生存补建，缺少锑冠机壳时保留库存，补齐后扣 1 块并恢复成形，重复执行不再扣料。更换金边后，保留原实心版内填料也能成形。

## 概率干涉仓

[概率干涉仓](hyperology.md#rp-粒子与概率干涉仓)使用 MTE ID 23637。两种环境共用同一条 UHV 研究站装配线，样品为无线锑场铁锅端子。通用仓位只在 GT 原有结构中增加可选项，自动搭建仍可使用原机壳。无新增 TST 替代物或补方。

日志须同时包含实际 TST 状态和 `RP hatch and 7 hosts`。核对研究样品、两档电路、仓室 ID、五种净水单元、鸿蒙之眼和 GT++ 量子操纵者的接入范围，以及六号塔 NEI 与单批 RP 消耗。量子操纵者只开放底部 H，顶部 T 保留输出用途。注册检查不代替放置仓室和实际工序测试。

有、无 TST 的隔离服务端均通过注册检查和 17 组临时世界测试。七台宿主逐台按完整蓝图搭建，依次验证原结构、单仓、双仓拒绝及拆除多余仓后的恢复。另十组调用实际工序方法，覆盖七台宿主、六号塔的外部仓与自动交接模式，以及八号塔的随机性实验。测试使用受控的工艺状态、场强和能量缓存，未跑整条产线。

QFT 使用[两条现有配方](../src/main/java/com/newmaa/othtech/recipe/RecipesQFTRecipes.java)，核对电路选择、输入分离、物品和流体出料、熔化产物、双等离子体聚焦、实际批量、余额不足、跨队隔离、读档与停机。另用测试总线模拟开工取料被拒，确认支出退回、收入作废。复查时应同时检查仓室 Waila 数据和队伍余额。

## 环保局的屋顶与可选外饰

[环保局结构](../src/main/java/com/newmaa/othtech/common/machine/bureau/BureauStructure.java)宽 23、高 12、深 13。成形需要 772 格，包括对称地板、正门主控、后侧仓墙和第 10 至 12 层的整片屋顶。LV 消声仓在主控后 2 格、上 10 格的屋脊上，必须朝上，正上方留空 1 格。室内可自行装修。另有 759 格门廊、外墙等装饰只参加搭建投影。地板和屋顶会用到下表的石砖和大理石，安装和未安装 TST 时都通过 Chisel 加工，不注册 OTH 替代物或补方。

| 外饰字符 | Chisel 注册名与 Meta | 用凿子加工的原料 | 缺少该注册名时的原版回退 |
|---|---|---|---|
| `a` 净面大理石 | `chisel:marble:5` | 大理石 | 白色羊毛 |
| `b` 小石砖 | `chisel:stonebricksmooth:4` | 石砖 | 石砖 |
| `c` 竖纹云杉 | `chisel:spruce_planks:3` | 云杉木板 | 云杉木板 |
| `d` 中式窗棂 | `chisel:glass:2` | 玻璃 | 玻璃 |
| `e` 回纹大理石 | `chisel:marble:9` | 大理石 | 白色羊毛 |

按 GT5U 5.09.54.265 和 Chisel 2.17.34-GTNH 的注册逻辑核对，GT 的 `BlockStones` 将 `gregtech:gt.blockstones:0` 登记到 `marble` 矿辞，Chisel 的大理石加工组接受该矿辞。关闭 Chisel 自带的大理石矿脉生成后仍可使用 GT 大理石。StructureLib 1.4.47 按注册名延迟查找方块，缺失时提示和搭建都使用对应原版材料。库存缺料不会触发回退。

### 环保局升级

只替换主控正下方的一格地板。旧建筑保留原版石头也算 LV。投影时堆叠 1 至 6 个主控可依次选择六档，自动搭建只补空位，升级要先取下原方块。后墙正中的石砖仍可换成第三个流体输出仓。各档沿用 LV 能源仓、LV 输出总线和 LV 消声仓，运行功率均为 12 EU/t。

| 机械方块 | 主管单位 | 辖区（区块） | 每秒处理上限（点） | 超过此总量开始液化（点） | 工作台用板材 |
|---|---|---:|---:|---:|---|
| LV | 村委会 | 3×3 | 1,230 | 3,199,992 | 钢 |
| MV | 镇环保所 | 5×5 | 4,920 | 9,599,976 | 铝 |
| HV | 县环保局 | 9×9 | 19,680 | 31,999,920 | 不锈钢 |
| EV | 市环保局 | 17×17 | 78,720 | 115,199,712 | 钛 |
| IV | 省环保厅 | 33×33 | 314,880 | 435,198,912 | 钨钢 |
| LuV | 生态环境部 | 65×65 | 1,259,520 | 1,689,595,776 | 镀铑钯（RhodiumPlatedPalladium） |

六档均为 GT5U 的 `GregTechAPI.sBlockCasings1`，Meta 依次为 1 至 6。GT5U 5.09.54.265 的工作台配方用八块对应的板围住扳手。LuV 板材来自 BartWorks，六档均不依赖 TST。

[日常监管](../src/main/java/com/newmaa/othtech/common/machine/bureau/BureauDistrict.java)每 20 tick 处理一次。先把超出外围容量的污染液化，每点产 1 L 液态雾霾，再用剩余额度向外围分摊。每个外围区块最多分摊至 399,999 点。液化只扣实际入仓量，输出仓装不下时仍会触发停产整改。

日常监管与专项督察都以主控所在区块为中心。读取全辖区的 GT 污染记录，设备取证只查已加载区块。24 号电路仍用于专项督察，立案门槛为全区 400,000 点。立案时锁定辖区，结案后才启用更换的档位。升级前已经立案的存档按 LV 处理。

**强制督察请在存档副本中测试。** 辖区内其他玩家的在产设备、向辖区排污的界外设备都可能停机。督察还会拆除符合[取证条件](mixin-audit.md#环保局排污取证)的消声仓。强制结案发完奖励并完成内部自查后，本局会拆除自己的屋脊消声仓和主控。按时通过复查则保留本局。

## 大型冰淇淋机的两套门店

[门店结构](../src/main/java/com/newmaa/othtech/common/machine/icecream/IceShopStructure.java)共 123 格，两套装修共用 52 格，其余 71 格必须同级。Chisel 2.17.34-GTNH 的木板、玻璃、沙石和红砖雕刻组接受对应原版方块，大理石沿用上文的 `marble` 矿辞。下表省略 `chisel:` 前缀。只有指定注册名缺失时才使用括号内的原版材料，玩家缺料不触发替换。

| 蓝图字符 | 数量 | 巧克力华夫 | 草莓雪糕 |
|---|---:|---|---|
| A 地脚 | 4 | `spruce_planks:3`（云杉木板） | `oak_planks:3`（橡木木板） |
| F 柜台 | 2 | `oak_planks:5`（橡木木板） | `oak_planks:6`（白桦木板） |
| G 立柱 | 6 | `spruce_planks:3`（云杉木板） | `birch_planks:3`（白桦木板） |
| I 前后窗 | 12 | `glass:6`（玻璃） | `glass:5`（粉色染色玻璃） |
| J 墙面 | 5 | `sandstone:8`（平滑沙石） | `marble:5`（白色羊毛） |
| M 檐下 | 18 | `sandstone:12`（沙石） | `birch_planks:9`（白桦木板） |
| P 屋檐 | 14 | `spruce_planks:9`（云杉木板） | 原版粉色羊毛 |
| Q 屋顶 | 10 | `brickCustom:1`（红砖块） | `marble:13`（白色羊毛） |

两套共用 14 格 B `oak_planks:9`（橡木木板）和 5 格 L `marble:3`（錾制石砖）。其余共用位置使用石砖、红白羊毛、GT 的 LV 机械方块、铁框架、仓口和 [OTH 工作台配方](../src/main/java/com/newmaa/othtech/recipe/RecipesIceCream.java)产出的主控与检修盖。两张配方使用 GT 自带冰淇淋机、LV 机器方块、电动泵、基础电路和常规金属零件。安装或移除 TST 都不加替代物或补方。

地脚直接铺在路面上。第二层正面是 `HHH~HHH`，上一层是 `GIILIIG`。六个 H 位共需 1 个普通物品输入总线和 1–5 个物品输出总线，余位补石砖。第二层后墙是 `GIIRIIG`，上层是 `GIIJIIG`。中间的 R 位与主控同高，只能安装 1 个普通能源仓。

双环境复测时分别用 1 个和 2 个投影物品搭建两店，核对六个窗内设备和柜台位置。调换一块窗玻璃、将物品总线与能源仓互换或把草莓雪糕的地脚与立柱互换时应拒绝成形。还原后检查总线数量限制及正面六个位置的互换。

## 大型假币铸造厂的银行

[银行结构](../src/main/java/com/newmaa/othtech/common/machine/mint/MintStructure.java)和[整楼数量表](machines/counterfeit-mint.md#固定材料清单)使用同一份蓝图。整栋楼必须成形。除了原版方块和主控，结构只引用 GT5U 的方块及仓，无 TST 专属材料或 OTH 补方。下表中的数字为方块 Meta。

| 部位 | GT5U 字段与 Meta |
| --- | --- |
| 后墙填充、墙面、台基 | `sBlockStones` 3、6、7、11 和 `sBlockGranites` 3、11 |
| 管道、齿轮箱、镀铜砖 | `sBlockCasings2` 12、13、2、3 和 `sBlockCasings1` 10 |
| 金属、窗、混凝土 | `sBlockMetal2` 0、`sBlockMetal1` 15、`sBlockTintedGlass` 10、11 和 `sBlockConcretes` 11、15 |

任务币和空白硬币取自 GTNH CoreMod 的 `dreamcraft` 注册表。金 GT 币和硬币模具使用 GT5U 的 `Credit_Greg_Gold` 和 `Shape_Mold_Credit`。切换 TST 时应复测银行材料来源、开模与出货，不能仅凭方块注册成功判断生存可得性。

无 TST 的开发服以 GT5U 5.09.54.265 核对了工作台、熔炉、Chisel 和 221 张机器配方表，17 种固定 GT 方块均找到实际产出。管道、齿轮箱、镀铜砖可在工作台或 30 EU/t 组装机制作，两种工业玻璃可在 30 EU/t 组装机制作。青铜块和黄铜块均有 2 EU/t 压缩机配方。石砖和混凝土砖可用 4 EU/t 组装机加工，錾制大理石可用工作台或 15 EU/t 激光雕刻机。熔炉将大理石（Meta 0）烧为平滑大理石（7），将浅色混凝土（8）烧为平滑浅色混凝土（15）。前者也可用 Chisel 加工。上述核对覆盖最终加工步骤，未穷举上游材料的解锁条件。

## 双环境验收

`compileOnly` 始终保留 TST；`-PwithTst=true` 额外引入开发运行依赖，默认关闭。`-PwithTst=false` 不会移除实例中已有的 JAR，也不改整合包锁文件。检查实际加载日志、运行类路径和发布元数据。公共类不能在签名或静态初始化时强制解析可选类型。

- **安装 TST**：用备份存档核对注册 ID、液态魔力、太阳矿石与戴森球限制。比较主配方、电路、太阳工厂、虚空枢纽和深度精工的输入输出、NBT、研究条件、耗时、功率和注册次数。不要只对比总数。
- **不安装 TST**：在新世界验证客户端与专服启动、NEI 和生产。检查可选输入缺失不会导致少扣或空配方，零数量催化剂保持原语义。交叉测试 GTNL 开关，不用原存档做缺模组试验。

## 复查流程

1. 从机器目录检索 `ofBlock`、`buildAndChain`、`newAnyOrCasing`、`Pair.of` 和自定义结构辅助类，记录方块实例、Meta、形状字符及替代条件。不要用贴图索引代替 Meta。
2. 在实际版本的 `sources.jar` 中由方块注册反查物品枚举，同时查原始 `ItemStack`、字符串注册名、循环和辅助函数。区分输出、输入、研究物、展示配方及注释。检查配方池是否被调用。
3. 下一批核查 `sBlockCasingsDyson:1/5/9`、太空电梯外壳及动态分级结构。未查到 GT5U 输出不代表一定由 TST 提供；继续查 GTNH Core、其他模组及整合包脚本。
4. 在隔离实例分别检查实际加载列表、NEI 产出、生产、成形和存读档。有 TST 时确认 OTH 魔力流体、仓、占位物及补方全部缺席；无 TST 时验证魔力池双向守恒、圣所扣料和结构方块从原料到成形的完整路径。记录实测版本和结果后才把源码判断升级为运行结论。
