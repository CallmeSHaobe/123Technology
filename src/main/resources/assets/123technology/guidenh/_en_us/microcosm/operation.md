---
navigation:
  title: Operation and troubleshooting
  parent: index.md
  position: 50
  icon: gregtech:gt.blockmachines:23625
---

# Operation

With the same setup, the cabinet takes half the time and half the fluid input of an Eye of Harmony. It doubles all item and fluid outputs, including molten spacetime from failed parallels. Success chance, start cost and EU return stay the same. Batches take at least one tick. Fluid requirements round up to whole mB. Canceling collection returns only the amount drawn.

## Start the first batch

The controller owner or a teammate can operate the cabinet. Enable the controller and make sure the owner's wireless account can cover the full start cost.

1. Open **03 Chambers** and click the connected column to enter **02 Cabinet**.
2. Pick up the [packed cell](cell.md) from your inventory and click the upper-right slot. Check the planet, parallels, success chance and fluid requirements. Previewing a cell draws no fluids or EU.
3. Click **Lock cell**. Leave overclocking off for the first run. To speed it up, enable OC and select virtual circuit 1-24. Each level halves the duration down to one tick and multiplies the start cost by four.
4. Check the start cost and EU return, then click **Confirm start**. A locked cell waits for confirmation. Each column attempts to start once every 20 ticks. The account is charged only after all inputs have been collected.
5. When evolution ends, the account receives the EU return. The column delivers its products through its own outputs and automatically repeats once all products have cleared.

One MAX equals 2,147,483,647 EU. The rate shown in Control estimates gross output from running columns before subtracting inputs.

## Watch a galaxy evolve

In **01 Control**, switch from **Native** to **Cabinet** and enable FX. The switch and style apply to all eight columns without affecting production. To check for undelivered products, open **04 Details** and select **Pending**.

## Change cells or OC settings

In **02 Cabinet**, click **Request release**. Leave the controller running and the outputs clear. During collection, the column returns reserved fluids through its fluid output hatch. During evolution, it finishes the batch and delivers the remaining products before unlocking. It will not start another batch.

Click the unlocked slot with an empty cursor to retrieve the cell. To change OC, lock the cell again, choose the new level and confirm the start.

**Forcibly removing a locked Cell Bus destroys the cell and its contents.** Unlock the bus and retrieve the cell before dismantling.

## Troubleshooting

- **Missing ports** — Check all five positions in [03 Chambers](ports.md). Look for casings left in place of ports.
- **Awaiting ME** — Check H₂, He or RSM levels in 02 and verify the input channels. The column keeps any fluid already collected.
- **Low wireless EU** — Fund the controller owner's account for the full start cost. The return is credited later.
- **Output pending or Returning fluid** — Check Pending in 04. Make room in the affected output, including space for molten spacetime from failed parallels.
- **Check batch** — Record the cabinet and batch numbers, pause the controller and ask an administrator to check the account and ME records. Leave the cell and controller in place.

[Packing list](cell.md) · [Back to the cabinet](index.md)
