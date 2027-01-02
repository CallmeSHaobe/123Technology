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

Viewed from the front of the upright, unmirrored structure, columns run from 01 to 08 from left to right. The gold diamond marks the controller. Blue outlines mark the ports.

## Port coordinates

All ports share the controller's front plane. Heights are relative to the controller in blocks, positive above and negative below. For example, the Cell Bus for column 04 is 32 blocks to the left of the controller and 5 blocks above it.

| Column (left / right) | Horizontal distance | Port heights from top to bottom |
| --- | ---: | --- |
| 04 / 05 | 32 | +5, +3, +1, -1, -3 |
| 03 / 06 | 64 | +6, +4, +2, 0, -2 |
| 02 / 07 | 96 | +9, +7, +5, +3, +1 |
| 01 / 08 | 128 | +17, +15, +13, +11, +9 |

## Port order

Install the five components in each active column from top to bottom. Leave one Reinforced Spatial Structure Casing between adjacent ports.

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

1. The **Microcosm Cell Bus** holds one AE2 item storage cell. The controller provides access to this slot.
2. The upper **Cosmic Evolution Input Hatch** has priority for hydrogen or Raw Star Matter (RSM).
3. The lower **Cosmic Evolution Input Hatch** has priority for helium. Either hatch can supply any shortfall from the other.
4. The **Item Output Bus** receives the column's item products.
5. The **Fluid Output Hatch** receives fluid products, molten spacetime from failures and unused inputs when collection is canceled.

## ME network

Each active column requires two **Cosmic Evolution Input Hatches**. Standard input hatches and generic ME input hatches cannot replace them. Neither output accepts a void bus or hatch.

Connect ME cables to the front of the input hatches. Both hatches may share one network and require no filters. Each input hatch uses 1 channel, for a total of 16 input channels across eight active columns.

Open **03 Chambers** to check whether the input hatches are online and both outputs are installed. Select a row to open **02 Cabinet** for that column.

[Packing list](cell.md) · [Operation and troubleshooting](operation.md) · [Back to the cabinet](index.md)
