---
title: Configuration
nav_order: 6
---

# Configuration

## Client: `config/cinematicchests-client.toml`

Each player's own choices.

| Setting | Default | What it does |
|---|---|---|
| `scenes.chests` | true | Chests and trapped chests, single and double |
| `scenes.enderChests` | true | Ender chests |
| `scenes.barrels` | true | Barrels facing up or sideways |
| `scenes.shulkerBoxes` | true | Shulker boxes facing up |
| `scenes.moddedContainers` | true | Storage from other mods |
| `scenes.wornBackpacks` | true | Sophisticated Backpacks: the backpack key, or a backpack used in hand, sets the bag down and opens it as a scene |
| `display.showCounts` | true | Stack sizes next to the items |
| `display.showGrid` | true | Faintly mark every slot, so empty ones can be found |

Turning a scene off gives that block its normal window back.

## Startup: `config/cinematicchests-startup.toml`

Which modded blocks open in scenes. Only the server's copy is used (in single player, yours), and players are sent its
list.

| Setting | Default | What it does |
|---|---|---|
| `modded.autoDetect` | true | Give a scene to modded blocks built on vanilla's chest, ender chest, barrel or shulker box |
| `modded.builtInSupport` | true | Use this mod's own container files for the mods it supports out of the box |
| `modded.extraContainers` | [] | More blocks, one line each: `"modid:block=shape"` |
| `modded.excluded` | [] | Blocks that keep their normal window, even if detected. Vanilla blocks too, such as `"minecraft:barrel"`. |

`*` matches any run of characters in a block id, so `"somemod:*_chest=chest"` adds a whole family.

### extraContainers lines

A quicker way to add a block than a [container file](toolkit/container-files), with fewer options.

```toml
extraContainers = ["somemod:*_crate=front", "othermod:big_chest=chest", "somemod:*_drawer=front_cw/2"]
```

- After `=` comes the [shape](toolkit/container-files#shapes). Leave it out for `front`.
- Add `_back`, `_cw` or `_ccw` to the shape when the block's model faces another way than its facing: the side opposite,
  or a quarter turn clockwise or counter-clockwise (seen from above).
- Add `/N` when the block's item then shows the wrong side in the scene: `N` quarter turns clockwise for the item.

A line here wins over a container file for the same block.
