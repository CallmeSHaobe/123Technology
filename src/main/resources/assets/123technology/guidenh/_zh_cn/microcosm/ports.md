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

![展柜正面柜号、主控与仓室位置](../assets/images/microcosm_ports.png)

正对直立、未镜像的展柜时, 柜号从左至右依次为 01 至 08. 图中金色菱形标示主控, 蓝框标示各列仓室.

## 仓位坐标

所有仓口均与主控位于同一前排. 以主控所在方块为原点, 高度向上为正, 向下为负, 单位为格. 例如, 04 号柜的收纳总线位于主控左侧 32 格、上方 5 格处.

| 柜号 (左 / 右) | 横向距离 | 五个仓位的相对高度 (自上而下) |
| --- | ---: | --- |
| 04 / 05 | 32 | +5, +3, +1, -1, -3 |
| 03 / 06 | 64 | +6, +4, +2, 0, -2 |
| 02 / 07 | 96 | +9, +7, +5, +3, +1 |
| 01 / 08 | 128 | +17, +15, +13, +11, +9 |

## 单列安装顺序

每列自上而下安装以下五个部件. 相邻仓口之间保留一块强化空间外壳.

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

1. **微型宇宙收纳总线** 容纳一张 AE2 物品盘, 可通过主控存取.
2. **宇宙衍变输入仓** (上) 优先抽取氢或浓缩原始恒星等离子 (RSM).
3. **宇宙衍变输入仓** (下) 优先抽取氦. 任一输入仓供料不足时, 另一仓会尝试补足.
4. **物品输出总线** 接收本列的物品产物.
5. **流体输出仓** 接收流体产物、失败时产生的熔融时空及取消集料时退回的原料.

## ME 网络

每列运行时须配备两个 **宇宙衍变输入仓**. 普通输入仓和通用 ME 输入仓无法替代. 物品输出总线和流体输出仓均不能使用虚空型.

ME 线缆接在输入仓正面. 两个输入仓可共用同一网络, 无需设置过滤. 每仓占用 1 个频道, 八列的输入仓共需 16 个频道.

在 **03 仓室检查** 查看各列输入仓的在线状态及输出端的安装状态. 点击对应行可进入 **02 单柜控制**.

[装箱清单](cell.md) · [运行与排错](operation.md) · [返回展柜](index.md)
