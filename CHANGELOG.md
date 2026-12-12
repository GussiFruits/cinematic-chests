# Changelog

Each release's notes are taken from its section here (`## <version>`) for the GitHub release and the CurseForge file.

## 0.1.5

- **Graveyard coffins and sarcophagi are built in.** Work them from either long side: the lid slides off and the items lie
  inside, laid out along both halves as in a double chest. Either end opens the whole coffin.

## 0.1.4

- **Search storage from its scene.** Press the search key (F by default) and type: what doesn't match dims, and a count shows
  how many slots match. Enter keeps the search while you work; Esc clears it.
  - With Quark installed, its own chest-search matching is used, so the scene finds what Quark's search box finds in the window.
  - `#gem` searches item tags and `$sharpness` tooltips, as in EMI. `@mod` finds one mod's items.
- **Quark:** its sorting works from the scenes when Inventory Sorter isn't installed, and its chests are detected.
- **Farmer's Delight cabinets are built in**, worked from their front.
- **Lootr** chests, barrels and shulker boxes are detected, and each player still gets their own loot.
- **Stacked storage:** storage worked from its front opens up to the top of a stack three blocks high, and a chest too high to
  look into is worked from its front instead. The camera stands back far enough to see the storage above and below (to move
  over to it), and rises to face storage above your head.
- **No more flicker when moving over** to the storage above or below: you're no longer made to take a tiny step first.
- The Sort and Search keys have their own *Cinematic Chests* section in Controls.

## 0.1.3

- **Sort storage from its scene.** Press the sort key (middle mouse by default) anywhere in a storage scene:
  - Sophisticated Storage is sorted its own way, in the order it's set to, leaving its "no sort" slots alone;
  - other storage is sorted by Inventory Sorter (cpw's), when that's installed.
- The sort key is Inventory Sorter's own *Sort* binding when it's installed, so rebinding it in Controls changes it in the
  scenes too. Without it, Cinematic Chests adds its own *Sort storage* binding (Controls, Inventory section).
- **Sophisticated Storage's sort buttons** now sit at the end of the upgrade row: sort now, and what to sort by (Name, Mod,
  Count or Tags; each click moves to the next).
- The hint line shows the sort key on storage that can be sorted.

## 0.1.2

- **Items with oversized models fit their slot.** Some mods' items (Macaw's Furniture, for one) have models much bigger than a
  block, and covered the slots around theirs. They're now shrunk to fit; every other item keeps its size.

## 0.1.1

- **First Forge 1.20.1 release.** It matches the NeoForge 1.21.1 version 0.1.1: chests, trapped chests, ender chests, barrels and
  shulker boxes open as Cinematic Interactions scenes; other mods' storage is detected or added in the startup config; and
  Sophisticated Storage's upgrades (rack, crafting, stonecutter, smelting and auto-smelting, filters with tags, jukebox,
  alchemy) work inside the scene.
- Storage with a block on top opens from its front, with the upgrade rack along the bottom and upgrade panels standing in front.
- Needs Forge 47.1 or newer and Cinematic Interactions 0.18.30 or newer (0.18.x) for Forge 1.20.1, on both client and server.

## 0.1.0

- (NeoForge 1.21.1 only) First release: chests, trapped chests, ender chests, barrels and shulker boxes open as Cinematic Interactions scenes.
- Modded storage is detected automatically, and more can be added in the startup config.
- Built-in Sophisticated Storage support: upgrade rack, crafting, stonecutter, smelting and auto-smelting, filters with tags,
  jukebox and alchemy, all inside the scene.
