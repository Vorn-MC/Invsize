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
- Extra rows are appended to *every* menu by `AbstractContainerMenuMixin` (hooks `addSlot`, triggers on the hotbar slot with container index 8) and rendered by `AbstractContainerScreenMixin` + `client/InventoryBand` (blits the vanilla texture row at v=84, then the bottom border at v=160).
- Do NOT shift `topPos` on container screens to re-centre: `ContainerScreen#renderBg` recomputes its own `(width-imageWidth)/2`/`(height-imageHeight)/2`, so slots would move without the panel. Only `InventoryScreen` gets custom layout (vanilla top anchoring keeps the recipe-book button over the panel).
- `InventoryMenu#quickMoveStack` is overridden to cover the extra range; vanilla container menus (ChestMenu etc.) route shift-clicks through `moveItemStackTo`, so extras are picked up automatically once the slots exist.
- `ServerPlayerMixin#restoreFrom` copies `PlayerSizeState` (`copy()`) so purchased rows survive death.
- In-game verification loop: Xvfb `:99`, `./gradlew runClient --args="--quickPlaySingleplayer dev --width 1280 --height 1000"`, xdotool clicks + `import`/`convert` screenshots; measure layout deterministically with `convert shot.png -crop 1x800+X+Y txt:-` and group colour runs (slot 0x8B8B8B, panel 0xC6C6C6) instead of eyeballing.
- Watch out when debugging "lost items": `clicked()` runs on both sides, so a slot id that lands outside the panel is a silent no-op (`id=-1`) and looks like a vanish. Test commands such as `/clear @s` also delete what you are looking for.
- Known gaps: 1.21.x ports not started; only 1.20.1 (Fabric + Forge) built.
