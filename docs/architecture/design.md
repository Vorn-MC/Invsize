# Architecture

Inventory Size extends the vanilla player inventory instead of adding a separate bag. The
inventory is always allocated at the configured maximum size, and rows the player has not
unlocked are locked. Growing unlocks slots; it never rebuilds the menu.

## Modules

| Module | Contents |
| :--- | :--- |
| `common/` | Kotlin core: configuration, rule evaluation, row resolution, player state, shrink planning and JSON codecs. No `net.minecraft` or loader imports. |
| `shared/` | Java facade (`InvSizeCore`), mixins for `Inventory`, `Slot`, `InventoryMenu`, `AbstractContainerMenu`, `Player` and container screens. Client-side band rendering and shared resources. |
| `fabric/` | Fabric bootstrap, networking, commands, expansion item and public API. |
| `forge/` | Forge bootstrap, networking, commands, expansion item and public API. |

`common/` is compiled into both loader modules. `shared/` is the loader-neutral Minecraft glue.
Each loader module adds only its bootstrap and API surface.

## Language boundary

The core is Kotlin. Java glue calls it through `dev.vornmc.invsize.shared.InvSizeCore`, which exposes
`defaultConfig`, `service`, `rows`, `warning`, `canGrant`, `planShrink`, `readConfig` and
`writeConfig` without leaking Kotlin companion objects into loader code. Mixins remain Java.

Fabric declares `fabric-language-kotlin` as a dependency. Forge declares `kotlinforforge` 4.11+.
Neither Kotlin runtime is bundled in the mod jar.

## Row resolution

A player's row count is:

```text
rows = clamp(baseRows + ruleBonus + grantedRows, 0, maxRows)
```

`ruleBonus` comes from datapack rules and is only counted in `dynamic` and `combined` modes.
`grantedRows` comes from expansion items, commands and the API, and is only counted in `growth`
and `combined` modes.

| Mode | `baseRows` | Rules | Grants |
| :--- | :---: | :---: | :---: |
| `fixed` | Yes | No | No |
| `dynamic` | Yes | Yes | No |
| `growth` | Yes | No | Yes |
| `combined` | Yes | Yes | Yes |

## Allocate at `maxRows`, lock the rest

`Inventory#items` is sized to `maxRows * 9 + 9` slots: the hotbar, the main rows and the extra
rows. This is decided when the inventory is created, so changing `maxRows` requires a server
restart.

Locked slots are inactive:

- `Slot#mayPlace` and `Slot#mayPickup` return false.
- `Slot#isActive` returns false.
- `Inventory#canPlaceItem` refuses the slot.
- `Inventory#getFreeSlot` and `Inventory#getSlotWithRemainingSpace` only scan unlocked slots.

Unlocking a row only changes the player's unlocked row count. The menu and its slot count never
change, so vanilla container synchronisation remains valid and items cannot be duplicated or
desynchronised.

Slot order stays `hotbar 0-8`, `main 9-35`, `extra 36+`. The hotbar keeps its indices, so
`selected`, vanilla key bindings and other mods continue to work.

## Configuration

`config/invsize/config.json` is read on both sides. The client needs `maxRows` before the player
inventory is created, because the slot count is fixed at that point. A handshake packet compares
the client and server values and disconnects with an explicit message when they differ.

`maxRows` is the only key that requires a restart. `/invsize reload` re-reads the file and the
datapack rules, recalculates rows and synchronises every online player.

## Datapack rules

Rules live in `data/<namespace>/inventory_size_rules/<id>.json`. A file may contain one rule, an
array of rules, or an object with a `rules` array. Rules are additive and order-independent.

Supported predicates:

| Type | Keys |
| :--- | :--- |
| `advancement` | `advancement` |
| `xp_level` | `level` |
| `scoreboard` | `objective`, `min` |
| `playtime` | `ticks` |
| `dimension_visited` | `dimension` |
| `item_obtained` | `item` |
| `custom` | `flag` |

The `custom` predicate is the integration point for quest and economy mods. A pack sets a flag
with `/invsize flag` or `InventorySizeApi.grantFlag`, and the rule reads it.

## Growth

Expansion items, commands and the API all call the same grant operation. It saturates at
`maxRows` and returns the number of rows actually granted.

The expansion item `invsize:inventory_expansion` is a consumable. On use it grants
`expansionItemRows` rows and is refused, without consuming the item, when the player is already
at the maximum. The mod does not add loot tables; the pack decides where the item comes from.
The wandering trader offer is the only built-in source, controlled by `traderPrice` and
`traderStock`.

## Persistence and synchronisation

Player state is stored in the player's NBT under the `invsize:state` tag. It contains granted
rows, custom flags, visited dimensions and obtained items. The state is written on
save and read on load.

The server is authoritative:

- The client never sends a size.
- The server sends the unlocked row count on login, respawn, dimension change and every size
  change.
- The client uses that value only for rendering and for local slot interaction checks.

## Shrinking

When the row count decreases, items in the rows that become locked are handled by the shrink
planner:

| Policy | Behaviour |
| :--- | :--- |
| `transfer_then_drop` | Move items into free unlocked slots, then drop what does not fit at the player's feet. |
| `drop_only` | Drop every item from the locked rows at the player's feet. |
| `no_shrink` | Refuse the shrink and keep the current size. |

Items are never deleted.

## Screens

`InventoryMenu` appends the extra slots after the hotbar. `AbstractContainerMenu` appends them to
every other vanilla menu that adds the player inventory, except the creative menu. This keeps
the vanilla slot indices and lets hoppers, droppers and sorting mods see the extra slots.

`InventoryBand` draws the extra rows using the vanilla inventory texture. For non-vanilla GUI
widths it falls back to a simple slot grid. Locked rows are greyed out when `showLockedSlots` is
enabled.

`AbstractContainerScreenMixin` extends container panels, translates the background and slots
when the panel is scrolled, and handles the mouse wheel. `InventoryScreenMixin` does the same for
the player inventory screen. When `allowScrollableGui` is disabled, panels taller than the
window keep their vanilla position and the lower rows are off-screen.

## Compatibility notes

- The creative inventory is not modified.
- `quickMoveStack` is rewritten so shift-click can move items into and out of extra rows.
- The menu slot count never changes during a session, so vanilla content synchronisation stays
  valid.
- Existing worlds load normally: missing slots are allocated and extra slots are locked.

## Testing

`common/` has 35 JUnit tests covering configuration parsing and validation, rule evaluation,
row resolution and shrink planning. Fabric and Forge builds are started on dedicated 1.20.1
servers, and the Fabric client rendering is checked in a real client session.
