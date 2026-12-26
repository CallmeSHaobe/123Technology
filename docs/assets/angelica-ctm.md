# Angelica 连接材质（CTM）：实现与制图

适用范围：Minecraft 1.7.10，项目完整 GTNH 客户端中的 Angelica **2.2.43**。以下按同版本 `Angelica-2.2.43-sources.jar`、内置资源和客户端配置核对，未在游戏中实测示例。其他版本请重新核对对应源码。

**CTM 判断的是当前面周围的方块，不是同一个立方体的六张贴图。** 例如，正视一面玻璃墙时，CTM 能去掉相邻玻璃之间的框线，保留墙外沿和缺口。若要让单个维度方块的顶面海岸线接到侧面，仍需手工对齐六张原图；物品栏没有世界邻居可供查询。

## 先做一个最小样例

用普通立方体[锑石](../../src/main/java/com/newmaa/othtech/common/blocks/antimonia/BlockAntimonias.java)验证。它的[注册名](../../src/main/java/com/newmaa/othtech/common/blocks/antimonia/AntimoniaBlocks.java)是 `123technology:blockAntimonias`, 锑石的 meta 为 0，原贴图名是 `123technology:antimonia/blockAntistone`，两者不能混用。以下是测试方案，仓库没有因此启用锑石 CTM。

在测试资源包中建立以下目录。若随模组发布，则从 `src/main/resources/` 开始放置同一棵 `assets/` 目录。保留普通方块贴图，供未安装或关闭 Angelica CTM 的客户端使用。

```text
assets/123technology/mcpatcher/ctm/antimonia_stone/
    stone.properties
    0.png
    1.png
    2.png
    3.png
    4.png
```

```properties
matchBlocks=123technology:blockAntimonias:0
method=compact
tiles=0-4
faces=all
connect=block
```

第一次测试用相同的 16×16 底色、清晰的 1 像素边线，按下表绘制五张完整方形 PNG。确认连接方向后再换成岩石等实际纹理。`tiles=0-4` 表示同目录五张独立图，不是把五格拼成一张长图。

| 文件 | 画法 | 以左上象限为例，何时取该图的左上角 |
| --- | --- | --- |
| `0.png` | 四边都有框 | 左、上都不连，即使左上有方块也一样 |
| `1.png` | 只有底纹，无框 | 左、上、左上都连 |
| `2.png` | 只保留左、右两条竖边 | 只连上，不连左 |
| `3.png` | 只保留上、下两条横边 | 只连左，不连上 |
| `4.png` | 只画四个内凹角，不画整条边 | 左、上都连，但左上缺一格 |

注意区分**连接方向**与**保留的边线**：横排中间块连接左右，所以取 `3.png`，留下上下边。竖排中间块取 `2.png`。以 `CompactCtmQuadProcessor.getQuadrantSprite()` 的实际分支为准。五张图的底纹在中线处要能互接，否则混合象限时会出现十字缝。

## 渲染流程

1. **读规则。** `CTMUtils` 注册 `TexturePackChangeHandler`。`beforeChange()` 递归扫描各资源域下 `mcpatcher/ctm/` 和 `optifine/ctm/` 的 `.properties`，先按资源包优先级排序。`TileOverride.create()` 根据 `method` 创建规则，`TileLoader` 预载图片。`afterChange()` 注册图标并排序候选规则。不要把同一规则复制到两个扫描目录。
2. **找候选。** `mcpatcherforge.ctm.MixinRenderBlocks` 在方块渲染取图时调用 `CTMUtils.getBlockIcon()`。世界路径带 `IBlockAccess`、坐标和面号；仅有面号和 metadata 时走另一条路径。没有候选规则的普通方块继续使用原图。
3. **选规则。** `TileOverrideIterator` 先查原 `IIcon.getIconName()` 对应的贴图规则，再查方块规则。同一候选列表优先取较高的 `weight`。命中后可按新图标继续查贴图规则，跳过已用规则，受 `maxRecursion` 限制。`matchBlocks` 和 `matchTiles` 是两个候选入口，不是必须同时满足的条件。
4. **查邻居。** `BlockOrientation.getOffset()` 把面内方向转换成世界偏移，并考虑 UV 旋转。`TileOverride.getNeighborBits()` 对同一平面八个邻居调用 `shouldConnect()`。这里的“上”是贴图的上方，不总是世界的 `+Y`。
5. **出图。** 传统 `ctm` 直接返回整面图标；`compact` 在世界取图时先返回原图，把规则和渲染状态存入线程局部上下文。另一个 `rendering.MixinRenderBlocks` 在六个 `renderFace*` 入口取出并清空上下文，再交给 `CompactCtmQuadProcessor.processFace()`。缺少世界访问对象或已有 `overrideBlockTexture` 时不接管该面。

### 八邻域与 47 张图

`RenderBlockState` 的位编号如下。连接时置位，中心为当前方块，位图数字不是 PNG 编号。

```text
  7  6  5        左上   上   右上
  0  ·  4         左   本面   右
  1  2  3        左下   下   右下
```

传统算法是 `icons[neighborMap[mask]]`。每个对角只有在相邻的两条直边都连接时才影响内角，所以 256 种掩码可归并为 47 种图案。下表按 `tiles=0-46` 的顺序列出常用索引，**不是上面五张紧凑图的编号**。

| 邻居 | 掩码 | 传统图号 |
| --- | --- | --- |
| 孤立 / 只有左下 | `0x00` / `0x02` | 0 |
| 只有左 / 只有右 | `0x01` / `0x10` | 3 / 1 |
| 左右 / 上下 | `0x11` / `0x44` | 2 / 24 |
| 四条直边都连，四角全缺 | `0x55` | 46 |
| 八邻居全连 | `0xFF` | 26 |

