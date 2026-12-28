---
title: Lid files
parent: Toolkit
nav_order: 2
---

# Lid files

A lid file makes part of a block's own model swing open in its scene before the items come out, the way a backpack's
flap folds back. It goes in a resource pack (or a mod's jar):

```
assets/<namespace>/cinematicchests/lids/<name>.json
```

Lid files are read with the other resources: at startup, and again with F3+T.

{: .note }
Lids work on NeoForge and Forge only, for now. On Fabric, lid files are ignored and the block opens with its lid shut.

The block also needs a [container file](container-files): the lid file only says how its lid moves.

## Example

```json
{
  "requires": "somemod",
  "blocks": ["somemod:*_crate"],
  "when": { "type": "single" },
  "unless": { "locked": "true" },
  "part": { "from": [1, 12, 1], "to": [15, 16, 15] },
  "hinge": { "y": 16, "z": 15 },
  "angle": 110,
  "time": 0.5
}
```

One file can hold several lids as a list: `{ "lids": [ { ... }, { ... } ] }`.

## Coordinates

Sizes are in sixteenths of a block (pixels), in the block model's own frame, **with its front facing north**: z 0 is the
front, z 16 the back, y 0 the bottom. They're the same numbers as in the model's JSON. The block's facing is read from its
`facing` property (north when it has none), and the lid turns with it.

## Fields

| Field | Required | What it is |
|---|---|---|
| `requires` | no | A mod id, or a list of them, that must be installed |
| `blocks` | **yes** | Block ids, a string or a list, with `*` for any run of characters |
| `except` | no | Block ids to leave out of those `blocks` names |
| `when` | no | Block states this lid is for: all must match. `{ "sleeping_bag": "false" }` |
| `unless` | no | Block states that keep the lid shut: any one is enough |
| `part` | **yes**, or `parts` | The box the lid's faces lie in: `{ "from": [x, y, z], "to": [x, y, z] }` |
| `parts` | | A list of boxes, for a lid made of several pieces |
| `hinge` | **yes** | The line it turns about, running along the block's width: `{ "y": 16, "z": 15 }` |
| `angle` | no | Degrees it turns, over the hinge towards the back. Default 100. |
| `time` | no | Seconds to open, and to close. Default 0.5. |
| `lining` | no | Undersides to draw, for a lid with no inside to its model. See [Lining](#lining). |
| `blank_faces` | no | What to paint faces the model left blank. See [Blank faces](#blank-faces). |

## Which faces move

A face of the model is part of the lid when all its corners lie inside one of the lid's boxes. Make the box a little
bigger than the lid if its faces sit exactly on an edge, and keep it clear of faces that should stay put.

## Several lids for one block

Several lids can name the same block, told apart by `when`, such as a backpack with and without its sleeping bag. The
first one that fits the block's state is used. A later file's lids are tried before an earlier file's.

## Lining

A cloth flap often has no underside in its model, because nobody was meant to see it. Opened, it shows holes. A lining
fills them: the lid's faces at `bottom` are left out, and its top faces at `top` are drawn again at `bottom`, facing
down.

```json
"lining": { "x": [2, 14], "top": 16, "bottom": 13 }
```

| Field | What it is |
|---|---|
| `x` | `[from, to]`: how wide the lining is |
| `z` | optional `[from, to]`: how deep, front to back. Default: the whole block. Use it to leave out another top at the same height. |
| `top` | the height of the top faces to copy |
| `bottom` | the height to draw them at |

`lining` can be a list, for several pieces.

## Blank faces

Models also leave faces blank where they're never meant to be seen: no real texture (a single pixel of one) and no tint.
An open lid shows them as white or odd patches. `blank_faces` paints them with a texture laid flat over them:

```json
"blank_faces": { "texture": "somemod:block/crate", "tint": 0 }
```

| Field | What it is |
|---|---|
| `texture` | a block texture's id |
| `tint` | optional: tint them as the model's faces with this tint index are (for dyed blocks). Default -1, none. |

## Finding the numbers

1. Open the block's model JSON (in the mod's jar, under `assets/<mod>/models/block/`) and find the elements that make up
   the lid. Their `from` and `to` give the box.
2. The hinge is usually along the lid's back edge: its top `y` and back `z`.
3. Put the file in a resource pack, press F3+T, look at the block and run `/cinematicchests holdopen`. The lid stays open
   so you can look at it from every side. Change the file, press F3+T, and look again.
4. Run `holdopen` again to let it close.

## Example from Cinematic Chests

Sophisticated Backpacks' flap, without and with the sleeping bag:

```json
{
  "lids": [
    {
      "requires": "sophisticatedbackpacks",
      "blocks": ["sophisticatedbackpacks:*backpack"],
      "when": { "sleeping_bag": "false" },
      "part": { "from": [3.25, 7, 4.5], "to": [12.75, 14.5, 11.25] },
      "hinge": { "y": 13.25, "z": 10.75 },
      "angle": 265,
      "time": 0.5,
      "blank_faces": { "texture": "sophisticatedbackpacks:block/backpack_cloth", "tint": 0 },
      "lining": [
        { "x": [4.25, 11.75], "top": 13.25, "bottom": 9.25 },
        { "x": [4.5, 5.5], "z": [4.5, 11.25], "top": 13.5, "bottom": 9 },
        { "x": [10.5, 11.5], "z": [4.5, 11.25], "top": 13.5, "bottom": 9 }
      ]
    },
    {
      "requires": "sophisticatedbackpacks",
      "blocks": ["sophisticatedbackpacks:*backpack"],
      "when": { "sleeping_bag": "true" },
      "parts": [
        { "from": [3.25, 7, 4.5], "to": [12.75, 14.5, 11.25] },
        { "from": [2, 12.5, 3.5], "to": [14, 17.625, 7.875] }
      ],
      "hinge": { "y": 13.25, "z": 10.75 },
      "angle": 185,
      "time": 0.6,
      "blank_faces": { "texture": "sophisticatedbackpacks:block/backpack_cloth", "tint": 0 },
      "lining": [
        { "x": [4.25, 11.75], "top": 13.25, "bottom": 9.25 },
        { "x": [4.5, 5.5], "z": [4.5, 11.25], "top": 13.5, "bottom": 9 },
        { "x": [10.5, 11.5], "z": [4.5, 11.25], "top": 13.5, "bottom": 9 }
      ]
    }
  ]
}
```
