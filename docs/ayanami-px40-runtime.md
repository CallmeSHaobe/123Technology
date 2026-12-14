# 绫波丽 PX40：游戏端替换与复验

这是对旧版眼睛方案和 PX33A 制作流程的增量说明。**客户端默认绘制 PX40 的脸、发型、眉眼与嘴**。不是把 Blender 工程放入资源目录，也不是要求玩家另装资源包。安装本次构建的普通重混淆 Mod JAR，替换原有同一 Mod 的 JAR，勿并装 `-dev` 或 `-sources`。这次只改了客户端显示和资源，不改服务器协议或世界存档。启动前关闭游戏；仅按 F3+T 不能把旧 Java 类换成新版本。

## 游戏实际绘制内容

| 部位 | 来源 | 三角面 |
| --- | --- | ---: |
| 原身体和颈部（14 组） | 既有 OBJ 与 AQ01，不含原后发 | 12,031 |
| 脸及高位头发 | AP40 刚性块 | 16,413 |
| 长发和下段发束 | AP40 混合块 | 5,629 |
| 眼白、红瞳、线条、口型 | AX01 | 2,524 |
| **合计（站姿）** | | **36,597** |

[共享渲染器](../src/main/java/com/newmaa/othtech/common/render/eva/RenderAyanamiModel.java) 负责 NPC、摆件和物品。原始 OBJ 仍在，身体骨骼、握点、手指、裙摆、鞋底与旧骨架、动作缓存继续配套。新版启用时不创建 `head`、`upper_eyelids`、`left_lashes`、`right_lashes`、`left_eye`、`right_eye` 和 `hair_back` 七组旧绘制缓冲，旧眨眼片也不绘制。若新版资源缺失或二进制加载失败，记录 `Cannot load Ayanami PX40` 并整套回退，避免两张脸叠画。原 OBJ 的 36,699 面是回退口径；36,247 面是 Blender 完整精简版口径，不能直接当作游戏里保留原动作身体后的面数。

[AyanamiPortrait](../src/main/java/com/newmaa/othtech/common/render/eva/AyanamiPortrait.java) 使用同一套头部矩阵，头发在 Y=1.45 到 1.64 之间平滑混合。Quiet 的 `hair_back` 仍参与原始坐标索引读取，但不提交旧后发三角形。从 F104 的躯干背板参考点恢复躯干变换，与原始头矩阵共同驱动新发束。既有 `AyanamiQuiet.bin.gz` 与 `Ayanami.rig.json` 均不需要重导。

[眼口采样](../src/main/java/com/newmaa/othtech/common/render/eva/AyanamiExpression.java) 使用实际的闭眼顶点目标替代缩放覆盖片。左右眼使用各自的游戏视线偏移，Quiet 则沿用动作内视线。聊天回复和环境气泡可见时从该条台词的起始 tick 采样 PX40 第 49–90 帧，首尾补静息帧，合计 44 tick。每约 12 个字符一段，气泡消失即停止。这是按文字长度控制的口型，不是逐字音素或语音同步；没有把整段 8 秒表演强制循环播放。游戏不复刻 Blender 的视角相关发缘着色，光照取决于客户端。

## 新增运行时资源

均在 `src/main/resources/assets/123technology/models/`，需四项同时分发。普通构建读取这些产物，无需安装 Blender。

- [AyanamiPortrait.bin.gz](../src/main/resources/assets/123technology/models/AyanamiPortrait.bin.gz) / [ayanamiPortrait.png](../src/main/resources/assets/123technology/models/ayanamiPortrait.png)：头部、四组发束的几何、分裂法线、带边界缓冲的发色图和肤色查找表。
- [AyanamiExpression.bin.gz](../src/main/resources/assets/123technology/models/AyanamiExpression.bin.gz) / [ayanamiExpression.png](../src/main/resources/assets/123technology/models/ayanamiExpression.png)：眼口绑定姿势、闭眼、形变增量及红瞳、眼线、口腔色板。

## 构建和验证

```powershell
.\gradlew.bat build
# 桌面显卡可选检查；会用 LWJGL 2 创建离屏上下文
.\gradlew.bat ayanamiRigCheck ayanamiVboCheck ayanamiPortraitGlCheck
```

`ayanamiRigCheck` 同时验证旧骨架和新资产、后发边界与 300 帧 Quiet、视线、闭眼、口型和多实体间复用。`ayanamiPortraitGlCheck` 直接读取客户端的两套网格和贴图，使用深度测试、背面剔除和实际 VBO 绘制，并检查睁眼红瞳、闭眼无红瞳、开口面积。输出 `build/reports/ayanami/PX40-game.png` 为无身体、无世界光照的离屏头部图，不是游戏截图。

需要更换美术源时，从项目根目录用本地作者工程重新核验。移除最后的 `-- --check` 才会写入新资产；不要单独替换原身体 OBJ 或改写旧 Quiet 顶点排序。

```powershell
$blender = 'C:/Program Files/Blender Foundation/Blender 5.3/blender.exe'
foreach ($part in 'portrait','expression') {
    & $blender -b --factory-startup --disable-autoexec 'generate/ayanami/Ayanami-PX40-Compact.blend' --python-exit-code 1 --python "scripts/export_ayanami_$part.py" -- --check
    if ($LASTEXITCODE) { throw "PX40 $part check failed" }
}
```

完整整合包内仍需检查：不同光照下的颈部衔接、远距离闪烁、多人同屏时只有发言者动嘴、正常走动和挥手的持物点、Quiet 转头及抱膝、倒地失焦、物品栏和摆件显示，以及资源重载后的材质和显存状态。
