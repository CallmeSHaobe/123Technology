---
navigation:
  title: 3D structure preview
  parent: index.md
  position: 20
  icon: gregtech:gt.blockmachines:23625
---

# 3D structure preview

The controller sits below the central crystal. Replace the front casings marked in the [port layout](ports.md) with the corresponding ports.

<GameScene width="400" height="240" interactive={true} allowLayerSlider={true} showGrid={false}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:23625" />
</GameScene>

## Leave all eight centers empty

Each sphere center shares the horizontal position of its Cell Bus. Start at the bus and count up and back into the structure as shown below. Leave air at the center even when the column has no cell.

| Cabinet | Up | Back |
| --- | ---: | ---: |
| 01 / 08 | 25 | 44 |
| 02 / 07 | 20 | 39 |
| 03 / 06 | 19 | 34 |
| 04 / 05 | 31 | 29 |

The galaxy appears during a run. Change its style in **01 Control**.

[Materials](structure.md) · [Numbered front view](ports.md) · [Back to the cabinet](index.md)
