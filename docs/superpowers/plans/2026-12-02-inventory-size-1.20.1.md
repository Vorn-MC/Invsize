# Configurable Inventory Size — Implementation Plan (1.20.1 reference)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship a working 1.20.1 Fabric + Forge mod that lets a modpack author choose a
fixed, progression-driven or purchase-driven inventory size, with container screens
extended.

**Architecture:** A Minecraft-free `common` module holds config, rule evaluation,
granting, persistence codec and shrink planning, tested with JUnit. Each loader module
compiles those same sources and adds mixins: `Inventory` is allocated at `maxRows`,
unlocked rows are derived per player and synced to the client.

**Tech Stack:** Java 17, Gradle 8.10, Fabric Loom 1.6 + Fabric API, ForgeGradle 6,
Mixin, Mojang official mappings for both loaders (identical symbol names across
loaders), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-02-inventory-size-design.md`

## Global Constraints

- Minecraft 1.20.1 only in this plan. Forge 47.2.0, Fabric Loader 0.15.x, Fabric API
  0.92.x+1.20.1.
- Mod id `invsize`, package `dev.invsize`.
- Java 17 language level for all modules.
- `common` must not import any `net.minecraft` or loader class.
- Slot order stays `hotbar 0-8`, `main 9-35`, `extra 36+`.
- No hard cap: never clamp rows, only warn (`warnRows` default 9, `loudWarnRows`
  default 12).
- Never delete items on shrink: `transfer_then_drop` is the default policy.
- Server is authoritative; client-supplied sizes are ignored.

## Review Focus

- A player with unlocked rows picks an item up: it must never land in a locked slot.
- A chest is open while a row unlocks: the new row must appear, and no item may shift.
- Config sets `maxRows` lower than a player's granted rows: items must survive.
- Two clients with different `showLockedSlots` must still agree on slot count.
- A world created without the mod opens with the mod: no crash, no item loss.

---

## File Structure

```
common/src/main/java/dev/invsize/core/
  Mode.java, ShrinkPolicy.java, WarningLevel.java
  SizeConfig.java            config record + defaults + validation
  SizeConfigJson.java        Gson (de)serialisation + file IO
  PredicateSpec.java         sealed predicate model
  SizeRule.java              rule record + Gson codec
  RuleSet.java               ordered collection + load from JSON
  PlayerFacts.java           interface the adapters implement
  PlayerSizeState.java       granted rows, flags, visited dims, obtained items
  SizeService.java           resolve rows, warnings, grant, shrink entry point
  ShrinkPlan.java            moves + drops
  ShrinkPlanner.java         pure algorithm
  Ids.java                   NBT keys, mod id, item id

common/src/test/java/dev/invsize/core/  (JUnit 5)

fabric/src/main/java/dev/invsize/fabric/
  InvSizeFabric.java         entrypoints, config load, lifecycle
  InvSizeClient.java         client cache + packet receivers
  InventoryAccess.java       static helpers: unlocked slot count, isLocked
  net/RowsPayload.java, net/SyncPayload.java
  mixin/InventoryMixin.java
  mixin/InventoryMenuMixin.java
  mixin/InventoryScreenMixin.java
  mixin/SlotMixin.java
  mixin/ChestMenuMixin.java
  item/ExpansionItem.java
  command/InvSizeCommand.java
  api/InventorySizeApiImpl.java