### 方法选择

| `method` | 输入 | 实际行为 |
| --- | --- | --- |
| `compact` / `ctm_compact` | 恰好 5 张 | 默认孤立、全连时画整面；其他情况按四个象限取图，调整渲染边界和环境光遮蔽（AO）亮度，完成后恢复。可先检查特定图号的替换规则。 |
| `compact_expanded` | 写成 `tiles=0-4` | `CTMTextureGenerator` 在加载阶段按象限拼出 47 张，之后按传统 CTM 整面取图。多占图集空间，但不依赖运行时拆面。 |
| `ctm` | 至少 47 张，通常 `0-46` | 每种边角组合都可独立绘制，适合不能从五张图切拼的花纹。 |
| `horizontal` / `vertical` | 各 4 张 | 横排 `0/1/2/3` 分别为只连右、两侧、只连左、孤立；竖排分别为只连上、上下、只连下、孤立。 |
| `fixed` / `random` / `repeat` | 单图 / 多图 / `width × height` | 固定替换、随机变体、按坐标周期平铺，不等同于按邻居消边。 |

`compact_expanded` 的范围加载器检查起点为 0 且长度为 5，不要改写成五个单独的文件名。用相同尺寸、偶数边长的正方形图，便于精确切半。普通 `ctm` 和 `compact` 在仅有 metadata 的手持路径默认取首图，不能用 NEI 的物品图判断连接是否成功。

## 匹配与连接

`match*` 决定哪些面应用规则，`connect` 决定周围哪些方块算邻居。建议显式填写，尤其是同一方块包含多个 metadata 的情况。

| 配置 | Angelica 2.2.43 中的含义 |
| --- | --- |
| `matchBlocks`、`metadata` | 使用方块注册名，可用空格分隔多个目标；`metadata=0` 可限定变种。省略命名空间时按规则文件所在资源域解析。 |
| `matchTiles` | 按原图标名查候选。多个方块共用图标时可能一起命中。 |
| `faces=all` / `faces=sides` | 全部面 / 仅四个侧面。只想拼接墙面时用后者。 |
| `connect=block` | 普通方块要求同一个 Block 且邻居 metadata 在允许的位集中；有朝向变种或实现 `ICTMBlock` 的方块可能有特殊处理。 |
| `connect=tile` | 比较邻居对应面的原始 `IIcon` 对象是否相同，不比较 PNG 的像素或文件内容。 |
| `connect=material` | 比较 `blockMaterial`，可能让不同岩石互连。 |
| `connect=list` | 必须指定非空 `connectBlocks`，可配 `connectMetadata`。若两种方块都要消边，规则也要覆盖两种目标，不能只让一侧识别另一侧。 |
| `innerSeams=true` | 额外检查邻居对应面是否应渲染；该面被挡住时不连接。默认关闭。 |

## 验收与排错

1. 查看客户端 `config/mcpatcherforge.cfg` 的 `connected_textures`。本项目完整调试实例中 `enabled=true`、`standard=true`、`nonStandard=true`、`maxRecursion=4`、`glassPane=false`。玻璃板有独立处理，先用完整方块验证。修改模块开关后重启客户端。
2. 修改资源后按 `F3+T`，在日志搜索 `loading CTM overrides`、规则文件名及缺图错误。必要时提高该节 `logging` 详细程度。可对照 Angelica 内置的 `assets/minecraft/mcpatcher/ctm/glass/glass.properties` 和 `bookshelf/bookshelf.properties`。
3. 依次摆单块、横排、竖排、实心 3×3、去掉一个角的 3×3。中心应从无框变成只露一个内角。再测试只接触对角的两块，不能消掉直边。顶面、底面和四个侧面都要看。
4. 完全无变化时，先用 `method=fixed` 和 `tiles=0` 配一张醒目的测试图。若仍无变化，查资源域、注册名大小写、面过滤、资源包覆盖及取图入口。若固定替换有效而 `compact` 无效，检查是否走六个 `renderFace*`、是否有强制覆盖贴图，再对照 `compact_expanded`。
5. 自定义渲染器、TESR 或直接提交顶点的模型不一定经过上述入口。`compact_expanded` 只能绕过拆面，不能修复完全绕过 CTM 取图的渲染器。最后关闭资源包，确认普通贴图仍正常显示。

## 源码定位

在 [Angelica 上游仓库](https://github.com/GTNewHorizons/Angelica) 或 Gradle 缓存的 `com.github.GTNewHorizons/Angelica/2.2.43/*/Angelica-2.2.43-sources.jar` 中按以下路径查找。复核本项目时以版本匹配的源码包为准。

- `com/prupe/mcpatcher/ctm/`：`CTMUtils`、`TileOverride`、`TileOverrideImpl`、`TileOverrideIterator`、`RenderBlockState`、`BlockOrientation`、`CompactCtmQuadProcessor`、`CTMTextureGenerator`。
- `com/gtnewhorizons/angelica/mixins/early/`：`mcpatcherforge/ctm/MixinRenderBlocks.java` 负责取图，`rendering/MixinRenderBlocks.java` 负责紧凑模式拆面。两者同名，排查时注意包路径。
- `com/prupe/mcpatcher/mal/`：`resource/ResourceList.java`、`block/BlockAPI.java`、`tile/TileLoader.java` 分别负责资源枚举、方块名解析和图片加载。
- `jss/notfine/config/MCPatcherForgeConfig.java`：客户端配置定义。项目在 [dependencies.gradle](../../dependencies.gradle) 中将 Angelica 声明为开发依赖，资源包方案无需在业务代码里直接引用它。
