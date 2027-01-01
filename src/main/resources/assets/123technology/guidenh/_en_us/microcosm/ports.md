---
navigation:
  title: Port locations and ME wiring
  parent: index.md
  position: 30
  icon: gregtech:gt.blockmachines:23627
item_ids:
  - gregtech:gt.blockmachines:23627
---

# Port locations and ME wiring

![Controller and eight numbered columns, seen from the front](../assets/images/microcosm_ports.png)

The gold diamond marks the controller. Each blue outline marks a column of ports. Facing the unmirrored front, read 01 through 08 from left to right. Every port sits in the same front plane as the controller.

## Count from the controller

Start at controller height (0). The heights in each row run from the top port to the bottom one.

| Cabinet | Left / right | Port heights |
| --- | --- | --- |
| 01 / 08 | 128 | +17, +15, +13, +11, +9 |
| 02 / 07 | 96 | +9, +7, +5, +3, +1 |
| 03 / 06 | 64 | +6, +4, +2, 0, -2 |
| 04 / 05 | 32 | +5, +3, +1, -1, -3 |

**Keep one Reinforced Spatial Structure Casing between adjacent ports.**

## One column, top to bottom

This 3 × 11 section of the front panel has five ports down the middle and 28 Reinforced Spatial Structure Casings around them. The example uses ME outputs.

<GameScene width="360" height="210" interactive={true} showGrid={false}>
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="10" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="9" z="0" />
  <Block id="gregtech:gt.blockmachines:23626" x="1" y="9" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="9" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="8" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="7" z="0" />
  <Block id="gregtech:gt.blockmachines:23627" x="1" y="7" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="7" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="6" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="5" z="0" />
  <Block id="gregtech:gt.blockmachines:23627" x="1" y="5" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="5" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="4" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="3" z="0" />
  <Block id="gregtech:gt.blockmachines:2710" x="1" y="3" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="3" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="2" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="1" z="0" />
  <Block id="gregtech:gt.blockmachines:2713" x="1" y="1" z="0" nbt='{mFacing:2s}' />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="1" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="0" y="0" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="1" y="0" z="0" />
  <Block id="tectech:gt.blockcasingsBA0:11" x="2" y="0" z="0" />
</GameScene>

1. **Microcosm Cell Bus** holds [one item storage cell](cell.md). All eight buses are required.
2. **Cosmic Evolution Input Hatch** (upper) has priority for hydrogen or Raw Star Matter.
3. **Cosmic Evolution Input Hatch** (lower) has priority for helium. Either hatch can make up a shortfall from the other.
4. **Item Output Bus** receives this column's items.
5. **Fluid Output Hatch** receives fluid products, failure byproducts and unused inputs when you cancel collection.

## Connect to ME

Fit both dedicated input hatches in every active column. Standard and generic ME input hatches cannot replace them. Connect an ME cable to each front face. Each hatch uses one channel. They can share a network and need no filters. Void buses and hatches are invalid outputs.

Open **03 Chambers** to check that both inputs are online and both outputs are fitted. Click a row to open the corresponding cabinet.

[Pack a cell](cell.md) · [Start a run](operation.md) · [Back to the cabinet](index.md)
