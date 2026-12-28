---
title: FAQ
nav_order: 9
---

# FAQ

## How do I get the normal window?

Sneak + right-click with an empty hand. To always get it for one kind of block, turn its scene off in the
[client config](configuration#client-cinematicchests-clienttoml).

Some mods use sneak + right-click for something of their own, and theirs comes first. Traveler's Backpack equips or picks
up the backpack: see [Unpacked](unpacked#travelers-backpack-notes).

## A modded chest opens its normal window

- If it's built on vanilla's chest, barrel or shulker box, it's picked up on its own unless `autoDetect` is off.
- Otherwise it needs a [container file](toolkit/container-files) or an `extraContainers` line.
- Run `/cinematicchests inspect` while looking at it to see what Cinematic Chests makes of it.
- On a server, the server's startup config and data packs decide. Your own client's don't.

## My container file does nothing

1. Check the path: `data/<namespace>/cinematicchests/containers/<name>.json`, in a data pack that's enabled.
2. Run `/reload`.
3. Check the log for a line starting `[Cinematic Chests]` that names your file.
4. Check `requires`: the rule is skipped when a mod it names isn't installed. Mod ids are lower case.
5. Run `/cinematicchests inspect` on the block.

## The items show on the wrong side

Set `front` in its container file to `back`, `cw` or `ccw`. If the block's item then faces the wrong way, set
`item_turn`. See [Front](toolkit/container-files#front).

## A backpack's flap shows holes or white patches when open

That's its lid file. See [Lining](toolkit/lid-files#lining) and [Blank faces](toolkit/lid-files#blank-faces).

## Does it work on servers?

Yes, on dedicated servers and Open to LAN. Install it on the server and every client. Other players see the lid open,
and items stay in sync with anyone using the normal window.

## Does it work on ships?

On Create: Aeronautics ships (Sable), with the Cinematic Sable add-on installed. Chests and barrels open from the top as
on the ground.

## Where do I report a bug?

On [GitHub issues](https://github.com/GussiFruits/cinematic-chests/issues). Include your Minecraft version and loader,
the Cinematic Chests and Cinematic Interactions versions, and the log if something broke.
