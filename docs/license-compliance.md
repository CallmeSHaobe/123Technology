# 123Technology 许可证、第三方来源与发版检查

**适用范围**：OTHT 源码仓库、正式 JAR、开发 JAR、源码 JAR 及单独发布的资源包。首次核查基线为 `bd_new` 的 `47c3104` 加本次工作区整改，对照版本为 `2.2.1.4`（`35ed6c9`）。本文记录工程核查结果，不替代许可证原文、权利人授权或法律意见。

**项目代码采用 [GNU GPL 第 3 版](../LICENSE)。** 这个声明不能代替第三方音乐、模型、贴图和译文的授权。包内 `NOTICE` 用于记录来源、署名和修改情况；写入声明不等于获得再分发许可。

## 1. 当前状态

| 项目 | 已完成 | 范围与限制 |
| --- | --- | --- |
| 许可证分发 | 正式包、开发包、源码包均应包含第 2 节所列文件，按第 5 节逐项比对内容并检查重复条目 | 验证的是本地构建，不能据此推断历史 Release 已更新 |
| 水稻 | [四个生长阶段](../src/main/resources/assets/123technology/textures/blocks/crops/rice)已重新绘制，保持原路径、16×16 尺寸和透明背景 | 旧版四张图与 GTNH HarvestCraft 1.3.15 的对应文件相同；与 Pam's HarvestCraft 1.7.10Lb 的可见像素一致。不要从旧包恢复 |
| 唱片音乐包 | 移除 `libs/123Technology_Musics.zip`，取消[自动上传任务](../.github/workflows/release-tags.yml) | 仅保留《攻击战》唱片，和太阳工厂共用主包的 `Enqing.ogg`，不再打包空占位文件。历史附件和 Git 历史未改写 |
| 主包音乐 | Ross 三维度用 [V4.1 双谱](music/music-api.md) 实时演奏，不分发主题曲录音 | 改用乐谱不等于获得分发授权，见第 4 节 |

## 2. 包内文件与维护入口

以下文件在 JAR 中统一位于 `META-INF/licenses/`。更新时修改对应源文件，不直接编辑构建产物。

| 包内文件 | 维护入口与用途 |
| --- | --- |
| `GPL-3.0.txt` | [根目录 LICENSE](../LICENSE)，构建时复制并改名，不另存第二份 GPL 文本 |
| `LGPL-3.0.txt` | [LGPLv3 全文](../src/main/resources/META-INF/licenses/LGPL-3.0.txt)，与 GPLv3 正文一起阅读 |
| `OTHT-NOTICE.txt` | [项目声明](../src/main/resources/META-INF/licenses/OTHT-NOTICE.txt)：适用范围、源代码和构建脚本获取方式、声明索引 |
| `GT5U-NOTICE.txt` | [GT5U 声明](../src/main/resources/META-INF/licenses/GT5U-NOTICE.txt)：GregTech、GT++、TecTech 的代码对应关系和修改记录 |
| `KubaTech-NOTICE.txt` | [KubaTech 声明](../src/main/resources/META-INF/licenses/KubaTech-NOTICE.txt)：原作者、原始许可、噬魂监狱和融合机器的修改记录 |
| `TST-NOTICE.txt` | [TST 声明](../src/main/resources/META-INF/licenses/TST-NOTICE.txt)：机器基类、深度精工装配线及无 TST 时的替代配方 |
| `JAADec-NOTICE.txt` | [JAADec 声明](../src/main/resources/META-INF/licenses/JAADec-NOTICE.txt)：解码器来源、版本、散列、打包范围与重定位路径 |
| `ASSETS-NOTICE.txt` | [素材声明](../src/main/resources/META-INF/licenses/ASSETS-NOTICE.txt)：模型作者、第三方贴图及音频来源，说明署名与授权的区别 |
| `NBS-NOTICE.txt` | [NBS 兼容性与音乐版权声明](../src/main/resources/META-INF/licenses/NBS-NOTICE.txt)：格式来源、OpenNBS 编辑器许可、玩家投稿与服务端下发完整乐谱的授权边界 |

[Gradle 构建脚本](../build.gradle.kts)的 `processResources` 将根目录 `LICENSE` 复制到目标目录，其他声明随主资源进入开发包和正式包。`sourcesJar` 从处理后的资源中纳入同一目录。新增声明时同时更新项目声明索引、本表和下方验收清单。

