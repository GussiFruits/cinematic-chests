---
title: Unpacked
nav_order: 8
---

# Cinematic Chests: Unpacked

An add-on for Cinematic Chests that brings other mods' backpacks into scenes. It has no code of its own: each mod's
support is a [container file](toolkit/container-files), so it's also a worked example of the toolkit.

- [Download on CurseForge](https://www.curseforge.com/projects/1912486)
- [Source](https://github.com/GussiFruits/cinematic-chests/tree/unpacked)

One jar works on NeoForge, Forge and Fabric. It needs Cinematic Chests 0.4.0 or later. Each mod's file does nothing when
that mod isn't installed.

## Supported

| Mod | What you get |
|---|---|
| Traveler's Backpack | Placed backpacks open from the top. The storage slots are shown, and the left and right tanks stand as gauges you can fill or empty with a bucket. Sleeping bags are left alone. |

## Traveler's Backpack notes

- **Sneak + right-click** on a placed Traveler's Backpack doesn't open its normal window: Traveler's Backpack itself
  equips the backpack (when you aren't wearing one), or picks it up. Its own window, with its upgrade tabs, opens from the
  worn backpack's key (B by default).
- A worn backpack isn't in your inventory; it has its own slot. Take it off from its window.
- With Traveler's Backpack's `backpackDeathPlace` setting on (the default), dying sets your worn backpack down where you
  died rather than dropping it.
