---
navigation:
  title: Construction
  parent: index.md
  position: 10
  icon: gregtech:gt.blockmachines:23625
item_ids:
  - 123technology:miscCasings:1
---

# Construction

The cabinet is **297 blocks wide**, **69 blocks high** and **69 blocks deep**. Place the controller at the center of the front row on the sixth layer from the bottom. Allow 148 blocks on each side, 5 below, 63 above and 68 behind the controller.

![Cabinet frame and controller position](../assets/images/microcosm_frame.png)

## Frame materials

These counts cover the fixed structure only. The controller, ports, casings for unused port positions and components inside the cells are separate.

| Block | Count |
| --- | ---: |
| Reinforced Spatial Structure Casing | 83,980 |
| Reinforced Temporal Structure Casing | 50,497 |
| Block of White Dwarf Matter | 41,038 |
| Infinity Cooled Casing | 10,515 |
| Solar Core Crystal Light Guide | 163 |
| Microcosm Control Block | 98 |

<ItemImage id="123technology:miscCasings:1" scale="2" />

The control panel is 11 blocks wide and 9 high. Place the controller in row 5, column 6. Fill the other 98 positions with Microcosm Control Blocks.

## Controller and ports

<ItemImage id="gregtech:gt.blockmachines:23625" scale="2" />
<ItemImage id="gregtech:gt.blockmachines:23626" scale="2" />
<ItemImage id="gregtech:gt.blockmachines:23627" scale="2" />

| Front component | 1 active column | 8 active columns |
| --- | ---: | ---: |
| Cabinet controller | 1 | 1 |
| Microcosm Cell Bus | 8 | 8 |
| Cosmic Evolution Input Hatch | 2 | 16 |
| Item Output Bus | 1 | 8 |
| Fluid Output Hatch | 1 | 8 |
| Reinforced Spatial Structure Casings for unused ports | 28 | 0 |

**Every column requires a Cell Bus at the top.** The cell slot can remain empty. In each unused column, four Reinforced Spatial Structure Casings can fill the four port positions below the bus.

## Structure check

1. Load all chunks occupied by the cabinet, including both wings and the back row.
2. Use a Hologram Projector on the controller. Follow the projection and the [layer view](preview.md) to build the frame.
3. Install the buses and hatches according to the [port layout](ports.md). Leave air at all eight sphere centers.
4. Right-click the controller. If the structure is incomplete, open **03 Chambers**, correct the blocks at the reported coordinates and repeat the check.

Once the structure forms, the panel lists columns 01 through 04 on the left and 05 through 08 on the right, from top to bottom. Cyan indicates a running column. The bar shows batch progress, and the text below each number shows the current status. The panel remains active when galaxy rendering is off.

[Layer view](preview.md) · [Port installation](ports.md) · [Back to the cabinet](index.md)
