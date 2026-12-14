# 绫波丽：Ayanami 游戏版

本版取代 PX40 和旧 OBJ 运行时。NPC 使用 `RenderAyanamiModel`，摆件及其物品预览改用独立的 `AyanamiStatue`，无须安装 YSM 或 Blockbench 插件。

摆件直接读取 `src/main/resources/assets/123technology/models/Ayanami.bbmodel` 和内嵌的第二张 64×64 贴图。默认站立、双手背后、低头 12°，保留原脸部纹理与 0.4 单位的头发和袖口凸起。两臂各为一整块，袖口跟随肩部，不设肘关节。`bone2/skirt_block` 使用 `Asuka.obj` 中同名网格的 32 个四边面，统一旋正、等比缩放，保留内衬和裙边。材质取自 `asukaTexture.png`，UV 平移到摆件内嵌贴图的空白区。工程使用 Blockbench 自由格式以保留网格。白鞋只覆盖腿部最底一行像素及脚底。物品预览固定为沉思站姿，摆件的空手潜行右键动作以此为基准。离屏三视图见 `build/reports/ayanami/Ayanami-statue.png`。旧 PX40 文档仅用于历史工程。替换整合包里的旧 Mod JAR 后重启；不要同时加载两个版本。

- `src/main/resources/assets/123technology/models/Ayanami.bin.gz`：WF01，116 组、209 方块、2,508 三角形，方块本地旋转已烘焙，每组保留父索引、枢轴和静态角。`Ayanami.png` 与 `Ayanami.animation.json` 来自同一工程。
- `AyanamiModel` 将 Bedrock 位移和角度转回编辑器坐标，用父子变换合成一份顶点缓冲，按原站立身高缩放，按最低点贴地。物品预览复用静态缓冲，动画共用一份流式缓冲。资源重载会释放旧缓冲并重新读入模型。
- `AyanamiPose` 适配原有 14 个动作 ID。待机、行走、跑步、点头、挥手、眨眼来自原工程。NPC 随机眨眼统一控制眼睑和上眼线，避免和剪辑重复叠加。保留对话气泡和转头，不做口型。双眼优先跟随对话玩家，其次跟随服务器选中的附近可见玩家。视线在已动画化的头部坐标系内单独计算，移动红瞳、瞳孔和高光，不挪动眼白。端详、觉醒、观察方块、Quiet 和倒地时不抢占动作视线。手臂和腿只按整肢运动；抱膝改为坐地前伸双腿、俯身收臂，倒地和复起也采用整肢近似。旧服务器碰撞和存档规则未重写。

## 交接表现

在手持物品界面完成交接后，首次收到朗基努斯会触发 `AWAKENING`（84 刻）：短暂停顿、低头、双臂抬起、停留至第 47 刻台词、抬眼回正。已觉醒的同一 NPC 再次收到该物品，或收到普通物品时，播放 `EXAMINE_ITEM`（52 刻）：抬起、偏头、转动物品、回看、放下。两个动作的游戏端关键帧在 `AyanamiPose` 内，不是 Blockbench 六段基础循环的一部分。整肢结构不变，物品朝向通过挂点独立调整；更换手中物品时原端详提前结束。

`build/reports/ayanami/Ayanami-events.png` 第一排为左、右、上、下视线，第二排为觉醒第 12、33、47、62 刻，第三排为端详第 5、17、24、34 刻。离屏测试不加载 Minecraft 物品渲染器，只检查角色和挂点。

## 复验

普通构建只依赖已导出的三项资源。重导时使用 `generate/ayanami/123-Rei-Winefox/Rei-Winefox-Rigid.zip`，保持内含的工程、动画和贴图同步。下列第一行只核对，不写文件；去掉 `--check` 可重导。

```powershell
python -B scripts/export_winefox.py --check
.\gradlew.bat build ayanamiVboCheck ayanamiPortraitGlCheck
```

`build/reports/ayanami/Ayanami-game.png` 为客户端采样器和 OpenGL 的离屏图，不含游戏光照。第一排为睁眼、闭眼、挥手、步行，第二排为点头、坐姿、倒地、跑步。整合包实机还需确认光影、手持品角度、资源重载及低顶空间下的坐姿和复起。
