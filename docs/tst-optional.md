# TST 可选依赖迁移方案

目标是同一个 OTH 发布包既能独立启动，也能在安装 TST 0.8.0 时保留现有功能。已实施 Gradle 开关、魔力与占位物互斥注册。现行规则和结构方块缺口见 [开发手册](tst-compatibility.md)。

## 当前开关

与 GTNL 一样保留 `compileOnly`，仅用 `withTst` 控制 `runtimeOnlyNonPublishable`。两者均不引入传递依赖。默认关闭，`-PwithTst=true` 恢复开发运行依赖。`-PwithTst=false` 不会删除已有模组，也不会修改完整客户端锁文件。

Forge 已改为 `before:TwistSpaceTechnology`，保留加载顺序但不强制安装。不要用原存档做缺模组测试。

## 实施与复核

1. 用启用 TST 的环境记录基线：导出深度精工普通和特殊配方、主配方、电路、太阳工厂、虚空枢纽配方及太阳矿石产物。按输入输出、数量、NBT、流体、电压、耗时、研究条件和注册次数逐项比较，不只比较配方总数。
2. `RecipesDeepSeiko` 的 36 处 TST 构造器调用已换为 OTH `RecipeBuilder`，电压常量改用 GT `TierEU`。复核普通装配线导入、特殊输出去重、超大堆叠及 NEI 显示。
3. 主配方、虚空枢纽、Aleph、深度精工和太阳工厂已按实际模组状态选择输入或跳过专属输出。四种结构补方与替换数量见开发手册。复核缺料处理，不删减输入、不改变零数量催化剂。
4. `AbstractSanctumContent` 已按模组状态互斥选择魔力；缺少所选流体时不跨分支回退。保留 `LateMixins` 条件加载，验证 `SolarDysonMixin`、`SolarOreProcessingMixin` 和 `TSTSolarOreCompat` 仅在有 TST 时加载。不要启用已注释的空间站注册。
5. 公共类不得在字段、方法签名、静态初始化及客户端资源路径中强制解析 TST 类型。仅 `SolarDysonMixin`、`SolarOreProcessingMixin` 和 `TSTSolarOreCompat` 保留编译期 TST 类型依赖。

## 验收与回退

- 两种开关分别检查 `compileClasspath`、`runtimeClasspath` 和发布元数据。无 TST 测试必须同时核对实际 mods 目录和加载日志，排除完整客户端锁文件或旧 jar 干扰。
- 有 TST：客户端、专用服务端启动并进入世界，核对基线配方，实际测试液态魔力消耗、太阳矿石处理及戴森球维度限制。用备份存档检查已有机器和物品注册 ID。
- 无 TST：新世界验证启动、NEI、普通深度精工配方、其他电路和太阳矿物功能。不得出现缺类、空配方、重复注册或缺料仍可运行。另测 GTNL 开关两种状态，确保互不影响。
- 任一基线出现差异，记录环境、缺项和具体配方，修复后重测。运行时可选不等于编译时无需 TST。
