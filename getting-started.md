---
title: Getting started
nav_order: 2
---

# Getting started

Cinematic Chests goes on **both the client and the server**, next to Cinematic Interactions **0.18.x** (0.18.30 or
newer).

## Pick the jar for your game

| Minecraft | Loader | Also needed |
|---|---|---|
| 1.21.1 | NeoForge 21.1.200 or newer | |
| 1.20.1 | Forge 47.1 or newer | |
| 1.21.1, 1.21.11, 26.1.1, 26.1.2, 26.2, 26.3 | Fabric | Fabric API, [Forge Config API Port](https://modrinth.com/mod/forge-config-api-port) |

Each release has one jar per Minecraft version and loader. The file name says which, such as
`cinematicchests-neoforge-1.21.1-0.4.0.jar`.

## Other mods

Support for other mods switches itself on when they're installed. None of them is needed. See
[Supported mods](supported-mods) for the list.

## Servers

- Install it on the server and on every player's client.
- The startup config (`config/cinematicchests-startup.toml`) decides which modded blocks open in scenes. Only the server's
  copy is used, and players are sent its list.
- A server's data pack can add support for more blocks for everyone. See [Toolkit](toolkit/).
