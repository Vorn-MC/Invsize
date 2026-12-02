# Inventory Size (Minecraft mod)

- Goal: configurable player inventory size. Modes `fixed`, `dynamic` (datapack advancement rules), `growth` (item/command/API), `combined`. Server-authoritative, per-player state in player NBT.
- Modules: `common/` (pure Java core + JUnit, 31 tests), `shared/` (loader-agnostic mixins + `InventoryAccess`/`Facts`/`PlayerSizeAccess`), `fabric/`, `forge/`. Builds: `./build.sh [test|fabric|forge|all]`.
- Toolchain: JDK 17 at `/opt/jdk17`, Gradle 8.10.2 at `/opt/gradle/gradle-8.10.2`, wrappers generated in each module. Fabric Loom 1.6.12 + MC 1.20.1, Forge 47.2.0 (FG6).
- Central design: inventory is always allocated at `maxRows` (`@ModifyConstant` 36 in `Inventory.<init>`); ungranted rows are locked via `Slot#mayPlace/mayPickup/isActive`. Growing just unlocks → the menu is never rebuilt, so no item desync. Layout is fixed at `maxRows`; locked rows are greyed (`showLockedSlots` default true).
- Defaults: baseRows 3, maxRows 6, warnRows 6, loudWarnRows 9. Warnings never block.
- Mixin gotchas learned the hard way: `@Shadow` does NOT resolve fields inherited from superclasses (`slots` lives in `AbstractContainerMenu`, not `InventoryMenu`). Use `((AbstractContainerMenu)(Object)this).slots` or `@Accessor` mixins. Private fields declared in the target (e.g. `InventoryScreen#xMouse`) still work with `@Shadow`. `Screen#mouseScrolled` is an interface default → add it as a plain method (no `@Override`).
- Client reads its own `config/inventorysize.json` (menu slot count is fixed at player creation), then a hello packet disconnects on `maxRows` mismatch.
- Forge 1.20.1 networking: `NetworkEvent.Context` (not `CustomPayloadEvent`), `CHANNEL.send(target, msg)` arg order, `PacketDistributor.PLAYER.with(() -> player)`.
- Verification: `gradle runServer` works for both loaders in this container (`fabric/run`, `forge/run` need `eula.txt`). Startup self-check `verifyMixinTargets()` force-loads Inventory/Player/Slot/InventoryMenu so mixin failures surface immediately.
- Known gaps: 1.21.x ports not started; other container screens still show 36 vanilla slots; `quickMoveStack` not extended for extra rows; GUI never rendered (no graphical client available).