## 3. 上游代码与修改记录

### KubaTech

[OTHMobHandlerLoader.java](../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHMobHandlerLoader.java) 改编自 `kubatech/loaders/MobHandlerLoader.java`，不只是调用上游 API。原声明署名 `Copyright (C) 2022 - 2024 kuba6000`，许可证为 `LGPL-3.0-or-later`。

文件头中文释义：本库为自由软件，允许依照自由软件基金会发布的 GNU 宽通用公共许可证第 3 版或使用者选择的后续版本再分发和修改。发布者希望本库有用，但不提供任何担保，包括适销性或特定用途适用性的默示担保。接收者应同时收到许可证副本。中文释义只供阅读，以原文为准。

OTHT 保留原声明，另行记录 2025-03-02 的 Mega EEC 改造和 2026-12-15 的自定义实体注册、MobsInfo 事件处理修改。当前声明将修改版按 GPLv3 分发，不改变上游原始代码的许可。核对依据为 [LGPLv3 第 2 条](../src/main/resources/META-INF/licenses/LGPL-3.0.txt)和 [GPLv3 第 4 至 7 条](../LICENSE)。`spotless:off/on` 是格式化工具指令，不属于许可条件。

### 其他上游

| 上游与核查版本 | OTHT 位置 | 维护要点 |
| --- | --- | --- |
| GT5-Unofficial `5.09.54.265`，项目声明为 LGPLv3 或更高版本 | [NukeExplosion](../src/main/java/com/newmaa/othtech/common/entity/nukeclass/NukeExplosion.java)、[蒸汽机器基类](../src/main/java/com/newmaa/othtech/common/machine/machineclass/OTHSteamMultiBase.java)、[蜜蜂注册](../src/main/java/com/newmaa/othtech/common/beeyonds/OTHBeeyonds.java)、[量子计算机](../src/main/java/com/newmaa/othtech/common/machine/OTEComputer.java) | 核实具体文件及合并前子项目的声明。相似片段是溯源线索，不能单独证明复制方向或许可范围 |
| Twist Space Technology `0.8.0`，GPLv3 | [RecipesDeepSeiko](../src/main/java/com/newmaa/othtech/recipe/RecipesDeepSeiko.java)、[RecipesTSTPatch](../src/main/java/com/newmaa/othtech/recipe/RecipesTSTPatch.java)、[RecipesAxonium](../src/main/java/com/newmaa/othtech/recipe/RecipesAxonium.java) | 保留上游文件名、版本、修改日期及改动用途；配方来源另见 [TST 审计手册](tst-compatibility.md) |
| `de.sfuhrm:jaad:0.8.7`，上游 README 和 POM 标为 Public Domain | `radioAacJar` 仅打包并重定位 AAC 解码器 | 升级时复查新版本声明、制品 SHA-256 及实际包含的包，不将该结论套用到电台内容 |

## 4. 仍需核实的素材与分发渠道

以下是待核实事项，不是侵权认定。若已有单独授权，应记录权利人、素材版本、授权日期、允许的修改与分发渠道、期限及内部证据编号。不要把私人通信或联系方式直接发布到仓库。

