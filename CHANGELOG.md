# Changelog

Each release's notes are taken from its section here (`## <version>`) for the GitHub release and the CurseForge file.

## 0.4.0

Cinematic Chests is now a toolkit: other mods' storage is described in data files, so anyone can add support for a mod in
a data pack, a resource pack or their own add-on, without waiting for an update here.

- **Container files.** `data/<namespace>/cinematicchests/containers/*.json` say which blocks open in scenes and how
  (chest, barrel, shulker, front, top or coffin; which side is the front). The server reads them at startup and on
  `/reload` and sends the list to players, so a server's data pack works for everyone on it. The mods this add-on already
  supported (Sophisticated Storage and Backpacks, Farmer's Delight, Macaw's Furniture, The Graveyard, Mebahel's Draugr) are
  now files of its own, and the `extraContainers` config still works on top.
- **Picking blocks and slots.** A container file can leave blocks out of a pattern with `except`
  (`"blocks": ["somemod:*"], "except": ["somemod:*_sleeping_bag"]`), and show only some of a block's slots with `slots`:
  numbers and ranges (`"0-26"`), or the kind of slot by its class name (`"BackpackSlotItemHandler"`), for storage whose size
  changes with its tier.
- **Tank gauges.** A block's fluid tanks stand as gauges beside its slots, showing the fluid's colour and how full they are;
  hover one for the amount. Click a gauge with a bucket (or any fluid container) to pour it in, or with an empty one to fill
  it. Container files say which sides of the block to read tanks from with `tanks` (`["left", "right"]`, or `[]` for none);
  by default the block is read as a whole.
- **Sophisticated tank upgrade.** Its panel is laid out as its tab is: the Input and Output slots side by side, named, with
  what each gives back under it. Its tank and the battery upgrade's charge show as the same gauges.
- **Lid files.** `assets/<namespace>/cinematicchests/lids/*.json` make a part of a block's model swing open in its scene
  before the items come out, as the backpack's flap does: its boxes, hinge, angle and time, which block states it is for,
  undersides to line, and what to paint faces the model left blank.
- **`/cinematicchests inspect`** says what the block you look at is to this mod: its id and state, the container rule and
  lid it got, and its station. **`/cinematicchests holdopen`** holds a lid open, no scene needed, to look at it from every
  side.
- **Backpacks with a sleeping bag open too.** The flap folds back with the rolled bag on it.
- **The open flap no longer shows holes or white patches.** Faces of the backpack never meant to be seen are filled in,
  the straps' undersides included.
- **Sable (Create: Aeronautics ships).** Chests and barrels on a ship open from the top as they do on the ground, rather
  than always from the side: their height is now measured where the ship shows them. Scenes on ships need Cinematic
  Interactions to work there, which the Cinematic Sable add-on does.
- **A backpack's flap stays open when the bag changes mid-scene.** Putting in a tank upgrade or packing the sleeping bag
  changes the block, which shut the flap and hid the items until the bag was opened again.
- **Fabric 1.21.11, 26.1.1, 26.1.2, 26.2 and 26.3.** Lootr and The Graveyard have no 26.1.1 build, so their storage opens in scenes from 26.1.2 on.

## 0.3.2

- **Fixed an item duplication.** Shift-clicking a Sophisticated upgrade from your inventory into storage in its scene put it
  in the upgrade slot but left a copy in your inventory.
- **Fabric starts again.** 0.3.0 and 0.3.1 crashed Fabric at launch; the Forge and NeoForge-only parts are now kept out of
  the Fabric jar.
- **Backpacks held in hand open in scenes.** Using a Sophisticated backpack in your hand (in the air, or on a block that does
  nothing with it) sets it down in front of you and opens it, as the backpack key does a worn one; it goes back to your hand
  when you are done. Chests, doors and stations still open with a bag in hand, and sneaking still places it.
- **Sodium and Embeddium.** An opening backpack's shut copy is no longer drawn over it. (Embeddium notes in its log that
  Cinematic Chests changes how it builds chunks; that is this fix.)
- The straps' clips flip with the flap, rather than staying on the front of the bag.

## 0.3.1

- **Backpacks open their flap.** A Sophisticated backpack's scene now flips its flap (with the straps and handle) over the
  back of the bag before the items come out, and closes it again when you leave or move over to the storage beside it.
