# Cinematic Chests

Open your storage the cinematic way. An add-on for **Cinematic Interactions** that turns chests, barrels and shulker boxes into first-person scenes, so moving from a furnace to a chest to a crafting table never breaks the flow.

**Beta.** Requires Cinematic Interactions 0.18.x, on **NeoForge 1.21.1**, **Fabric 1.21.1** or **Forge 1.20.1**, installed on both client and server.

## How it works

Right-click a chest and you step up to it, the lid swings open, and your items lie inside, arranged just like the chest's window. Click to take or place, right-click to split, shift-click to move a stack, Q to drop. Stack sizes show on every slot.

- **Search (F):** type, and everything that doesn't match dims, with a count of what's found. Enter keeps the search while you work; Esc clears it. `#gem` searches tags, `$sharpness` tooltips, `@mod` one mod's items.
- **Sort (middle mouse):** sorts the storage you're looking into.
- **Move over:** point at the storage beside, above or below and right-click to step over to it, without leaving the scene.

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
- **Built in:** **Sophisticated Storage** (every chest, barrel and shulker box tier, including big windows like the netherite chest) **Farmer's Delight** cabinets, and **The Graveyard**'s coffins and sarcophagi (worked from a long side, the lid slides off).
- **Add your own:** list any container in the startup config, wildcards included (`somemod:*_crate=front`).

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
- **Tank and battery:** a live level bar.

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

- Minecraft 1.21.1 with NeoForge 21.1.200 or newer, Minecraft 1.21.1 with Fabric (plus Fabric API and Forge Config API Port), or Minecraft 1.20.1 with Forge 47.1 or newer
- Cinematic Interactions 0.18.x (required)
- Optional: Sophisticated Storage, Inventory Sorter, Quark, Inventory Profiles Next, Lootr, Farmer's Delight, The Graveyard, Woodworks. Each is supported only when installed, and none is needed. Sophisticated Storage, Inventory Sorter and Quark have no Fabric versions; on Fabric, Farmer's Delight Refabricated works the same as Farmer's Delight.

## Credits

Made by GussiFruits. Cinematic Interactions is by Southware. This is an unofficial add-on, not affiliated with Southware or with the authors of the mods it supports.
