# 锑罗斯 123b｜StructureLib 蓝图与自动生成

**2026-12-17 技术评估，非已上线功能。** 目标是玩家第一次走进中央教条区时，建筑和损毁状态已随新区块生成。无需玩家摆控制器、拿投影工具、提供材料或执行命令。若以后加入遗迹修复，玩家只参与修复，不负责生成遗迹。

适用范围见[三维度总设计](ross123b-three-worlds.md)、[CD-01 及深层分区](ross123b-nerv-interior.md#dogma-plan)和[存档安全约定](../ross123b-central-dogma.md)。12323 首层已用专用 `CommandFloor` 接入离线切片，未调用 StructureLib 世界建造接口。下文的 `RossBlueprint` 是拟建的区块写入层，不是 StructureLib 的类。

## 1. 哪些步骤能自动完成

已有外部建筑原稿时，先看[传统 NBT 与字符蓝图选型](ross123b-nbt-structures.md)。其中包含 NERV 原稿实测、扩展 ID 与方块实体处理，以及第七研究所的区块切片先例。

| 任务 | 谁提供输入 | 自动化边界 |
|---|---|---|
| 从零设计建筑 | 开发者提供尺寸、造型规则、材料和锚点 | 脚本可直接生成字符阵列与压缩资源，不必进游戏。StructureLib 不会根据“造一座指挥所”自行设计造型。|
| 从实物提取 | 可选：制作者在测试世界搭样板，指定扫描范围和朝向 | 扫描器可输出字符阵列和映射草稿，需核对空气、方向及机器语义。这个流程不是玩家前置任务。|
| 新区块生成 | 区块生成器提供世界种子、区块坐标、模块位置 | 由拟建的切片写入层自动放置，不调用玩家建造接口。|
| 已加载世界中建造 | 模组代码指定 `World`、锚点、朝向、部件和触发物上下文 | `IStructureDefinition.build()` 可由代码调用，无必需的玩家参数；不代表能安全覆盖旧世界或自动补齐未加载区块。|
| 结构检查与投影 | 机器或交互入口 | `check()` 可自动调用；`hints()` 提供客户端提示，不是放置。|
| 生存修复 | 可选玩法，玩家触发并提供材料 | `survivalBuild()` 需要建造环境、物品来源和预算。标准触发器走玩家路径；自定义供料、权限、扣料和进度需要另行实现。|

## 2. NH 的蓝图到底是什么

StructureLib 的核心是**形状 + 元素规则 + 局部坐标变换**。它不是建筑文件格式，也不是世界生成事件。项目里的 `.shape.gz` 是我们自己的资源封装。

1. `StructureDefinition.builder()` 创建定义。`addShape(name, String[][])` 注册有名字的部件。直接传入时为 `[C 切片][B 行]`，字符串下标是 A 列；`shape[c][b].charAt(a)` 取得该格。`transpose` 改变排列，不是朝向旋转。
2. `addShape` 记录占用空间，把跳过的格子、换行、换层归并成移动步长。`addElement` 把符号绑定到 `IStructureElement`，可以是固定方块、可选外壳、仓口或自定义判定。构建器的 `build()` **只编译定义**，不放方块。
3. `getStructureFor(name)` 取出的是带移动指令的元素序列，不是原始三维数组。不要把数组下标当方块坐标，也不要从规则反推唯一方块。同一个仓口规则可能接受多种方块。
4. 执行时按局部坐标减锚点偏移，经 `ExtendedFacing.getWorldOffset` 转为世界偏移，再加世界锚点。`check`、`hints`、定义实例的 `build` 分别检查、提示、尝试放置。坐标旋转不等于楼梯、门或 GT 机柜的朝向数据已经转换。

### 最小例子：两片厚的门框

```json
[
  ["AAAAA", "AGGGA", "A---A", "A---A", "A---A"],
  [" AAA ", " ALA ", " --- ", " --- ", " --- "]
]
```

示例为宽 5、高 5、深 2 的静态模块，约定第一行为顶部。`A` 为装甲，`G` 为玻璃，`L` 为灯。锚点取第一片底行中央 `(a=2,b=4,c=0)`，门洞三格宽、三格高，地板由外层走廊提供。它不是有控制器的成型机器。

| 符号 | StructureLib 语义 | 拟建的世界生成约定 |
|---|---|---|
| 空格 | 跳过 | 保留已有地形或先前模块，不得裁掉行尾空格 |
| `-` | 空气规则 | 在模块有权写入的范围显式清空方块与元数据 |
| `+` | 任意非空气 | 不能推断应放什么；必须给出默认材料，否则拒绝编译 |
| `~` | 控制器位置标记，遍历时跳过 | 不自动放机器；静态模块单独提供锚点，机器按专用计划处理 |
| 其他字符 | 开发者绑定的元素 | 由调色板给出确定的方块和元数据；未知字符报错，避免使用库保留的 U+A000 至 U+FFFF |

## 3. 两种制图流程

**首选：完全离线。** 用脚本按尺寸生成门框、机械臂、座席或 MAGI 外壳，或者直接编辑小型 JSON 原稿。校验分层、锚点和字符后，以 UTF-8 JSON → GZIP 写成 `.shape.gz`，放入 `src/main/resources/assets/123technology/structures/ross123b/`（拟用目录）。形状只保存字符；调色板、锚点、朝向规则和特殊机位由配套定义提供。首批模块无需玩家搭建。

现有 [ShapeLoader](../../src/main/java/com/newmaa/othtech/utils/ShapeLoader.java) 要求资源路径以 `/assets/123technology/structures/` 开头、以 `.shape.gz` 结尾，解压上限 64 MiB。保留空行、行尾空格和不齐行，不自动转置。缓存解压结果，但每次调用复制数组，因此应在模块初始化时读取一次，不要每个区块重读。可参考 [BlackSun 的分件注册](../../src/main/java/com/newmaa/othtech/common/machine/machineclass/blacksun/BlackSunStructure.java)和[离线资源检查](../../src/regression/blacksun/verify_structures.py)。

**备选：扫描实物。** `StructureUtility.getPseudoJavaCode()` 在已加载测试区内按给定范围扫描，先收集方块及 `getDamageValue`、方块实体类型或分类，再输出映射草稿、偏移和 `String[][]` 伪代码。GT5U 的调试结构写入器 `MTEDebugStructureWriter` 另走 `DebugWriterHelper`，不要假定两种输出完全相同。

- StructureLib 扫描得到的空气是空格。若直接投到 12323 的实心岩层中，门洞可能仍是石头。只把明确属于室内净空的格子转换成 `-`；外围空格仍须跳过。
- 扫描结果不是可直接加载的 `.shape.gz`，也不是完整 NBT 快照。按注册名核对材料，单独处理方向、双格门、GT 子 ID 和机位。不要复制背包、所有者或运行状态。

## 4. 中央教条区如何落地

[地下生成器](../../src/main/java/com/newmaa/othtech/common/dimensions/ChunkProviderUnderground.java) 先填充 `Block[]` 和 `byte[]`，之后才创建 `Chunk`。StructureLib 标准建造路径使用 `world.blockExists`、元素 `placeBlock` 等，建造时可能忽略未加载位置。不要在 `generate()` 内对整厅调用 `build()`，也不要把一次返回当作整厅建成证明。

建议保留两条独立执行路径，共享原始蓝图：

```text
程序制图 / 实物扫描后校订 → 字符阵列 + 调色板 + 锚点
  ├─ 静态模块 → 预编译按列索引 → 当前区块交集 → 方块和元数据数组
  └─ 可交互设备 → StructureDefinition → 检查 / 投影 / 可选生存修复
```

1. 大厅挖空、主井、格纳槽、池壁和长廊用现有数学方法。蓝图只处理舰桥、控制台、三机外壳、装甲门等需要精细造型的部件。纯装饰件不必注册为 GT 机器。
2. 初始化时验证尺寸、锚点和方块映射。按变换后的包围盒与当前 16×16 区块求交，只写相交列；索引为 `((localX * 16 + localZ) * 256 + y)`，负坐标使用向下取整。不得主动加载邻区块或改写旧区块。
3. 按岩层 → 空腔与承重结构 → 模块 → 确定性损毁 → 安全步道和护栏 → 枢纽及共享通道的顺序合成。损毁由种子、模块实例和局部坐标决定，避让蓝台、双向路径和头部净空。枢纽西门由 `hub()` 明确开口，不靠模板强拆。
4. 三台 MAGI 共用一份机体，实例分别指定机号、表决状态和机柜位置。`gregtech:gt.blockmachines:15450` 按[机柜方案](ross123b-nerv-interior.md#cd01)另行初始化，不把 15450 写进区块的字节元数据。当前地下 `populate()` 为空；建立可靠的一次性初始化前只用静态占位，不自动补货。

## 5. 首批验证门槛

- 先用上面的非对称门框跨 X/Z 区块边界和负坐标测试四向旋转、镜像、跳过与挖空。检查正反区块生成顺序下方块及元数据一致，且其他区块未加载。
- 用一份 9×15×5 机体在 (X,Z)=(-240,96)、(-224,112)、(-208,96) 放置三次，核对朝北检修门和每台内部的唯一机位。删除玩家物品后重载不得补发。
- 实机验证在没有玩家建造操作的情况下，首次生成即可步行探索、返回、撤离。玩家修复若启用，另测权限、材料不足、区块未加载和中断恢复，不得影响常规通行。

## 6. 复核依据

本次 Gradle 本地解析：`compileClasspath` 为 `com.github.GTNewHorizons:StructureLib:1.4.46`，`runtimeClasspath` 为 `1.4.47`；不是对外部整合包版本的保证。两份源码包均可在 Gradle 缓存的相应版本下查阅。重点入口如下：

- `structure/StructureDefinition.java`：`Builder.addShape`、`addElement`、`build`。
- `structure/IStructureDefinition.java`、`StructureUtility.java`：`iterateV2`、`build`、`survivalBuild`、`getPseudoJavaCode`。
- `alignment/constructable/ConstructableUtility.java`：标准触发器、玩家物品来源与建造模式。

```powershell
.\gradlew.bat --offline dependencyInsight --dependency StructureLib --configuration compileClasspath
.\gradlew.bat --offline dependencyInsight --dependency StructureLib --configuration runtimeClasspath
```
