# Cinematic Chests: Unpacked

An add-on for [Cinematic Chests](https://github.com/GussiFruits/cinematic-chests): other mods' backpacks open as
first-person scenes, the way chests and Sophisticated Backpacks do.

It has no code of its own. Every mod's support is a Cinematic Chests container file (and, where a backpack has a flap, a lid
file), so it doubles as a worked example of the toolkit. Each file names the mod it needs with `requires`, and does nothing
when that mod isn't installed.

One jar for NeoForge, Forge and Fabric. Needs Cinematic Chests 0.4.0 or later.

## Supported

| Mod | Blocks | Notes |
| --- | --- | --- |
| Traveler's Backpack | every placed backpack (not the sleeping bags) | opens from the top; only the storage slots are shown; its left and right tanks show as gauges, which take buckets |

## Layout

- `src/data/cinematicchests_unpacked/cinematicchests/containers/*.json`: one container file per mod.
- `src/assets/cinematicchests_unpacked/cinematicchests/lids/*.json`: lid files, for backpacks with a flap.
- `src/META-INF/neoforge.mods.toml`, `src/META-INF/mods.toml` (Forge 1.20.1) and `src/fabric.mod.json`: each loader's
  metadata. No code, so NeoForge and Forge load it as a `lowcodefml` mod.

## Building

`./gradlew addonJar` puts `cinematicchests-unpacked-<version>.jar` in `build/libs`. The version is `mod_version` in
`gradle.properties`.

This branch (`unpacked`) shares the Cinematic Chests repository but none of its history.
