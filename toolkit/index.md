---
title: Toolkit
nav_order: 7
has_children: true
permalink: /toolkit/
---

# Toolkit: add support for any mod

Support for a mod's storage is a small JSON file, so anyone can add it without waiting for an update: a player in a data
pack, a server owner for everyone on the server, or a mod author in their own jar.

There are two kinds of file:

| File | Goes in | Says |
|---|---|---|
| [Container file](container-files) | a data pack: `data/<namespace>/cinematicchests/containers/<name>.json` | which blocks open in scenes, and how |
| [Lid file](lid-files) | a resource pack: `assets/<namespace>/cinematicchests/lids/<name>.json` | which part of a block's model swings open first |

A container file is all most blocks need. A lid file is only for blocks whose model has a lid or flap that should open,
which Cinematic Chests can't know about on its own.

## A first container file

Say a mod called `somemod` has crates (`somemod:oak_crate`, `somemod:iron_crate`) and you want their items on the front
face:

```json
{
  "requires": "somemod",
  "blocks": ["somemod:*_crate"],
  "shape": "front"
}
```

Save it as `data/mypack/cinematicchests/containers/somemod.json` in a data pack, put the pack in the world's `datapacks`
folder, and run `/reload`. Right-click a crate.

## Commands

| Command | What it does |
|---|---|
| `/cinematicchests inspect` | Says what the block you're looking at is to Cinematic Chests: its id and state, the container rule it got and which file it came from, its slots and tanks, its lid, and its station |
| `/cinematicchests holdopen` | Holds the lid of the block you're looking at open, with no scene, so you can look at it from every side. Run it again to let go. |
| `/reload` | Reads container files again. Lid files are read again with F3+T, like any resource pack. |

`inspect` is the first thing to run when a file doesn't seem to work. If the block shows no container rule, check the
log: a file that can't be read is named there with the reason.

## Where files can live

- **A data pack or resource pack**, for one world or one server.
- **A mod's jar**, under the same paths. That's how Cinematic Chests ships its own support, and how
  [Unpacked](../unpacked) is built: it has no code at all, only these files.

## Overriding a file

Files are found by their id, `<namespace>:<name>`. A pack higher in the list replaces a file with the same id from a pack
below it, as with any data or resource pack file. To change one of Cinematic Chests' own, use the same path:
`data/cinematicchests/cinematicchests/containers/farmersdelight.json`.

To give a block its normal window back instead, list it in `excluded` in the
[startup config](../configuration#startup-cinematicchests-startuptoml).
