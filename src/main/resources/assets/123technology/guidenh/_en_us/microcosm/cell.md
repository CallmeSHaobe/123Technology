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

Each column uses a separate AE2 item storage cell. Supported capacities are 1k, 4k, 16k, 64k, 256k, 1024k, 4096k and 16384k. Allow space for optional items such as Astral Arrays.

## Required items per cell

| Item | Count | Stacks of 64 |
| --- | ---: | --- |
| Eye of Harmony controller | 1 | 1 item |
| Reinforced Spatial Structure Casing | 896 | 14 stacks |
| Reinforced Temporal Structure Casing | 534 | 8 stacks + 22 |
| Time Acceleration Field Generator | 168 | 2 stacks + 40 |
| Spacetime Compression Field Generator | 138 | 2 stacks + 10 |
| Stabilisation Field Generator | 48 | 48 items |
| Infinite Spacetime Energy Boundary Casing | 31 | 31 items |
| Dimension marker block | 1 | 1 item |

Each cell requires **1,816 Eye of Harmony components and 1 dimension marker block**. Each count must match the table exactly. Install the input and output ports on the cabinet front. They are not required in the cell.

## Recipe and field generators

Look up the Eye of Harmony recipe for the target planet in NEI. Use its dimension marker block and meet the minimum compression field tier.

All three generator types support tiers T1 through T9. All generators of the same type must share one tier. Different types may use different tiers.

- Higher time acceleration reduces both evolution time and success chance.
- Higher stability increases the success chance and EU returned, but reduces the yield of each successful parallel.

## Astral Arrays and parallels

Without Astral Arrays, the column consumes hydrogen and helium. Adding at least 1 array switches the input to Raw Star Matter (RSM). If RSM runs out, the column waits for more and does not switch back to hydrogen and helium.

The table lists selected array counts and their parallel limits. Each cell holds up to 8,637 Astral Arrays.

| Arrays per cell | Parallels | Fluid input |
| --- | ---: | --- |
| 0 | 1 | Hydrogen and helium |
| 1 | 8 | RSM |
| 2 | 32 | RSM |
| 26 | 1,024 | RSM |
| 43 to 72 | 2,048 | RSM |
| 73 | 4,096 | RSM |
| 8,637 (maximum) | 2,097,152 | RSM |

A cell needs only 43 arrays for 2,048 parallels. Increasing the count to 64 still gives 2,048 parallels. The next increase occurs at 73 arrays, which allow 4,096 parallels.

## Programmed Circuit

A cell accepts up to 1 Programmed Circuit set to 0 through 24. With no circuit or a setting of 0, overclocking defaults to off. After locking the cell, use the controller's virtual circuit to change the level.

## Checking cell contents

Select the column in **04 Details** and open **Packing list**. A positive deficit indicates missing items. A negative value indicates excess items. If the counts match but the cell is invalid, check for mixed tiers and unrelated items. A custom display name is the only additional NBT data allowed on items in the cell.

Right-clicking an unlocked Cell Bus with a screwdriver also displays the result in chat.

[Ports and wiring](ports.md) · [Starting a batch](operation.md) · [Back to the cabinet](index.md)
