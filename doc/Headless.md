# Headless

Minosoft has two gui modules, the main gui (so called eros) and the rendering.
You can turn off both individually from each other.

## Start arguments

### Eros

To disable eros, just add `--no-eros` as start argument

### Rendering

To disable rendering, just add `--no-rendering` as start argument.

## Disable all gui

To disable all gui components you can also just add `--headless` as argument.
If present, eros and rendering will be disabled.

## Auto connect

Common options:

| Argument             | Description                                                                                                                                                                      | Example  | Default              |
|----------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------|----------------------|
| `--protocol-version` | Use a specific version to connect                                                                                                                                                | `1.20.4` | `automatic`          |
| `--account`          | UUID of the account to use. You can create an account with the `account` cli command. If the account does not exist, a temporary account with that name is automatically created | `moritz` | Username of computer |

### Local

| Argument            | Description                                                 | Example                              | Default                                    |
|---------------------|-------------------------------------------------------------|--------------------------------------|--------------------------------------------|
| `--local`           | Set connection mode to local                                | -                                    | -                                          |
| `--world-generator` | Type of the world generator                                 | `debug`, `flat`, `landscape`, `void` | `landscape`                                |
| `--world-seed`      | Number or text that decides what a new landscape looks like | `castle`                             | Random                                     |
| `--world-storage`   | Type of the world storage                                   | `debug`, `memory`, `disk`            | `disk` (`debug` for the `debug` generator) |
| `--world-name`      | Name of the saved world, only used with `disk`              | `castle`                             | Name of the world generator                |

Example: `java -jar Minosoft.jar --local`

#### Landscape

The `landscape` generator creates an endless world with hills, mountains, rivers, oceans, deserts, snow and different forests. You start on a meadow or in a flower or cherry forest. The same `--world-seed` always gives the same world. A saved world keeps the seed it was created with, so the argument is ignored when it is opened again.

Below the ground are caves with ores, glowing plants, crystals and lava. They contain some lamps, so you can see without torches. Some caves have an opening at the surface.

It is not the landscape of the original game, the same seed gives a different world. There are no mobs and no villages or other buildings, and water and lava do not flow. Use `--world-generator flat` for a flat world.

#### Saved worlds

With `disk`, each world is a folder in `worlds` in the minosoft home folder (on macOS `~/Library/Application Support/Minosoft/worlds`). To back up a world, copy its folder. To start over, delete it or use a new `--world-name`. With `memory`, everything is gone when the game closes.

It contains the seed, the blocks of all chunks that were changed, the position of the player and its inventory. Chunks without changes are generated again. The format is specific to this fork, the original game can not open these worlds. A file that can not be read completely is copied to `<name>.bak` before it is replaced. Do not open the same world twice at the same time, the game that saves last wins.

#### Block menu

Press `E` to open it. Click a block to put it into the hotbar and select it, then close the menu with `E` or `Escape` and place the block with a right click. If the hotbar is full, the selected slot is replaced.

Scroll with the mouse wheel, the arrow keys, page up/down or the bar on the right. To search, click the field at the top and type a part of the name, such as `red wool`. Your inventory is below the blocks. To throw an item away, pick it up and drop it on the blocks.

The menu only exists in creative mode in local worlds. Blocks that this client can not draw or only places partly (e.g. banners, heads and shulker boxes) are not listed.

#### Turning blocks

Blocks turn when they are placed, like in the original game. Most of them face you (e.g. furnaces and chests). Stairs, doors and beds point in the direction you look. Logs, torches, ladders and buttons follow the side you click. Click the upper half of a side, or the bottom of a block, to place slabs, stairs and trapdoors in the upper half.

Two doors next to each other form a double door. Beds and doors are not placed if there is no space for their second half. Chests do not join.

Fences, glass panes, iron bars and walls connect to each other and to solid blocks, and stairs form corners. This is updated when you place or break a block next to them. Blocks that were placed before this existed stay as they are until a block next to them changes. Minecraft versions before 1.13 are not supported.

### Server

| Argument    | Description                                | Example       | Default |
|-------------|--------------------------------------------|---------------|---------|
| `--connect` | Set connection mode to server              | -             | -       |
| `--address` | Address (with optional port) to connect to | `hypixel.net` | -       |

Example: `java -jar Minosoft.jar --connect --address=hypixel.net --protocol-version=1.19.4 --account=9e6ce7c5-40d3-483e-8e5a-b6350987d65f`

## CLI

Minosoft features a command line shell, that can be used to manage it. Auto complete is available everywhere. It can also be accessed in the normal chat (starting with a dot `.`)

### Account

- `account add microsoft`
- `account list`
- `account list @[type=minosoft:microsoft_account]`

### Ping

- `ping hypixel.net`
- `ping hypixel.net 1.8.9`

### Connect

- `connect hypixel.net 1.19.4`

### Connection

- `session list`
- `session disconnect @`
- `session select 1` (The current selected session is used for session specific other commands)

### Say

- `say Moritz is the best developer ever!`

There are way more commands, those are just examples.
