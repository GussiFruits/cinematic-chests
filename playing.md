---
title: Playing
nav_order: 3
---

# Playing

Right-click a storage block and you step up to it. The lid opens, and the items lie inside, arranged as in the block's
window. Everything else Cinematic Interactions does keeps working: walk from the chest to any other station without
leaving the scene.

## Controls

| Input | What it does |
|---|---|
| Left-click | Take or put down a stack |
| Right-click | Take half, or put down one |
| Shift-click | Move a stack to the other side |
| Q over a slot | Drop one item; Ctrl+Q drops the stack |
| Middle mouse (Sort) | Sort the storage you're looking into |
| F (Search) | Search the storage |
| Right-click storage beside, above or below | Step over to it without leaving the scene |
| Sneak + right-click with an empty hand | Open the normal window instead |
| Esc | Step back |

Sort and Search can be changed in Controls, under *Cinematic Chests*. With Inventory Sorter installed, its own *Sort* key
is used instead, so you set it in one place.

## Search

Press F and type. Everything that doesn't match dims, and a count shows how many match. Enter keeps the search while you
work; Esc clears it.

| Type | Finds |
|---|---|
| `diamond` | Items whose name or id has it |
| `#gem` | Items with a matching tag |
| `$sharpness` | Items whose tooltip has it |
| `@create` | One mod's items |

With Quark installed, plain text matches the way Quark's own chest search does.

## Big storage

Storage bigger than the chest it looks like is shown one chest's worth at a time. Turn pages with the arrows beside the
slots, the scroll wheel, or Page Up and Page Down. A search turns to the page with the most matches, and an arrow turns
green when there are more that way.

## Tanks

A block with fluid tanks shows each tank as a gauge beside its slots: the fluid's colour and how full it is. Hover a gauge
for the amount.

- **Click with a full bucket** (or any fluid container) to pour it in.
- **Click with an empty bucket** to fill it from the tank.

## How each block opens

| Block | Scene |
|---|---|
| Chest, trapped chest, ender chest | You lean over it, the lid opens, and the items lie inside. A double chest shows each half's slots in that half. |
| Barrel facing up | The items lie in its open top. Work it from any side. |
| Barrel facing sideways | The items sit on its open front. You crouch in front of it. |
| Shulker box facing up | The lid lifts and the items sit in the opening. |
| Storage with a block on top, or above your head | Opens from its front. Storage stacked three high can be reached to the top. |
| Barrel facing down, shulker box facing sideways or down | The normal window. |

## Vanilla rules still apply

Every click goes to the block's real menu, so hoppers, comparators, locks, loot tables and trapped chests behave as in
vanilla. Opening still counts the statistic and angers nearby piglins. A chest under a cat or a solid block, and a
shulker box with no room for its lid, stay shut.
