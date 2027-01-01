---
navigation:
  title: Operation and troubleshooting
  parent: index.md
  position: 50
  icon: gregtech:gt.blockmachines:23625
---

# Operation and troubleshooting

## Requirements

The controller owner and their teammates can operate the cabinet. Keep the controller enabled during operation. Each column draws the full start cost from the controller owner's wireless account and returns EU to the same account when evolution ends. The account must cover the entire start cost in advance. The display uses **1 MAX = 2,147,483,647 EU**.

## Starting a batch

1. Select a connected column in **01 Control** or **03 Chambers** to open **02 Cabinet**.
2. Pick up the packed cell from the inventory and click the upper-right slot. The preview shows the target planet, parallels, success chance and fluid requirements per batch. It consumes no fluids or EU.
3. Click **Lock cell** and select the overclock level. The column waits for confirmation.
4. Click **Confirm start** in the same position. The column collects the required fluids, then deducts the start cost and begins evolution.

The column delivers its products through its own Item Output Bus and Fluid Output Hatch. Once all products have cleared, it automatically starts the next batch.

## Overclocking and start interval

Overclock levels range from 1 to 24. Each additional level halves the evolution time and multiplies the start cost by 4. Evolution takes at least 1 tick.

**Each column can start at most one batch every 20 ticks.** Reducing the duration from 20 ticks to 10 ticks leaves a wait of 10 ticks before the next start, even if all products clear immediately. In this case, overclocking further increases the start cost without shortening the interval between starts.

The estimated output rate in **01 Control** includes only running columns and does not subtract fluid inputs.

## Changing cells or overclock levels

Select **Request release** in **02 Cabinet**. Keep the controller enabled and the outputs clear.

- During collection, the column returns any fluids already drawn through its Fluid Output Hatch.
- During evolution, the column completes the batch, returns EU and delivers all remaining products before unlocking. It will not start another batch.

Once the cell unlocks, click the slot with an empty cursor to retrieve it. To change only the overclock level, leave the cell in place, lock it again, select the new level and confirm the start.

**Unlock and retrieve all cells before dismantling the cabinet. Forcibly removing a locked Cell Bus destroys the cell and its contents.**

## Troubleshooting

If a column stops after a batch, select it in **04 Details** and open **Pending**. The fluid output must also accept molten spacetime from failed parallels. Any undelivered product prevents the next batch from starting.

| Status | Action |
| --- | --- |
| Waiting for chunks | Load all chunks occupied by the cabinet, including unused columns. |
| Missing ports | Check **03 Chambers** for missing components. Replace the casing in each marked position with the required bus or hatch. |
| Invalid cell | Open **Packing list** in **04 Details**. Check item counts, generator tiers and item data. |
| Awaiting start | Click **Confirm start** in **02 Cabinet**. |
| Awaiting ME | Check the H₂, He or RSM shortfall in **02 Cabinet**, then check the input channels and ME inventory. The column retains collected fluids. |
| Low wireless EU | Fund the controller owner's wireless account for the full start cost. The EU return is available only after evolution ends. |
| Output pending / Returning fluid | Open **Pending** and check output capacity and filters. Returned inputs leave through this column's Fluid Output Hatch. |
| Check batch | Stop the controller and leave it and the original cell in place. Record the column and batch numbers for an administrator to check against the wireless account and ME records. |

## Galaxy display

Enable FX in **01 Control** and switch the style from **Native** to **Cabinet**. A galaxy appears in each running column. Both settings apply to all eight columns and have no effect on production.

[Packing list](cell.md) · [Ports and wiring](ports.md) · [Back to the cabinet](index.md)
