---
navigation:
  title: 仓室位置与 ME 接线
  parent: index.md
  position: 30
  icon: gregtech:gt.blockmachines:23627
item_ids:
  - gregtech:gt.blockmachines:23627
---

# 仓室位置与 ME 接线

![展柜正面八列编号和主控位置](../assets/images/microcosm_ports.png)

金色菱形是主控, 蓝框是各列仓室. 正对未镜像的展柜, 从左至右为 01-08. 所有仓口都与主控在同一前排.

## 从主控数格

下表高度以主控为 0. 每行从上往下读五个高度.

| 柜号 | 横向偏移 | 五个仓位的相对高度 |
| --- | --- | --- |
| 01 / 08 | 左 / 右 128 | +17, +15, +13, +11, +9 |
| 02 / 07 | 左 / 右 96 | +9, +7, +5, +3, +1 |
| 03 / 06 | 左 / 右 64 | +6, +4, +2, 0, -2 |
| 04 / 05 | 左 / 右 32 | +5, +3, +1, -1, -3 |

**相邻端口之间保留一格强化空间外壳**.

## 单列从上到下

下图截取单列正面宽 3 格、高 11 格的面板. 五个端口都在中间一列, 其余 28 格为强化空间外壳. 图中两个输出端以 ME 型号为例.

<GameScene width="360" height="210" interactive={true} showGrid={false}>
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="9" z="0" />
  <Block id="gregtech:gt.blockmachines:23626" x="1" y="9" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="9" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="7" z="0" />
  <Block id="gregtech:gt.blockmachines:23627" x="1" y="7" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="7" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="5" z="0" />
  <Block id="gregtech:gt.blockmachines:23627" x="1" y="5" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="5" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="3" z="0" />
  <Block id="gregtech:gt.blockmachines:2710" x="1" y="3" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="3" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="1" z="0" />
  <Block id="gregtech:gt.blockmachines:2713" x="1" y="1" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="1" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="0" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="0" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="0" z="0" />
</GameScene>

1. **微型宇宙收纳总线** 放一张[物品盘](cell.md). 八列都必须安装总线.
2. **宇宙衍变输入仓** (上) 优先抽取氢或浓缩原始恒星等离子.
3. **宇宙衍变输入仓** (下) 优先抽取氦. 任一仓供料不足时, 另一仓会尝试补足.
4. **物品输出总线** 接收本列物品.
5. **流体输出仓** 接收产物流体、失败副产物和取消集料时退回的原料.

## 接入 ME

每个工作列都要装齐两个专用输入仓, 普通输入仓和通用 ME 输入仓无法替代. 把 ME 线缆接在各仓正面, 每仓占 1 个频道, 可接同一网络, 无需设置过滤. 两个输出端均不能用虚空型.

打开 **03 仓室检查**, 核对上下输入仓的在线状态和两种输出端的安装状态. 点击对应行即可进入单柜控制.

[准备物品盘](cell.md) · [开始运行](operation.md) · [返回展柜](index.md)