- The backpack key no longer sets your worn backpack down where its scene can't be worked (a step down from the top of a
  chest, say): it picks another spot, or says there's no room. If a scene is still turned down, the bag goes straight back on.
- Moving over to a placed backpack from crouched-at storage opens it, rather than picking it up.
- Items in a scene come out at a steady pace, however a frame hitches.

## 0.3.0

- **Pages for big storage.** Storage bigger than the vanilla chest it looks like is shown a chest at a time, in rows of 9:
  three rows on a single chest or barrel, three on each half of a double chest. Turn pages with the arrows beside the slots,
  the scroll wheel, or the arrow and Page Up/Down keys. A search turns to the page with the most of what it finds, and an
  arrow turns green when there are more that way.
- **Bigger slots.** Slots and their items are laid out wider than the block, so they are easier to see and hit.
- **Sophisticated Backpacks** (Forge and NeoForge). Placed backpacks open in scenes, worked from their front with the items lying on top of the
  bag. The backpack key sets your worn backpack down beside you (in front where there's room, or a step below) and opens it
  the same way; when you are done it goes back where it was. It can't be opened in the air, and where there's no room to set
  it down you're told so; in water, on a ladder or riding, the key opens its normal window. A backpack with a sleeping bag
  upgrade keeps its items above the rolled bag, and the rolled bag can still be clicked to sleep in. Turn this off with
  `wornBackpacks` in the client config.
- **Mebahel's Draugr chests** are built in: their items stand at the chest's front, where the half-open lid no longer hides
  them.
- `extraContainers` has a new shape, `top`: worked from the front, the items lie on the block's top, however tall it is.

## 0.2.0

- **One mod for every loader.** NeoForge 1.21.1, Fabric 1.21.1 and Forge 1.20.1 are now built from the same source and
  released together, with the same version and the same features.
- **Fabric 1.21.1.** Cinematic Chests now runs on Fabric as well, with the same scenes, search, config files and modded
  storage support where those mods exist on Fabric: Lootr, Macaw's Furniture, The Graveyard and Farmer's Delight
  Refabricated. It needs Fabric API and Forge Config API Port.
- **Inventory Profiles Next** sorts storage from the scenes, on Fabric and NeoForge, when Inventory Sorter and Quark aren't
  installed.
- **Macaw's Furniture is built in.** Its drawers, wardrobes, bookshelves, cupboards, counters and kitchen cabinets open in
  scenes, worked from the side with their handles and doors, and their items show their fronts when stored.
- Storage opens from about where you stand: a scene no longer walks you round walls or from across the room. Past a couple
  of blocks it says "Too far", and if the way there goes round something, "The way is blocked" (or the usual window
  opens, as Cinematic Interactions' "When a station can't be reached" setting says).
- Modded storage that opens only from a right-click with an item in hand (even an empty one), or that won't open while you
  hold its own item, now opens in its scene.
- `extraContainers` can turn a block's working side (`_back`, `_cw`, `_ccw`) and its item (`/N`) for models that face
  another way than the block's facing.
- Handles and knobs on a modded front no longer show through the slots.
- On Fabric, the Search and Sort keys only act in the scenes, so they don't take F from Swap Hands or the middle mouse button
  from Pick Block.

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

- **Storage with something on top now opens as a scene.** A chest or barrel with a block on it (a chest stacked on a chest, say)
  was turned away with "In the way". Its slots now show on its front instead, as on a sideways barrel:
  - the upgrade rack runs along the bottom of the front;
  - upgrade panels (crafting, smelting, jukebox and the rest) stand just in front of the block;
  - for a double chest you step back a little, so the whole front fits in view.
- **"In the way" names Sophisticated Storage blocks properly**, instead of showing "%s%s Netherite Chest".
- **Stacks lying in an open chest stay in their own slot.** The piles are a little smaller and still look messy, but they no
  longer spill into the next slot.

## 0.1.0

- First release: chests, trapped chests, ender chests, barrels and shulker boxes open as Cinematic Interactions scenes.
- Modded storage is detected automatically, and more can be added in the startup config.
- Built-in Sophisticated Storage support: upgrade rack, crafting, stonecutter, smelting and auto-smelting, filters with tags,
  jukebox and alchemy, all inside the scene.
