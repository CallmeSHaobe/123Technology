---
navigation:
  title: 结构展示
  parent: index.md
  position: 20
  icon: gregtech:gt.blockmachines:23625
---

# 结构展示

主控位于中央金色晶体正下方. 在 GuideNH 中可拖动模型调整视角, 使用下方滑条逐层查看结构.

<GameScene width="400" height="240" interactive={true} allowLayerSlider={true} showGrid={false}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:23625" />
</GameScene>

## 球心位置

**八个球心必须全部留空**, 包括未启用的列. 星系由客户端渲染, 无需放置渲染方块.

下表以各列的收纳总线为原点, 单位为格. 向后指从展柜正面向内部延伸的方向. 球心与对应总线的横向位置相同.

| 柜号 | 向上 | 向后 |
| --- | ---: | ---: |
| 01 / 08 | 25 | 44 |
| 02 / 07 | 20 | 39 |
| 03 / 06 | 19 | 34 |
| 04 / 05 | 31 | 29 |

[建造材料](structure.md) · [正面编号图](ports.md) · [返回展柜](index.md)