forge/src/main/java/dev/invsize/forge/   (mirror of fabric, Forge APIs)
```

## Task 1: Gradle skeleton

**Files:** `settings.gradle`, `build.gradle`, `gradle.properties` in `common/`,
`fabric/`, `forge/`; `build.sh`.

**Interfaces:** Produces `./build.sh test` (runs `common` tests) and `./build.sh fabric`
/ `./build.sh forge` (produces a jar).

- [ ] Create the three Gradle builds; `common` is `java-library` with JUnit 5 and
      `compileOnly com.google.code.gson:gson:2.10.1`.
- [ ] Fabric build applies `fabric-loom` 1.6, `officialMojangMappings()`, adds
      `../common/src/main/java` as a source dir.
- [ ] Forge build applies ForgeGradle 6 with `officialMappings`, same source dir.
- [ ] Verify: `./build.sh test` prints `BUILD SUCCESSFUL`; both loader projects resolve
      Minecraft (`./build.sh fabric --dry-run`).

## Task 2: Config

**Files:** `SizeConfig.java`, `SizeConfigJson.java`, test.

**Interfaces:**
- `SizeConfig(Mode mode, int baseRows, int maxRows, int warnRows, int loudWarnRows, ShrinkPolicy shrinkPolicy, int expansionItemRows, boolean allowScrollableGui, boolean showLockedSlots)`
- `static SizeConfig defaults()`
- `SizeConfig validated()` throws `IllegalArgumentException` on `maxRows < 1`, `baseRows < 0`, `baseRows > maxRows`, `warnRows < 1`, `loudWarnRows < warnRows`.
- `SizeConfigJson.read(Path)` returns defaults if the file is missing; `write(Path, SizeConfig)`.
- `boolean allowsRules()` / `boolean allowsGrants()` derived from `mode`.

- [ ] Test: unknown field tolerated, missing field defaulted, `mode` parsed case-insensitively, invalid values rejected.
- [ ] Test: round-trip write/read.
- [ ] Implement, run `./build.sh test`.

## Task 3: Rules and resolver

**Files:** `PredicateSpec.java`, `SizeRule.java`, `RuleSet.java`, `PlayerFacts.java`, `SizeService.java`, tests.

**Interfaces:**
- `sealed interface PredicateSpec permits Advancement, XpLevel, Scoreboard, Playtime, DimensionVisited, ItemObtained, Custom` with records `Advancement(String id)`, `XpLevel(int level)`, `Scoreboard(String objective, int min)`, `Playtime(long ticks)`, `DimensionVisited(String dimension)`, `ItemObtained(String item)`, `Custom(String flag)`.
- `record SizeRule(String id, PredicateSpec when, int rows)`.
- `interface PlayerFacts { boolean hasAdvancement(String id); int xpLevel(); int scoreboard(String objective); long playtimeTicks(); boolean visitedDimension(String id); boolean obtainedItem(String id); boolean hasFlag(String flag); }`
- `SizeService.rowsFor(PlayerSizeState, PlayerFacts)` = `min(maxRows, baseRows + rulesBonus + state.grantedRows())`, rules only when `config.allowsRules()`.
- `SizeService.warningFor(int rows)` → `NONE | WARN | LOUD`.

- [ ] Test: each predicate type triggers only when satisfied.
- [ ] Test: additive rules, `fixed` mode ignores rules, `growth` mode ignores rules, `combined` honours both.
- [ ] Test: result never exceeds `maxRows`, never negative.
- [ ] Test: warning thresholds are inclusive on the lower bound.

## Task 4: Player state and persistence

**Files:** `PlayerSizeState.java`, `Ids.java`, test.

**Interfaces:**
- `PlayerSizeState` with `int grantedRows()`, `PlayerSizeState withGrantedRows(int)`, `void addFlag(String)`, `boolean hasFlag(String)`, `void markVisited(String dimension)`, `void markObtained(String item)`, `boolean visited(String)`, `boolean obtained(String)`.
- `String toJson()` / `static PlayerSizeState fromJson(String)` (Gson, tolerant of unknown/missing fields).
- `Ids.STATE_TAG = "invsize:state"`.

- [ ] Test: JSON round-trip, empty string → empty state, corrupt JSON → empty state (never throws).
- [ ] Test: grant is additive and saturating at `Integer.MAX_VALUE`.

## Task 5: Shrink planner

**Files:** `ShrinkPlan.java`, `ShrinkPlanner.java`, test.

**Interfaces:**
- `record ShrinkPlan(List<Move> moves, List<Integer> drops)` with `record Move(int from, int to)`.
- `ShrinkPlanner.plan(boolean[] occupied, int newSlotCount)`.

- [ ] Test: items in removed slots move into free slots below the new size, lowest free first.
- [ ] Test: surplus items are dropped, never silently discarded from the plan.
- [ ] Test: no-op when nothing is occupied above the boundary.

## Task 6: Fabric bootstrap and sync

**Files:** `InvSizeFabric.java`, `InvSizeClient.java`, `net/RowsPayload.java`, `net/SyncPayload.java`, `InventoryAccess.java`, `fabric.mod.json`.

**Interfaces:**
- `InventoryAccess.unlockedRows(Player)` reads server state (server side) or the client cache (client side); `InventoryAccess.isLocked(Player, int slotIndex)`.
- Packets: `invsize:rows` (varint rows) and `invsize:config` (maxRows, showLockedSlots, warnRows, loudWarnRows, allowScrollableGui).
- `InventorySizeApiImpl.addRows(ServerPlayer, int)`.

- [ ] Send config + rows on join, respawn and dimension change.
- [ ] Verify: two clients see their own rows; a client cannot change its own rows.

## Task 7: Inventory mixins

**Files:** `mixin/InventoryMixin.java`, `mixin/SlotMixin.java`, `invsize.mixins.json`.

**Interfaces:** the inventory list is allocated at `maxRows * 9 + 9`; `getFreeSlot`,
`removeItem` and the added `canPlaceItem` respect `InventoryAccess.isLocked`.

- [ ] Test in a dev client: pick up items with 3 unlocked rows, confirm none land in row 4+.
- [ ] Test: hopper pointing at a locked slot inserts nothing.

## Task 8: Inventory menu and screen

**Files:** `mixin/InventoryMenuMixin.java`, `mixin/InventoryScreenMixin.java`.

- [ ] Add slots for every row up to `maxRows`, shift vanilla slots by the unlocked
      height, set `imageHeight` accordingly.
- [ ] Render: vanilla top (`0,0,176,84`), one `0,84,176,18` strip per extra row, then
      vanilla bottom (`0,84,176,82`).
- [ ] Scroll when the screen exceeds the window height and `allowScrollableGui`.
- [ ] Verify visually: 3 → 6 rows with no overlap, label and hotbar aligned.

## Task 9: Item, commands, API

**Files:** `item/ExpansionItem.java`, `command/InvSizeCommand.java`, `api/InventorySizeApiImpl.java`, resources `assets/invsize/lang/en_us.json`, `assets/invsize/models/item/inventory_expansion.json`.

- [ ] `/invsize get|set|add|info|reload` with permission level 2.
- [ ] Item grants `expansionItemRows`, refuses at `maxRows` without consuming.
- [ ] `InventorySizeApi.addRows` callable from other mods.

## Task 10: Chest and crafting screens

**Files:** `mixin/ChestMenuMixin.java`, `mixin/CraftingMenuMixin.java`,
`mixin/ContainerScreenMixin.java`.

- [ ] Player inventory rows extended in both menus, GUI height adjusted, extra rows
      rendered with the same strip technique.
- [ ] Verify: open a chest, move items into an unlocked row, close, reopen.

## Task 11: Forge port

**Files:** everything under `forge/src/main/java/dev/invsize/forge/`.

- [ ] Mirror Tasks 6-10 using `SimpleChannel`, `RegisterCommandsEvent`,
      `DeferredRegister`, `@Mod`.
- [ ] Verify: `./build.sh forge` produces a jar that loads on Forge 47.2.0.

## Task 12: Documentation and build verification

- [ ] `README.md`: install, config reference, datapack rule format, API usage, warnings.
- [ ] `./build.sh all` green; jars listed with sizes.
