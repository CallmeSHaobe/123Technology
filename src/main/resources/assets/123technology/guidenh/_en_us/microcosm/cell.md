---
navigation:
  title: AE2 cell packing list
  parent: index.md
  position: 40
  icon: gregtech:gt.blockmachines:23626
item_ids:
  - gregtech:gt.blockmachines:23626
---

# AE2 cell packing list

<ItemImage id="gregtech:gt.blockmachines:23626" scale="3" />

Prepare one AE2 item storage cell per active column. Supported sizes are 1k, 4k, 16k, 64k, 256k, 1024k, 4096k and 16384k. Install buses and hatches on the [cabinet front](ports.md). Leave them out of the cell.

## Required in each cell

| Item | Count |
| --- | ---: |
| Eye of Harmony controller | 1 |
| Reinforced Spatial Structure Casing | 896 |
| Reinforced Temporal Structure Casing | 534 |
| Time Acceleration Field Generator | 168 |
| Spacetime Compression Field Generator | 138 |
| Stabilisation Field Generator | 48 |
| Infinite Spacetime Energy Boundary Casing | 31 |
| Dimension marker block | 1 |

Pack exactly **1,816 hardware items and one dimension marker block**. Look up the target Eye of Harmony recipe in NEI. Match its dimension marker block and meet its minimum compression field tier.

Each generator type must use a single tier (T1-T9). The three types can use different tiers. Higher acceleration cuts run time and success chance. Higher stability increases success chance and EU returned, but lowers yield.

## Optional items

- **Astral Arrays** can range from 0 to 8,637. Adding any switches the input to Raw Star Matter (RSM). If it runs out, the column waits for more RSM.
- **Programmed Circuit** is optional. Pack at most one, set to 0-24. Without a circuit, overclocking starts off. You can override the setting with a virtual circuit after locking the cell.

| Arrays | Parallels | Inputs |
| ---: | ---: | --- |
| 0 | 1 | Hydrogen and helium |
| 1 | 8 | RSM |
| 64 | 2,048 | RSM |

If the cell is invalid, open **04 Details** and select **Packing list**. Take the cell back to correct shortages, remove extras or fix mixed tiers. The only extra item data allowed is a custom display name. You can also right-click an unlocked bus with a screwdriver to see the errors.

[Insert the cell and start](operation.md) · [Back to the cabinet](index.md)
