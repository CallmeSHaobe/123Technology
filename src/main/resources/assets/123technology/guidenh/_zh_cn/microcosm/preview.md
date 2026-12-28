---
navigation:
  title: 结构展示
  parent: index.md
  position: 20
  icon: gregtech:gt.blockmachines:23625
---

# 结构展示

主控在中央晶体正下方. 前排的可替换外壳按[仓室位置](ports.md)换成对应端口.

<GameScene width="400" height="240" interactive={true} allowLayerSlider={true} showGrid={false}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:23625" />
</GameScene>

## 八个球心留空

每个球心都在本列收纳总线的后上方. 从总线所在方块起算, 按表向上、向后数格, 无需左右移动. 即使本列没有装盘, 球心也必须是空气.

| 柜号 | 向上 | 向后 |
| --- | ---: | ---: |
| 01 / 08 | 25 | 44 |
| 02 / 07 | 20 | 39 |
| 03 / 06 | 19 | 34 |
| 04 / 05 | 31 | 29 |

星系在运行时出现, 可在主控的 **01 总控制室** 切换样式.

[建造材料](structure.md) · [正面编号图](ports.md) · [返回展柜](index.md)
