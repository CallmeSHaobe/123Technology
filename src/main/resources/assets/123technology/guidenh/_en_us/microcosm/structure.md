---
navigation:
  title: Construction
  parent: index.md
  position: 10
  icon: gregtech:gt.blockmachines:23625
item_ids:
  - 123technology:microcosmControl
---

# Construction

## Place the controller

![Angled view of the central crystal, wings and front ports](../assets/images/microcosm_frame.png)

The cabinet is **297 blocks wide, 69 high and 69 deep**. Face the front of the upright, unmirrored structure. Place the controller in the middle of the front row, five blocks above the base, on the sixth layer from the bottom.

Leave 148 blocks on either side of the controller, 5 below, 63 above and 68 behind.

## Gather the frame materials

| Block | Count |
| --- | ---: |
| Reinforced Spatial Structure Casing | 83,980 |
| Microcosm Control Block | 98 |
| Reinforced Temporal Structure Casing | 50,497 |
| Block of White Dwarf Matter | 41,038 |
| Infinity Cooled Casing | 10,515 |
| Solar Core Crystal Light Guide | 163 |

These counts cover the frame alone. Budget separately for the controller, ports, casings for unused ports and the contents of each cell.

<ItemImage id="gregtech:gt.blockmachines:23625" scale="2" />
<ItemImage id="gregtech:gt.blockmachines:23626" scale="2" />
<ItemImage id="gregtech:gt.blockmachines:23627" scale="2" />

| Front components | 1 active | 8 active |
| --- | ---: | ---: |
| Cabinet controller | 1 | 1 |
| Microcosm Cell Bus | 8 | 8 |
| Cosmic Evolution Input Hatch | 2 | 16 |
| Item Output Bus | 1 | 8 |
| Fluid Output Hatch | 1 | 8 |
| Extra spatial casings | 28 | 0 |

## Center panel

<ItemImage id="123technology:microcosmControl" scale="2" />

The panel is 11 blocks wide and 9 high. Place the controller at the center (row 5, column 6).

Read each side from top to bottom, 01-04 on the left and 05-08 on the right. Follow each line to its light on the dial. The top plaque displays the cabinet name. The bottom counter shows how many columns are running. Cyan indicates a running column. The bar shows batch progress. Read the status under each number for low power, missing supplies, pauses and pending outputs. Turning off rendering leaves the readings visible.

## Build and check

1. Use a Hologram Projector on the controller. Follow the projection or the [layer view](preview.md) to build the central frame and both wings. Leave air at all eight sphere centers. No renderer blocks are needed.
2. Fit a Cell Bus at the top of each [port column](ports.md). Its slot can stay empty. Fill each of the four lower positions in every unused column with a Reinforced Spatial Structure Casing.
3. Right-click the controller to check the structure. If the check fails, inspect the reported coordinates and the sphere centers, then request another check.

[3D preview](preview.md) · [Install ports](ports.md) · [Back to the cabinet](index.md)
