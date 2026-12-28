# Cinematic Chests

Open your storage the cinematic way. An add-on for **Cinematic Interactions** that turns chests, barrels, shulker boxes and backpacks into first-person scenes, so moving from a furnace to a chest to a crafting table never breaks the flow.

**Beta.** Requires Cinematic Interactions 0.18.x, on **NeoForge 1.21.1**, **Forge 1.20.1** or **Fabric 1.21.1, 1.21.11 and 26.1.1 to 26.3**, installed on both client and server.

## How it works

Right-click a chest and you step up to it, the lid swings open, and your items lie inside, arranged just like the chest's window. Click to take or place, right-click to split, shift-click to move a stack, Q to drop. Stack sizes show on every slot.

- **Search (F):** type, and everything that doesn't match dims, with a count of what's found. Enter keeps the search while you work; Esc clears it. `#gem` searches tags, `$sharpness` tooltips, `@mod` one mod's items.
- **Sort (middle mouse):** sorts the storage you're looking into.
- **Move over:** point at the storage beside, above or below and right-click to step over to it, without leaving the scene.
- **Big storage:** anything bigger than the chest it looks like is shown a chest at a time. Turn pages with the arrows, the scroll wheel or Page Up/Down.
- **Tanks:** a block's fluid tanks stand as gauges beside its slots, showing the fluid and how full they are. Click one with a bucket to pour it in, or with an empty bucket to fill it.

Both keys can be changed in Controls, under *Cinematic Chests*.

Want the classic window? Sneak + right-click with an empty hand.

## Supported storage

- **Chests and trapped chests**, single and double: each half holds its own slots.
- **Ender chests**
- **Barrels** facing up (items in the open top) or sideways (items on the open front).
- **Shulker boxes** facing up: the items sit in the opening as the lid lifts.
- **Stacked storage:** a chest with something on top, or one above your head, opens from its front. Storage stacked three blocks high can be reached all the way to the top.

A barrel facing down, or a shulker box facing sideways or down, opens its normal window.

## Modded storage

<details>
<summary>Show</summary>

- **Detected automatically:** storage from other mods that builds on vanilla chests, barrels or shulker boxes, such as **Woodworks**' wooden chests, **Quark**'s variant chests and **Lootr**'s loot chests (everyone still gets their own loot).
- **Built in:** **Sophisticated Storage** (every chest, barrel and shulker box tier, including big windows like the netherite chest), **Sophisticated Backpacks**, **Farmer's Delight** cabinets, **Macaw's Furniture** drawers, wardrobes, bookshelves, cupboards, counters and kitchen cabinets, **Mebahel's Draugr** chests, and **The Graveyard**'s coffins and sarcophagi (worked from a long side, the lid slides off).
- **Sophisticated Backpacks:** a placed backpack flips its flap open before the items come out. The backpack key sets your worn backpack down in front of you and opens it the same way, then puts it back on when you're done. A backpack in your hand opens too.
- **Ships (Create: Aeronautics, through Sable):** chests and barrels on a ship open from the top, the same as on the ground. Scenes on ships also need the **Cinematic Sable** add-on.
- **More backpacks:** the **Cinematic Chests: Unpacked** add-on adds **Traveler's Backpack**, with its two tanks as gauges.

</details>

## Add support for any mod

<details>
<summary>Show</summary>

Cinematic Chests is also a toolkit. Support for a mod is a small data file, so you can add it yourself in a data pack, a resource pack or your own add-on, without waiting for an update.

- **Container files** (`data/<namespace>/cinematicchests/containers/*.json`) say which blocks open in scenes and how: chest, barrel, shulker, front, top or coffin, and which side is the front. They can leave blocks out, show only some of a block's slots, and pick which sides its tanks are read from. A server's data pack works for every player on it.
- **Lid files** (`assets/<namespace>/cinematicchests/lids/*.json`) make part of a block's model swing open before the items come out, like a backpack's flap.
- **`/cinematicchests inspect`** tells you what the block you're looking at is to this mod: its id and state, and the container rule and lid it got. **`/cinematicchests holdopen`** holds a lid open so you can look at it from every side.

A whole container file can be this short:

```json
{
  "requires": "somemod",
  "blocks": ["somemod:*_crate"],
  "shape": "front"
}
```

The old `extraContainers` line in the startup config still works too.

</details>

## Sorting and search with other mods

<details>
<summary>Show</summary>

- **Inventory Sorter:** its *Sort* key sorts in the scenes too, so you rebind it in one place.
- **Quark:** sorts the storage when Inventory Sorter isn't installed, and the search matches the way Quark's chest search does.
- **Inventory Profiles Next:** sorts the storage when neither of those is installed. On Fabric, it's the way to sort from the scenes.
- **Sophisticated Storage:** sorted its own way, with its sort and sort-by buttons on the upgrade rack.

</details>

## Sophisticated Storage upgrades

<details>
<summary>Show</summary>

Upgrades hang on a rack inside the lid. Clip them in, switch them on or off, and click one to open it right in the scene:

- **Crafting:** a 3×3 grid with its result, and a pick of results when several recipes match.
- **Smelting, smoking and blasting:** a furnace layout with cooking and fuel bars. The auto versions show their input and fuel filters too.
- **Stonecutter:** pick the shape to cut from a row of results.
- **Filters:** allow or block, match by item, mod or tag, durability and components. Edit tag lists in place.
- **Jukebox:** play, stop, skip, shuffle and repeat.
- **Alchemy:** set when each potion is used.
- **Tank:** its Input and Output slots, labelled, with the tank shown as a gauge.
- **Battery:** its charge shown as a gauge.

</details>

## Multiplayer

Works on dedicated servers and Open to LAN. Other players see the lid open, and items stay in sync with anyone using the normal window.

## Configuration

<details>
<summary>Show</summary>

- `cinematicchests-client.toml`: turn scenes on or off for each kind of storage, and show or hide stack sizes and slot markers.
- `cinematicchests-startup.toml`: modded storage (auto-detection, built-in support, extra blocks, exclusions). Keep it the same on the server and every client.

</details>

## Requirements

- One of:
  - Minecraft 1.21.1 with NeoForge 21.1.200 or newer
  - Minecraft 1.20.1 with Forge 47.1 or newer
  - Minecraft 1.21.1, 1.21.11, 26.1.1, 26.1.2, 26.2 or 26.3 with Fabric, plus Fabric API and Forge Config API Port
- Cinematic Interactions 0.18.x (required)
- Optional: Sophisticated Storage, Sophisticated Backpacks, Inventory Sorter, Quark, Inventory Profiles Next, Lootr, Farmer's Delight, Macaw's Furniture, The Graveyard, Mebahel's Draugr, Woodworks, Sable (with Cinematic Sable). Each is supported only when installed, and none is needed. A mod is supported on every version and loader it's released for. Sophisticated Storage, Sophisticated Backpacks, Inventory Sorter and Quark have no Fabric versions. On Fabric, Farmer's Delight Refabricated works the same as Farmer's Delight.

## Credits

Made by GussiFruits. Cinematic Interactions is by Southware. This is an unofficial add-on, not affiliated with Southware or with the authors of the mods it supports.
