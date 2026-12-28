---
title: Container files
parent: Toolkit
nav_order: 1
---

# Container files

A container file says which blocks open in a storage scene, and how. It goes in a data pack (or a mod's jar):

```
data/<namespace>/cinematicchests/containers/<name>.json
```

The server reads these files at startup and on `/reload`, and sends the result to every player, so a server's data pack
works for everyone on it. Players need Cinematic Chests itself, but not the data pack.

## Example

Every field at once:

```json
{
  "requires": "somemod",
  "blocks": ["somemod:*_crate"],
  "except": ["somemod:*_bed"],
  "shape": "front",
  "front": "facing",
  "item_turn": 0,
  "slots": "0-26",
  "tanks": ["left", "right"]
}
```

Only `blocks` and `shape` are required.

One file can hold several rules as a list:

```json
{
  "containers": [
    { "blocks": ["somemod:*_crate"], "shape": "front" },
    { "blocks": ["somemod:*_chest"], "shape": "chest" }
  ]
}
```

## Fields

| Field | Required | What it is |
|---|---|---|
| `requires` | no | A mod id, or a list of them. The rule only applies when all are installed, so the file is safe in any pack. |
| `blocks` | **yes** | Block ids, a string or a list. `*` matches any run of characters: `somemod:*` is every block of the mod. |
| `except` | no | Block ids to leave out of those `blocks` names, with `*` too: `"except": ["somemod:*_sleeping_bag"]`. |
| `shape` | **yes** | How the scene is laid out. See [Shapes](#shapes). |
| `front` | no | Which side of the block is its front, from its `facing`: `facing` (default), `back`, `cw` or `ccw`. See [Front](#front). |
| `item_turn` | no | Quarter turns clockwise for the block's item model in the scene, when it shows the wrong side. Defaults to match `front`. |
| `slots` | no | Which of the block's own slots the scene shows. Defaults to all. See [Slots](#slots). |
| `tanks` | no | Which sides of the block to read fluid tanks from. See [Tanks](#tanks). |

Vanilla (`minecraft:`) blocks can't be added. They have their own scenes already; to turn one off, use `excluded` in the
[startup config](../configuration#startup-cinematicchests-startuptoml).

## Shapes

| Shape | Layout |
|---|---|
| `chest` | Chest-shaped with a lid: you lean over it and the items lie inside |
| `ender_chest` | As `chest`, opened the way an ender chest is |
| `barrel` | Facing up, the items lie in its top; facing sideways, they sit on its front |
| `shulker` | A box whose lid lifts: the items sit in the opening |
| `front` | Anything else: the items sit upright on its front face |
| `top` | Worked from its front, with the items lying on its top, however tall the block is. Suits backpacks. |
| `coffin` | Two blocks long with a lid that slides off: worked from a long side, the items lie inside |

`shulker_box` is the same as `shulker`.

## Front

The front is the side you stand at. It's read from the block's `facing` property (north when it has none). Some mods'
models face another way than their `facing` says; turn the front to match:

| `front` | The front is |
|---|---|
| `facing` | the side `facing` names (default) |
| `back` | the opposite side |
| `cw` | a quarter turn clockwise, seen from above |
| `ccw` | a quarter turn counter-clockwise |

If the items then appear on the right side but the block's item in the scene shows its back or side, set `item_turn` (0
to 3) until it faces you.

## Slots

By default, the scene shows all of the block's own slots: every slot of its menu that isn't the player's inventory,
counted from 0 in the menu's order.

`slots` picks some of them, as a string or a list:

| Example | Shows |
|---|---|
| `"0-26"` | slots 0 to 26 |
| `"0-8,18"` | slots 0 to 8, and 18 |
| `"BackpackSlotItemHandler"` | the slots of that Java class (its simple or full name) |
| `"*StorageSlot"` | slots whose class name ends in `StorageSlot` |
| `["0-26", "*ToolSlot"]` | both |

A class name suits storage whose size changes, such as a backpack with tiers: it keeps the storage slots and leaves the
rest (upgrade or tool slots) to the normal window. A slot also matches by the names of the classes it extends.

To find slot numbers and classes, `/cinematicchests inspect` the block, or open it with sneak + right-click and look at
its window.

## Tanks

Fluid tanks show as gauges beside the slots, and can be filled and emptied with a bucket.

| `tanks` | Reads tanks from |
|---|---|
| left out | the block as a whole (the default) |
| `["left", "right"]` | those sides, as seen standing at the front |
| `[]` | nowhere: no gauges |

The sides are `front`, `back`, `left`, `right`, `top` and `bottom`. Name sides when a block has a tank on each side and
reading it as a whole only finds one. A block with a Sophisticated upgrade rack shows its tanks on the rack instead.

## When rules overlap

- A rule from a later file replaces an earlier one for the same block.
- A line in `extraContainers` (startup config) wins over every file.
- A block in `excluded` always keeps its normal window.

## Errors

A rule that can't be read is skipped, and the log says which file and why:

```
[Cinematic Chests] mypack:somemod: "shape" must be one of chest, ender_chest, barrel, shulker, front, top, coffin
```

A rule that matches no block is only noted in the debug log, so a file for a mod that isn't installed stays quiet.

## Examples from Cinematic Chests

```json
{
  "requires": "farmersdelight",
  "blocks": ["farmersdelight:*_cabinet"],
  "shape": "front"
}
```

```json
{
  "requires": "graveyard",
  "blocks": ["graveyard:*_coffin", "graveyard:sarcophagus"],
  "shape": "coffin"
}
```

From [Unpacked](../unpacked), for Traveler's Backpack:

```json
{
  "requires": "travelersbackpack",
  "blocks": ["travelersbackpack:*"],
  "except": ["travelersbackpack:*_sleeping_bag"],
  "shape": "top",
  "slots": "BackpackSlotItemHandler",
  "tanks": ["left", "right"]
}
```
