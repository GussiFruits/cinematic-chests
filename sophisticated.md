---
title: Sophisticated
nav_order: 5
---

# Sophisticated Storage and Backpacks

NeoForge and Forge only. Sophisticated isn't on Fabric.

## Upgrades

A Sophisticated block's upgrades hang on a rack in its scene:

| Block | Where the rack is |
|---|---|
| Chest | Inside the open lid |
| Barrel facing up | Behind its open top |
| Barrel facing sideways | Below the storage slots |
| Shulker box | Below the opening |

| Input | What it does |
|---|---|
| Click with an upgrade | Clip it in |
| Click an upgrade | Open it over the block; click again to close |
| Shift-click an upgrade | Take it out |
| Right-click an upgrade | Switch it on or off |

Switched-off upgrades sit in a red slot. Sophisticated's sort and sort-by buttons sit at the end of the rack.

An opened upgrade is laid out like its tab in the window:

| Upgrade | In the scene |
|---|---|
| Crafting | 3×3 grid and result; a row of results to pick from when several recipes match |
| Smelting, smoking, blasting | Input over fuel with the result beside them, and cooking and fuel bars |
| Auto-smelting and the other auto versions | Input filter, the furnace, then the fuel filter |
| Stonecutter | Input and result, and a row of shapes to pick from |
| Filters (pickup, filter, magnet, feeding, compacting, void, hopper and more) | Filter slots. Click with an item to set it (the item stays in hand); click with an empty hand to clear it. Tag lists can be edited in place. |
| Jukebox | Disc slots, with play, stop, skip, shuffle and repeat |
| Alchemy | Filter slots, each with when its potion is used |
| Tank | Input and Output slots, labelled, with the tank as a gauge |
| Battery | Its charge as a gauge |

Every button and slot goes through Sophisticated's own menu, so the window always shows the same settings.

## Backpacks

- **Placed backpacks** open from the top. The flap flips back first, with the straps and handle.
- **The backpack key** sets your worn backpack down in front of you (or a step below) and opens it the same way. When
  you're done, it goes back on.
- **A backpack in your hand** opens the same way when you use it in the air.
- **No room?** You're told so, and the bag stays on. In mid-air the bag stays shut. In water, on a ladder or riding, the
  key opens the normal window.

Turn the backpack key's scene off with `scenes.wornBackpacks` in the client config.
