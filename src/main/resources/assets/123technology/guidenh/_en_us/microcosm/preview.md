---
navigation:
  title: 3D structure preview
  parent: index.md
  position: 20
  icon: gregtech:gt.blockmachines:23625
---

# 3D structure preview

The controller sits directly below the central gold crystal. Drag the model to rotate it. The slider below the model selects individual layers.

<GameScene width="400" height="240" interactive={true} allowLayerSlider={true} showGrid={false}>
  <ImportStructureLib controller="gregtech:gt.blockmachines:23625" />
</GameScene>

## Sphere centers

**All eight sphere centers must contain air**, including those in unused columns. The client renders the galaxies without any additional blocks.

Offsets in the table start at each column's Cell Bus and use blocks as the unit. Back means into the structure from the front. Each center lines up horizontally with its bus.

| Column | Up | Back |
| --- | ---: | ---: |
| 01 / 08 | 25 | 44 |
| 02 / 07 | 20 | 39 |
| 03 / 06 | 19 | 34 |
| 04 / 05 | 31 | 29 |

[Frame materials](structure.md) · [Numbered front view](ports.md) · [Back to the cabinet](index.md)
