# ArcaneCodex UX/UI Audit & Fix Plan

## Context

`wiki.md` describes many systems (Knowledge Altar, Smithing enchanting, Chisel, Waystones, Wayfinder Pages/Tome, teleport items). Code review surfaces ~20 player-facing UX issues: silent failures, item-loss risk, hidden costs, clobbered feedback, placeholder content shipped to players. Goal: rank issues by player pain × fix cost, then propose targeted fixes that match the existing action-bar / GUI patterns already in the plugin.

Scope is **UX/game-design**, not code quality. Fixes reuse existing infra: `player.sendActionBar`, `MenuItems` placeholders, `TeleportManager.cooldowns()`, `GuiManager`, `ConfigManager`.

---

## Findings (grouped by severity)

### S1 — Item loss & silent failures (highest player pain)

**P1. Knowledge Altar drops input items at feet on close** — [KnowledgeAltarListener.java:303-305](src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java#L303-L305)
Full inventory + close GUI = items dropped at feet. Risk in caves, water, PvP.
**Fix:** Try `player.getInventory().addItem` first; for overflow, hold in a per-player return queue and re-attempt on next inventory tick or next altar open. If queue non-empty, action-bar warn `"Inventory full — items waiting at altar"`. Same pattern for crafted-book overflow at [KnowledgeAltarListener.java:579-581](src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java#L579-L581).

**P2. Silent permission denial in Smithing flow** — [SmithingTableListener.java:110, :148](src/main/java/com/arcanecodex/listeners/SmithingTableListener.java#L110)
No `arcanecodex.use` → preview returns null, player sees nothing.
**Fix:** Action-bar `"You lack the knowledge to enchant here"` once per session per table interaction (debounce via `cooldowns().isReady`).

**P3. ~~Experiment ritual two-click confirm~~ — DROPPED per user.** Risk is the intended feel; pre-confirm would soften it. Odds display still happens via P7 (chisel durability lore) and via odds shown in existing experiment UI text.

### S2 — Hidden state / cost surprises

**P4. Unstable Rift Pearl cooldown opaque** — [TeleportItemListener.java:53-55](src/main/java/com/arcanecodex/listeners/TeleportItemListener.java#L53-L55)
`"The rift is still unstable"` — no remaining time.
**Fix:** Read remaining ms from `cooldowns()`, format `"Rift unstable — Xm Ys"`. Pattern reusable for any cooldown'd teleport item.

**P5. Waystone travel consumes Catalyst with no preview** — `WaystoneInteractListener` / `WaystoneSelectGUI`
Click destination → Catalyst gone. No "X Catalyst will be spent" lore.
**Fix:** Add Catalyst-cost line to each waystone item's lore in [WaystoneSelectGUI.java:58-61](src/main/java/com/arcanecodex/gui/WaystoneSelectGUI.java#L58-L61). For destinations charging > 1, optional shift-click confirm.

**P6. Smithing missing-catalyst error shows raw material id** — [SmithingTableListener.java:311-313](src/main/java/com/arcanecodex/listeners/SmithingTableListener.java#L311-L313)
`"Missing Tier Gem: lapis_block"`
**Fix:** Pretty-print via existing item-display helper (or simple `Material → friendly name` map). Same treatment at [SmithingTableListener.java:319](src/main/java/com/arcanecodex/listeners/SmithingTableListener.java#L319) for missing essence.

**P7. Chisel durability cost hidden until break** — [ChiselListener.java:212-224](src/main/java/com/arcanecodex/listeners/ChiselListener.java#L212-L224)
Player learns chisel cost = removed-enchant level only when it shatters.
**Fix:** Lore line on chisel item: `"Cost: 1 durability per enchant level"`. In Chisel GUI per-enchant entry, append `"-N durability"`.

### S3 — Discoverability / new-player onboarding

**P8. Ender Link shipped as functional-looking placeholder** — [TeleportItemListener.java:78-81](src/main/java/com/arcanecodex/listeners/TeleportItemListener.java#L78-L81)
Item exists in `/codex give *` and recipes; player obtains it, tries it, dead.
**Fix:** Either (a) gate behind `arcanecodex.admin` until functional and remove from default give-all, or (b) brand it `[WIP]` in display name + lore `"Coming soon — currently inert"`. Recommend (a).

**P9. No first-time tutorial pointer** — `/codex help` exists but unsigned-pointed-to
**Fix:** On first Codex open per player (track via PDC flag), inject a one-time chat hint: `"New here? Run /codex help for the basics."` Kill flag after first open.

**P10. Codex unknown-enchant runes randomize per page render** — [CodexGUI.java:299-305](src/main/java/com/arcanecodex/codex/CodexGUI.java#L299-L305)
Player can't recognize same unknown enchant across visits.
**Fix:** Seed glyph generation by enchantment key, not random. Pure presentation change; hint stays the same.

### S4 — Inconsistencies / minor friction

**P11. Current waystone slot is clickable-but-noop** — [WaystoneSelectGUI.java:54-65](src/main/java/com/arcanecodex/gui/WaystoneSelectGUI.java#L54-L65)
Stamped `"noop"`, click yields error.
**Fix:** In click handler, ignore `noop` stamps silently (no error message). Lore already says "you are already here" — that's enough.

**P12. ~~Channel damage-grace window~~ — DROPPED per user.** Hard-cancel on first hit is intentional; preserves PvP/mob-fight stakes during channel.

**P13. Wayfinder Tome 8-page cap silent until full**
**Fix:** When opening tome via lectern stitch flow, action-bar `"Tome: N/8 pages"` so player sees fill state before adding.

**P14. Action-bar reliance for critical errors**
Action bar is shared; teleport / enchant errors get clobbered by hunger/XP bars.
**Fix:** For terminal errors (item destroyed, channel cancelled, ritual failed) **also** emit a single chat line. For success/progress, action bar is fine.

**P15. Chisel GUI cancel closes inventory entirely** — [ChiselGUI.java](src/main/java/com/arcanecodex/gui/ChiselGUI.java)
**Fix:** Cancel button could re-open the chisel main menu instead of closing — only close on explicit X. Lower priority.

---

## Recommended approach

Ship in three batches matching severity. Each batch is independently mergeable.

**Batch A (S1 — item loss):** P1, P2. Touches `KnowledgeAltarListener`, `SmithingTableListener`. Add a `PendingItemReturn` map (player UUID → queued ItemStack list) drained on next inventory-open / altar-open. P3 dropped.

**Batch B (S2 — cost transparency):** P4, P5, P6, P7. Mostly lore + format-string changes. Pretty-name helper goes in `ui/` package alongside `MenuItems`.

**Batch C (S3+S4):** P8 (gate Ender Link), P9 (first-open hint), P10 (deterministic runes), P11 (noop click swallow), P13 (tome page count), P14 (chat fallback for terminal errors), P15 (chisel cancel re-opens menu). P12 dropped.

## Critical files

- [src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java](src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java) — item return queue
- [src/main/java/com/arcanecodex/listeners/SmithingTableListener.java](src/main/java/com/arcanecodex/listeners/SmithingTableListener.java) — perm error, pretty-name catalyst messages
- [src/main/java/com/arcanecodex/listeners/ChiselListener.java](src/main/java/com/arcanecodex/listeners/ChiselListener.java) — durability lore
- [src/main/java/com/arcanecodex/listeners/TeleportItemListener.java](src/main/java/com/arcanecodex/listeners/TeleportItemListener.java) — cooldown remaining, Ender Link gate
- [src/main/java/com/arcanecodex/gui/WaystoneSelectGUI.java](src/main/java/com/arcanecodex/gui/WaystoneSelectGUI.java) — Catalyst cost lore, noop click swallow
- [src/main/java/com/arcanecodex/gui/ChiselGUI.java](src/main/java/com/arcanecodex/gui/ChiselGUI.java) — cancel re-open
- [src/main/java/com/arcanecodex/codex/CodexGUI.java](src/main/java/com/arcanecodex/codex/CodexGUI.java) — deterministic rune seed, first-open hint
- [src/main/java/com/arcanecodex/teleport/TeleportManager.java](src/main/java/com/arcanecodex/teleport/TeleportManager.java) — `remainingMs` accessor for cooldown display
- [src/main/java/com/arcanecodex/items/ArcaneItems.java](src/main/java/com/arcanecodex/items/ArcaneItems.java) — Ender Link gating, lore changes
- [src/main/resources/config.yml](src/main/resources/config.yml) — give-all blacklist for WIP items

## Reusable infra found

- `player.sendActionBar(Component.text(...))` — already universal feedback path
- `TeleportManager.cooldowns()` — has `isReady`/`set`; add `remainingMs(player, key)`
- `MenuItems.placeholder/statusItem` — for tome page-count display
- `ConfigManager` — central toggle home for new options
- `GuiManager` — for re-opening Chisel cancel target

## Verification

For each batch, build with `./gradlew build`, drop jar into Paper test server, then walk the touched flow:

- **A1:** Fill inventory, run experiment success+fail and chisel, verify items return on next inventory open instead of dropping
- **A2:** Test player without `arcanecodex.use` opens Smithing Table, verify action-bar error
- **B4:** Spam Unstable Rift Pearl, verify cooldown shows mm:ss
- **B5–B7:** Visual lore checks on waystone menu, chisel item, smithing error messages
- **C8:** New player can no longer obtain Ender Link via `/codex give *`
- **C9:** Reset Codex PDC flag, open Codex first time → chat hint appears once
- **C10:** Open Codex twice on same unknown enchant — runes match across opens
- **C11:** Click current waystone in select GUI — no error spam
- **C13:** Open tome stitch flow — page count `N/8` appears
- **C14:** Trigger ritual failure — chat line present alongside action bar
- **C15:** Open Chisel, click cancel — returns to chisel main menu (only X closes)
