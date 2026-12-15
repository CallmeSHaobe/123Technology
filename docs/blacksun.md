# 黑日系列代码索引

以下路径相对于 `src/main/java/com/newmaa/othtech`。四台控制器在 `machine/`：`OTEStellarSiphon`、`OTEAntimatterBreeder`、`OTELagrangeAnnihilator`、`OTEVacuumPolarizer`。找具体机器的生产规则，先看对应控制器的 `runCycle` 实现。

## 共用内容：`common/`

| 类 | 职责 |
| --- | --- |
| `item/itemMisc/ItemBlackSunComponent` | 组件注册、meta 和物品形态映射，也负责注册系列流体。 |
| `blocks/fluids/BlackSunFluids` | 查询流体，按维度和档位计算虹吸来源及流量，不负责注册。 |
| `item/itemsHelper/BlackSunTooltips` | 为组件及关联的 GT 物品补充提示。 |
| `world/BlackSunProgress` | 按 GT 无线团队保存跨维度生产解锁记录，供生产钩子写入、控制台读取。 |

## 机器逻辑：`machine/machineclass/blacksun/`

| 类 | 职责 |
| --- | --- |
| `BlackSunBlueprintHost` | 控制器向结构预览提供蓝图升级信息和预览槽物品的接口。 |
| `BlackSunStructure` | 读取形状资源，定义结构分片、核心及档位。 |
| `BlackSunFrame` | 执行成形检查和建造，维护实例档位及核心状态。 |
| `BlackSunPresentation` | 生成机器说明，注册正面贴图。 |
| `BlackSunRuntime` | 调度 tick、加工周期、存读档、特效同步及界面入口。 |
| `BlackSunProcess` | 四种加工流程的共用基类，保存设置、批次及请求与交付数量。 |
| `BlackSunMath` | 产量、能耗、衰变和容量分配等独立计算。 |
| `BlackSunIO` | 操作仓室、ME 和无线电网，处理预扣、结算及积压。 |
| `BlackSunOutputPlan` | 预检并分配输出空间，避免多种流体重复占用同一容量。 |
| `BlackSunConsole` | 生成界面快照，校验并应用操作请求。界面只拿快照，不直接写加工字段。 |
| `BlackSunReadout` | 生成机器信息和 WAILA 使用的运行数据与文本。 |

## 操作界面：`machine/gui/blacksun/`

| 类 | 职责 |
| --- | --- |
| `BlackSunGui` | 组装 ModularUI 窗口、输入框和状态同步通道。 |
| `BlackSunBoard` | 管理页面、输入、点击、编辑与指令发送。 |
| `BlackSunDisplay` | 将快照绘制成界面，格式化物料、单位和数值。 |

## 配方与外部入口

`recipe/blacksun/BlackSunPreview` 只注册 NEI 示例，不参与实际扣料。系列合成配方看 `recipe/blacksun/RecipesBlackSun`。世界内特效在 `client/effects/`，外部模组接入在 `mixin/BlackSun*Mixin`。公式和动画回归任务为 `gradlew.bat blackSunCheck`。
