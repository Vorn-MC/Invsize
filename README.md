# Inventory Size

[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%2B%20Forge-orange.svg?style=for-the-badge)](#version-support)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-3C8527.svg?style=for-the-badge)](#version-support)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg?style=for-the-badge)](LICENSE)
[![GitHub Release](https://img.shields.io/github/v/release/Vorn-MC/Invsize?style=for-the-badge)](https://github.com/Vorn-MC/Invsize/releases)
[![Build](https://github.com/Vorn-MC/Invsize/actions/workflows/build.yml/badge.svg)](https://github.com/Vorn-MC/Invsize/actions/workflows/build.yml)

**Inventory Size** makes the player inventory configurable. A modpack can set one size for
everyone, unlock rows through progression, or let players earn extra rows with an expansion
item. Extra rows appear in the vanilla inventory screen and in vanilla container screens, so
there is no second bag to open.

## Download

| Platform | Link |
| :--- | :--- |
| GitHub Releases | [Download the latest build](https://github.com/Vorn-MC/Invsize/releases) |

| File | Loader |
| :--- | :--- |
| `invsize-0.1.0-fabric.jar` | Fabric Loader + Fabric API + Fabric Language Kotlin, Minecraft 1.20.1 |
| `invsize-0.1.0-forge.jar` | Forge 47.x + KotlinForForge 4.11+, Minecraft 1.20.1 |

## Features

- **Fixed size** — the modpack chooses one inventory size for every player.
- **Progression** — rows unlock from advancements, XP levels, scoreboards, playtime,
  visited dimensions, obtained items or custom flags.
- **Growth item** — players consume `invsize:inventory_expansion` to gain rows.
- **Vanilla screens** — extra rows are drawn in the inventory and in vanilla container
  screens such as chests, furnaces, crafting tables and traders.
- **Scrollable panels** — panels taller than the window scroll with the mouse wheel.
- **Per-player progression** — rows and flags are stored in the player's NBT data.
- **Server authority** — the client only displays the size decided by the server.

## Version Support

| Minecraft | Fabric | Forge |
| :--- | :---: | :---: |
| 1.20.1 | Yes (Fabric Language Kotlin) | Yes (KotlinForForge, 47.x) |

The client and the server must run the same mod and the same `maxRows`. The server rejects a
client whose configuration differs and prints an explicit message.

## Installation

1. Install Fabric Loader + Fabric API + Fabric Language Kotlin, or Forge 47.x + KotlinForForge.
2. Put the matching jar in the `mods/` folder of the client **and** the server.
3. Start the server once, then start the client.
4. Check that `config/invsize/config.json` was created.

The mod is required on both sides. A vanilla client is refused at login.

## Configuration

The configuration file is `config/invsize/config.json`. It is created on first launch with the
defaults below. Existing installations keep `config/inventorysize.json`; the mod copies that file
to the new path on first launch and leaves the old file in place.

```json
{
  "mode": "combined",
  "baseRows": 3,
  "maxRows": 6,
  "warnRows": 6,
  "loudWarnRows": 9,
  "shrinkPolicy": "transfer_then_drop",
  "expansionItemRows": 1,
  "allowScrollableGui": true,
  "showLockedSlots": true,
  "traderPrice": 24,
  "traderStock": 2
}
```

| Key | Default | Effect |
| :--- | :--- | :--- |
| `mode` | `combined` | `fixed`, `dynamic`, `growth` or `combined` |
| `baseRows` | `3` | Starting rows. `3` is the vanilla inventory |
| `maxRows` | `6` | Maximum allocated rows. **The only key that requires a restart** |
| `warnRows` | `6` | Above this value, the server logs a warning |
| `loudWarnRows` | `9` | Above this value, the server logs a warning and messages the player |
| `shrinkPolicy` | `transfer_then_drop` | `transfer_then_drop`, `drop_only` or `no_shrink` |
| `expansionItemRows` | `1` | Rows granted by one expansion item |
| `allowScrollableGui` | `true` | Allow scrolling when the panel is taller than the window |
| `showLockedSlots` | `true` | Draw locked rows as greyed-out slots |
| `traderPrice` | `24` | Emeralds asked by the wandering trader for one expansion item. `0` disables the offer |
| `traderStock` | `2` | Expansion items stocked by the wandering trader |

There is no hard limit. `maxRows` may exceed `loudWarnRows`; the mod warns but does not block.

### Modes

| Mode | `baseRows` | Datapack rules | Expansion item, commands, API |
| :--- | :---: | :---: | :---: |
| `fixed` | Yes | No | No |
| `dynamic` | Yes | Yes | No |
| `growth` | Yes | No | Yes |
| `combined` | Yes | Yes | Yes |

## Datapack Rules

Dynamic and combined modes read rules from a datapack. Each rule is a JSON file at:

```text
data/<namespace>/inventory_size_rules/<id>.json
```

```json
{
  "id": "dragon",
  "rows": 2,
  "when": { "type": "advancement", "advancement": "minecraft:end/kill_dragon" }
}
```

A file may also contain an array of rules, or an object with a `rules` array:

```json
{ "rules": [ { "id": "nether", "rows": 1, "when": { "type": "dimension_visited", "dimension": "minecraft:the_nether" } } ] }
```

Rules are additive. A player keeps the rows from every rule that matches.

| `type` | Keys | Triggers when |
| :--- | :--- | :--- |
| `advancement` | `advancement` | The advancement is completed |
| `xp_level` | `level` | The player's XP level is at least `level` |
| `scoreboard` | `objective`, `min` (default `1`) | The score is at least `min` |
| `playtime` | `ticks` | Playtime is at least `ticks` (20 ticks = 1 second) |
| `dimension_visited` | `dimension` | The player has visited the dimension |
| `item_obtained` | `item` | The player has had the item in their inventory |
| `custom` | `flag` | The flag was set by a command or the API |

Examples:

```json
{ "id": "nether", "rows": 1, "when": { "type": "dimension_visited", "dimension": "minecraft:the_nether" } }
```

```json
{ "id": "rich", "rows": 1, "when": { "type": "scoreboard", "objective": "money", "min": 5000 } }
```

```json
{ "id": "quest_5", "rows": 1, "when": { "type": "custom", "flag": "quest_5" } }
```

Run `/invsize reload` after adding or editing rules. A restart is only required when `maxRows`
changes.

## Expansion Item

`invsize:inventory_expansion` is a consumable item. Right-clicking it consumes one item and
grants `expansionItemRows` rows. The use is refused, without consuming the item, when the player
is already at `maxRows`.

The mod does not force a source. The modpack decides where the item appears: loot, trading,
quest rewards or crafting. Two entry points are provided:

- **Wandering trader** — every wandering trader receives an offer of `traderPrice` emeralds for
  one expansion item, with `traderStock` in stock. Set `traderPrice` to `0` to disable the offer.
- **Example datapack** — `examples/inventory-size-datapack/` contains advancement rules and a
  crafting recipe at `data/invsize/recipes/inventory_expansion.json`. Copy it to
  `saves/<world>/datapacks/` or to the server's `datapacks/` folder, then run `/reload`.

## Commands

All commands require permission level 2.

| Command | Effect |
| :--- | :--- |
| `/invsize get [player]` | Print the current rows for a player |
| `/invsize set <player> <rows>` | Set the row count, capped at `maxRows` |
| `/invsize add <player> <rows>` | Add or remove rows, capped at `maxRows` |
| `/invsize flag <player> <flag> [true\|false]` | Set or clear a `custom` flag |
| `/invsize info` | Print the configuration |
| `/invsize reload` | Reload the configuration and datapack rules |

`/invsize flag` sets a `custom` flag that datapack rules can read. Use it from a command block
to drive progression from a map or a quest system.

## API

### Fabric

```java
import dev.vornmc.invsize.fabric.api.InventorySizeApi;

int rows = InventorySizeApi.rows(player);
int granted = InventorySizeApi.addRows(player, 1); // saturates at maxRows
InventorySizeApi.setRows(player, 5);
InventorySizeApi.grantFlag(player, "quest_5");
InventorySizeApi.revokeFlag(player, "quest_5");
InventorySizeApi.onRowsChanged((player, oldRows, newRows) -> {
    // called before a size change is applied
    return true; // return false to veto the change
});
```

### Forge

The Forge API is the same, under `dev.vornmc.invsize.forge.api.InventorySizeApi`.

## Warnings

- `rows <= warnRows` — silent.
- `warnRows < rows <= loudWarnRows` — warning in the server log.
- `rows > loudWarnRows` — warning in the server log and a message to the player.

Nothing is blocked. Above the window height, the panel scrolls when `allowScrollableGui` is
enabled.

## Known Limitations

- Extra rows are drawn as a band below the vanilla slots. Heavily customised resource packs can
  make the seam look imperfect.
- When `allowScrollableGui` is disabled, rows below the window height exist but are not visible.
- Progression is per player and is stored in the player's NBT data.

## Building

JDK 17 is required. Gradle resolves the Kotlin 2.0 compiler through the Kotlin plugin; no separate
Kotlin installation is needed. The repository uses a single Gradle wrapper at the root; `build.sh`
runs the loader builds through `gradlew -p`.

```bash
./build.sh test     # core unit tests
./build.sh fabric   # Fabric jar
./build.sh forge    # Forge jar
./build.sh all
```

The jars are written to `fabric/build/libs/` and `forge/build/libs/`. The loaders are separate
Gradle builds; import `fabric/` or `forge/` directly in your IDE. This three-build layout is a
documented exception to the organisation multi-project convention because the Fabric and Forge
plugins need different Minecraft toolchains; see [`AGENTS.md`](AGENTS.md).

## Architecture

```text
common/   Kotlin core: config, rules, resolution, persistence and shrink planning (no Minecraft imports)
shared/   Java facade, Inventory/Slot/menu/screen mixins, client rendering, resources
fabric/   Java bootstrap, networking, commands, expansion item and API
forge/    Java bootstrap, networking, commands, expansion item and API
```

Loader code calls the Kotlin core through `dev.vornmc.invsize.shared.InvSizeCore`, a small Java facade.
Mixins stay in Java. Fabric requires Fabric Language Kotlin; Forge requires KotlinForForge.

The central decision is that the inventory is always allocated at `maxRows`; rows the player has
not unlocked are locked. Growing unlocks slots, so the menu is never rebuilt and item
desynchronisation cannot happen. See [`docs/architecture/design.md`](docs/architecture/design.md)
for the full design.

## Testing

The `common` module has 35 Java JUnit tests covering configuration, rule evaluation, row resolution
and shrink planning; they exercise the Kotlin core through its Java-compatible API. The Fabric and Forge builds are also started on dedicated 1.20.1 servers,
and the Fabric client rendering is checked in a real client session.

## Credits

Created by YoannDev90. Maintained by VornMC.

## License

Apache License 2.0. See [`LICENSE`](LICENSE).