| 对象 | 已知事实 | 下一步 |
| --- | --- | --- |
| [Ross 乐谱](../src/main/resources/assets/123technology/scores/ross) | `komm_susser_tod.nbs` 和配对 JSON 是完整十轨改编谱，包含原曲旋律 | 公开发布前分别核实音乐作品、改编及数字谱的分发授权。核对三种 JAR 各有一对谱，不含对照录音或音色采样 |
| [主包音频](../src/main/resources/assets/123technology/sounds) | `Enqing.ogg` 与旧唱片包 `record.PRK_A.ogg` 逐字节相同 | 分别核实音乐作品、改编和录音的使用范围。另查 `dongnan_kuxingshan.ogg`、`abstract_sanctum_run.ogg` 的来源 |
| [Angelica 贴图](../src/main/resources/assets/123technology/models/error_block_0.png) | 与 Angelica `2.2.43` 的 `assets/angelica/textures/blocks/error_block_0.png` 字节一致，供无人机与朗基努斯之枪使用 | 核实该贴图本身的许可，或独立重绘；不能仅依据代码许可证推断素材授权 |
| [角色、模型](../README.md#关于模型)及 NERV 图案 | 有团队建模署名；[总部代码](../src/main/java/com/newmaa/othtech/common/dimensions/structure/ross123b/NervHeadquarters.java)记载了 `nervvvv.schematic` 的图案来源 | 分开核实模型文件、建筑文件及原作角色和标志的使用范围。不要将一般同人作品指南视作游戏模组授权 |
| [谷歌生草语言包](../libs/123Technology-Google-Chaos-ResourcePack.zip) | 仍单独发布，包含多个第三方命名空间 | 逐项记录译文来源和许可，区分语言键与翻译正文 |
| [Chisel 二进制](../libs/chisel-2.17.27-GTNH.jar) | 仓库跟踪该 JAR；[Gradle 依赖](../dependencies.gradle)已另行声明 Chisel | 核实保留必要性、对应源码、贴图与再分发条件；仓库分发和主 JAR 打包分开检查 |
| 历史发行版 | `2.2.1.4` 附带独立音乐包，主 JAR 内也有 `Enqing.ogg`。当时未包含现在的完整声明目录 | 单独清点旧 Release 附件和源码快照。新工作流不会追溯删除旧附件或更新旧 JAR |

## 5. 发版检查

1. 对新增或升级的第三方文件，记录上游项目、版本或提交、原文件路径、权利人、许可证、修改者、修改日期和用途。保留已有版权和免责声明。
2. 对新增素材确认是否允许随源码仓库、二进制 JAR 和独立资源包分发。核对发布工作流，避免把仅供开发或个人使用的素材自动上传。
3. 在仓库根目录运行 `./gradlew.bat reobfJar sourcesJar`。从 `build/libs/` 选择**同一版本**的正式、`-dev` 和 `-sources` 三个 JAR，不要混用历史产物。
4. 用下面的 PowerShell 命令核对三份包。第 2 节所列文件在每份包中均应恰好出现一次，且与维护入口内容一致；不应包含旧音乐包。另检查 Release 附件列表，因为独立 ZIP 不属于 JAR 内容。
5. 用发布标签对应的源码归档验证源码、构建脚本及必要资源均可取得。`-sources.jar` 本身不等于可重建的完整项目。记录发布标签、提交及制品 SHA-256。

```powershell
# 例如正式包名为 OTHTechnology-2.3.0.jar 时，输入 OTHTechnology-2.3.0。
$base = Read-Host 'JAR basename without extension or classifier'
$prefix = 'META-INF/licenses/'
$files = @('GPL-3.0.txt', 'LGPL-3.0.txt', 'OTHT-NOTICE.txt', 'GT5U-NOTICE.txt',
           'KubaTech-NOTICE.txt', 'TST-NOTICE.txt', 'JAADec-NOTICE.txt', 'ASSETS-NOTICE.txt',
           'NBS-NOTICE.txt')
foreach ($suffix in '.jar', '-dev.jar', '-sources.jar') {
    $path = (Resolve-Path -LiteralPath "build/libs/$base$suffix" -ErrorAction Stop).Path
    $jar = [IO.Compression.ZipFile]::OpenRead($path)
    try {
        if ($jar.Entries.FullName -match '(^|/)123Technology_Musics\.zip$') { throw "Old music pack: $path" }
        foreach ($file in $files) {
            $entries = @($jar.Entries | Where-Object FullName -CEQ "$prefix$file")
            if ($entries.Count -ne 1) { throw "Missing or duplicate: $path / $file" }
            $source = if ($file -eq 'GPL-3.0.txt') { 'LICENSE' } else { "src/main/resources/$prefix$file" }
            $stream = $entries[0].Open()
            try { $hash = (Get-FileHash -InputStream $stream -Algorithm SHA256).Hash }
            finally { $stream.Dispose() }
            if ($hash -ne (Get-FileHash -LiteralPath $source -Algorithm SHA256 -ErrorAction Stop).Hash) {
                throw "Content mismatch: $path / $file"
            }
        }
    } finally { $jar.Dispose() }
    Get-FileHash -LiteralPath $path -Algorithm SHA256
}
```
