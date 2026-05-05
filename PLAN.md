# ArcaneCodex — Merged Plan

## Context

This plan consolidates three sources:

- **PLAN.md** (52k, current master) — enchantment-determinism system: Templates, Codex, Knowledge Altar, Transmutation, Material Traits, Essence Dust, Sacrifice Rituals. **Largely implemented** (28 advancements bundled, all listeners, GUIs and managers exist; recent uncommitted edits across [src/main/java/com/arcanecodex/](src/main/java/com/arcanecodex/) reflect ongoing polish).
- **`old plans/PLAN-1..5.md`** — earlier iterations (Study Table, Runeforge, Slotforge, raw Templates, Essence Altar). Their useful spirit already absorbed into PLAN.md. Treated as historical context only.
- **`replan/`** — **canonical fresh direction.** Introduces (a) a teleportation subsystem with anchor classification and control-based balance, (b) a craftable **Catalyst** item used as universal magic fuel, and (c) a universal recipe grammar `Fuel + [Memory, Effect] + [Anchor, Instruction]` applicable to both teleport and existing rituals.

User-confirmed decisions:

1. Rename existing tier-gating "Catalyst Materials" → **Tier Gems** (Lapis/Amethyst/Emerald/Diamond/Nether-Star Tier Gem). Frees the word "Catalyst" for the replan consumable.
2. **Full grammar refactor** — universal `Fuel + [Memory, Effect] + [Anchor, Instruction]` shape applies to teleport recipes *and* existing Knowledge Altar rituals. Rituals get retro-fitted.
3. Skip `replan/Core visual identity.txt` — out of scope.

Goal of this change: bolt on the replan teleportation subsystem and re-shape ritual recipes around one consistent grammar, without breaking the already-implemented enchanting flow.

---

## 1. Universal Crafting Grammar

All recipes from this point forward conform to:

```
Fuel  +  [Memory | Effect]  +  [Anchor | Instruction]
```

Slot semantics (canonical glossary — used in all future recipe configs):

| Slot | Role | Example items |
|------|------|---------------|
| **Fuel** | Drives the magic. Consumed. | Catalyst, Soul Catalyst, XP Bottle |
| **Memory** | What is being recorded/retained. | Amethyst Shard, Amethyst Dust, Lapis, Echo Shard |
| **Effect** | What kind of magic it is. | Blaze Powder (fire), Copper (lightning), Prismarine (water), Sculk (vibration) |
| **Anchor** | Where the magic sticks. Five categories below. | Lodestone, Waystone, Bone, Name Tag |
| **Instruction** | What the magic does, written down. | Paper, Book, Spell Page, Map |

Hard rule: **Ender Pearl is movement, not anchor.** Bones/Skulls are body anchors, separate from soul anchors (Echo Shard).

### Anchor classification (chatting.md)

Used by UI groupings, lore tags, and recipe validation:

| Category | Items | Purpose |
|----------|-------|---------|
| **IDENTITY** | Name Tag, Banner, Armor Trim, Banner Pattern | Who owns the magic |
| **INSTRUCTION** | Paper, Book, Spell Page, Map | What the magic does |
| **BODY** | Bone, Skull, Wither Skull | Physical-remains link |
| **SOUL** | Echo Shard, Recovery Compass, Soul Link | Death/restoration link |
| **PLACE** | Lodestone, Waystone, Beacon, Conduit, Respawn Anchor | Fixed world location |
| **ROUTE** | Compass, Lodestone Compass, Bound Page, Wayfinder Tome, Recall Crystal | Path between places |

---

## 2. Naming Refactor: Catalyst → Tier Gem

PLAN.md's "Catalyst Materials" tier-gate becomes **Tier Gems** with no mechanical change:

| Old name | New name | Max enchant level |
|----------|----------|-------------------|
| Lapis Lazuli | Lapis Tier Gem (item) | I |
| Lapis Block | Lapis Tier Gem (block) | II |
| Amethyst Block | Amethyst Tier Gem | III |
| Emerald Block | Emerald Tier Gem | IV |
| Diamond Block | Diamond Tier Gem | V |
| Nether Star Fragment | Nether-Star Tier Gem | Mending II only |

Implementation = string/key rename only. Item identifiers stay `arcanecodex:tier_gem_<material>` (was `*_catalyst_*`). Update `config.yml` `catalysts:` key → `tier_gems:`. No recipe shape change.

---

## 3. Catalyst Economy (replan: Core balance rule.txt)

### Base chain (universal magic fuel)

```
Amethyst Shard (Grindstone) → 2 Amethyst Dust
Ender Pearl + Brown Mushroom + Sugar → Fermented Pearl
2 Amethyst Dust + 1 Fermented Pearl → 4 Catalyst   [base teleport fuel]
```

Tiered yields by effect ingredient:

| Recipe | Output | Use |
|--------|--------|-----|
| 2 Amethyst Dust + Fermented Pearl | 4 **Catalyst** | Default |
| 2 Amethyst Dust + Fermented Pearl + Chorus Fruit | 6 Catalyst | End-progression efficiency |
| 4 Amethyst Dust + Fermented Pearl + Ghast Tear | 8 Catalyst | Nether-progression efficiency |
| 4 Amethyst Dust + Fermented Pearl + **Echo Shard** | 8 **Soul Catalyst** | Death-only fuel |
| 4 Amethyst Dust + Fermented Pearl + **Wither Skull** | 8 Soul Catalyst | Death-only fuel |

**Hard rule:** Echo Shard / Wither Skull paths produce *Soul Catalyst only*. Soul Catalyst is accepted only by death-linked recipes (Death's Reach, future soul-rituals). Prevents Echo/Wither from becoming the universal optimal fuel.

### New items

- `arcanecodex:amethyst_dust` (Glowstone Dust base, purple lore) — Memory ingredient.
- `arcanecodex:fermented_pearl` (Ender Pearl base, custom CMD/lore) — intermediate.
- `arcanecodex:catalyst` (Blaze Powder base, custom CMD) — universal Fuel.
- `arcanecodex:soul_catalyst` (Blaze Powder base, dark variant) — Death Fuel.

---

## 4. Teleportation Subsystem (replan: Core balance rule.txt)

**Master balance rule:** *teleport cost scales with how much control the player has.* Cheap = constrained destination; expensive = arbitrary destination.

### Items, recipes, behavior

| # | Item | Recipe | Destination | Cost class | Channel | Notes |
|---|------|--------|-------------|------------|---------|-------|
| 1 | **Recall Crystal** | 4 Redstone + 4 Amethyst Dust + 1 Catalyst | Last origin Waystone | Low / single-use | 8 s | Damage cancels. No durability — single use only. Same dimension. |
| 2 | **Wayfinder Tome** (shell) | Book + 2 Feathers + 2 Paper + 2 Amethyst Dust + 1 Catalyst | one bound Waystone per page | Medium / few uses | 4 s | Pages are charges. Tome holds max 8 pages. Tome itself is not consumed. |
| 2a | **Wayfinder Page** | Paper + Feather + Amethyst Dust + Catalyst | (bound by shift-RClick on Waystone) | Page is consumed on use | — | Bound page = "charge". |
| 3 | **Warpstone** | 4 Amethyst Shards + 2 Ender Pearls + 2 Catalyst | Any *discovered* Waystone | Medium-high / single | 10 s | Pick destination from list. Damage cancels. |
| 4 | **Waystone** (block) | 4 Amethyst Blocks + 2 Ender Pearls + 2 Catalyst + 1 Lodestone | Waystone-to-Waystone | Setup expensive, use cheap | — | Player must stand on/adjacent. Optional 1 Catalyst per cross-waystone hop (config `waystones.travel_cost`). |
| 5 | **Ender Link** | 4 Ender Pearls + 4 Paper + 1 Catalyst | Player → player | High / single | request | Consent required, 30 s timeout. Consumed only on accept. |
| 5a | (Charged Ender Link, optional) | Ender Link + Catalyst | Cross-dimensional | Higher | — | Off by default; config gate. |
| 6 | **Soul Link** | 4 Bones + 2 Paper + 2 Amethyst Dust + 1 Catalyst | (binds to Waystone) | Preparation | — | Must shift-RClick a Waystone to bind soul. On death, records grave. Expires 30–60 min or grave-opened. **One active link at a time.** |
| 7 | **Death's Reach** | 4 Bones + 2 Ender Pearls + 2 **Soul Catalyst** + 1 Echo Shard *(or 1 Wither Skull)* | Linked deathpoint | High / single | 12 s | Requires active Soul Link. Consumes both Death's Reach and Soul Link on use. Damage cancels. Inert if grave already opened. |
| 8 | **Coordinate Rift** | 1 Lodestone Compass + 2 Ender Pearls + 1 Eye of Ender + 4 Catalyst + 1 Paper | Typed exact coords | Very high / rare | 15 s | Same dimension default. Cooldown 10–30 min. Cost = 8 Catalyst base + 1 per 1000 blocks. Blocked: inside blocks, lava, void, claims. |
| 9 | **Unstable Rift Pearl** | 4 Chorus Fruit + 2 Ender Pearls + 2 Catalyst + 1 Fermented Pearl | Random safe coords | High / occasional | — | 2,000–8,000 block range from caster (configurable). Same dim. 10 min cooldown. Cheaper than #8 because no control. |

### Cost-class summary (the design ladder)

| Method | Frequency | Cost shape |
|--------|-----------|-----------|
| Waystone → Waystone | Often | Setup is the cost |
| Recall Crystal | One-time defensive | Cheap |
| Wayfinder Tome page | Few times | Medium per page |
| Warpstone | One-time flexible | Medium-high |
| Ender Link | One-time, social | High, consent-gated |
| Death's Reach + Soul Link | One-time recovery | High, pre-prepared |
| Unstable Rift Pearl | Occasional explore | High, low-control |
| Coordinate Rift | Rare, surgical | Very high |

### Waystone behavior

- Place block; player must trigger discovery (interact while standing on top) to add to personal known list.
- Discovery is per-player. "Discovered Waystones" list is what Warpstone & Wayfinder bindings can target.
- Optional `waystones.public` flag per stone (owner-toggle): public stones auto-discover for all players who walk near.
- Travel between two Waystones is free by default; `waystones.travel_cost: 1` enables 1 Catalyst per hop.
- Cannot teleport into protected/claim zones unless owner-allowed (integrate with claim plugin if present, otherwise no-op).

---

## 5. Anchor / Crafting-Grammar UI

`/codex anchors` opens a read-only reference GUI (chest layout, 5 columns):

```
| IDENTITY | INSTRUCTION | BODY/SOUL | PLACE | ROUTE |
|  Name    | Paper       | Bone      | Lode  | Comp  |
|  Trim    | Book        | Skull     | Way   | LComp |
|  Banner  | Map         | Echo      | Beac  | Page  |
|  Pattern | Spell Page  | Wither    | Cond  | Tome  |
|          |             | Soul Lk   | Resp  | Recl  |
```

Plus a secondary "Crafting Grammar" board (same `/codex anchors` GUI, second tab):

```
| FUEL    | MEMORY  | EFFECT   | ANCHOR  | INSTR  |
| Catalyst| Amethyst| Blaze Pwd| Lode    | Paper  |
| Soul-C  | Lapis   | Copper   | Way     | Book   |
| XP Btl  | Echo    | Prism    | Bone    | Map    |
```

This is documentation-as-UI; recipes still live in `derivations.yml` / new `recipes_teleport.yml`. The GUI just teaches the grammar.

---

## 6. Knowledge Altar Refit (Grammar Compliance)

The existing four ritual modes (STUDY, EXPERIMENT, ITEM_STUDY, BOOK_CRAFT) keep their flow but their *recipes* are re-expressed in grammar terms in [src/main/resources/derivations.yml](src/main/resources/derivations.yml):

| Ritual | Grammar |
|--------|---------|
| Template Absorption (STUDY) | XP Bottle (Fuel) + Template (Instruction) + nothing else | unchanged behaviour, semantic re-tag |
| Experimentation (EXPERIMENT) | XP Bottle (Fuel) + 2× Essence Dust (Memory+Effect) + Spell Page (Instruction) | currently 2× Essence Dust only — adds Fuel + Instruction slots |
| Item Study (ITEM_STUDY) | XP Bottle (Fuel) + Enchanted Item (Memory+Effect) | tag-only |
| Book Crafting (BOOK_CRAFT) | Tier Gem (Fuel) + Essence Dust (Effect) + Book (Instruction) | rename only (was Catalyst) |

Concretely: experimentation becomes *cheaper to attempt* but *requires Spell Page intermediate*. Spell Page recipe: `Paper + Lapis + Amethyst Dust → Spell Page`. This puts experimentation behind one extra crafting step and lets the same Spell Page item later be reused for the Spells subsystem (Phase B).

The Sacrifice cost (max-hearts + XP) is unchanged. `SacrificeManager.java` stays.

---

## 7. Phased Rollout

Order matters — earlier phases unblock later ones.

### Phase A — Naming refactor + Catalyst economy (low risk)

1. Rename `Catalyst Materials` → `Tier Gems` (item IDs, config keys, lore strings, advancement criteria).
2. Add Amethyst Dust, Fermented Pearl, Catalyst, Soul Catalyst items.
3. Add Grindstone behavior: Amethyst Shard → 2 Amethyst Dust (extends existing [GrindstoneListener.java](src/main/java/com/arcanecodex/listeners/GrindstoneListener.java) — currently strips enchanted items into Essence Dust; add second branch).
4. Add Catalyst recipes (5 variants per the table above).
5. Add `recipes_economy.yml` resource for these recipes.

### Phase B — Teleportation subsystem (the heart of replan)

1. New package `com.arcanecodex.teleport`:
   - `WaystoneBlockHandler.java` — block-place, block-break, right-click discovery, persistent waystone registry (PDC on world).
   - `WaystoneRegistry.java` — global `Map<Location, WaystoneData>`; per-player `Set<UUID>` of discovered.
   - `TeleportManager.java` — channel timer, damage-cancel, dimension/coord validation, cooldowns.
   - `TeleportItemFactory.java` — factory for the 9 items.
   - `SoulLinkManager.java` — listens `PlayerDeathEvent`, records grave loc on linked players, expires links.
2. New listeners:
   - `TeleportItemListener.java` — right-click handlers for items #1, #3, #5, #7, #8, #9.
   - `WayfinderTomeListener.java` — shift-RClick to bind page, RClick to consume page.
   - `WaystoneInteractListener.java` — block interactions, discovery, hop UI (chest GUI list of discovered stones).
3. New GUI: `WaystoneSelectGUI.java` — for Warpstone target picker and Waystone-to-Waystone hop.
4. New config block in [config.yml](src/main/resources/config.yml):
   ```yaml
   teleport:
     channel_seconds: { recall: 8, warpstone: 10, deaths_reach: 12, coord_rift: 15 }
     coord_rift: { base_cost: 8, per_1000_blocks: 1, cooldown_minutes: 20, cross_dimension: false }
     unstable_rift: { min_range: 2000, max_range: 8000, cooldown_minutes: 10 }
     soul_link: { expiry_minutes: 45 }
     waystones: { travel_cost: 0, public_default: false }
     ender_link: { request_timeout_seconds: 30, charged_cross_dim: false }
   ```
5. Recipes for all 9 items in `recipes_teleport.yml`.

### Phase C — Knowledge Altar grammar refit (touches existing implementation)

1. Add `Spell Page` item (`arcanecodex:spell_page`) and recipe.
2. Update [KnowledgeAltarGUI.java](src/main/java/com/arcanecodex/gui/KnowledgeAltarGUI.java) and [KnowledgeAltarListener.java](src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java): EXPERIMENT mode now requires XP Bottle (Fuel slot) + Spell Page (Instruction slot) in addition to two Essence Dust.
3. Update BOOK_CRAFT recipe to consume Tier Gem instead of "Catalyst" (string change only).
4. Update tooltip lore on Altar GUI to label slots Fuel / Memory / Effect / Anchor / Instruction.

### Phase D — Anchor reference GUI

1. New `AnchorReferenceGUI.java` (read-only chest GUI, 5-column anchor board + grammar tab).
2. New `/codex anchors` subcommand in [CodexCommand.java](src/main/java/com/arcanecodex/commands/CodexCommand.java).
3. Reuse [MenuFactory.java](src/main/java/com/arcanecodex/ui/MenuFactory.java) and [SlotLayout.java](src/main/java/com/arcanecodex/ui/SlotLayout.java) — add `ANCHOR_REFERENCE` to `MenuType` enum.

### Phase E — Spells subsystem (deferred — note only)

`replan/Untitled-4.txt` describes spell crafting (fire, lightning, protective field) and richer rituals. Not in this plan's scope. The Spell Page item introduced in Phase C is the future hook. Document and stop.

---

## 8. Critical Files to Modify

Existing — touched by Phases A/C:

- [src/main/resources/config.yml](src/main/resources/config.yml) — rename `catalysts:` → `tier_gems:`; add `teleport:` block; add `economy:` block.
- [src/main/resources/derivations.yml](src/main/resources/derivations.yml) — re-tag inputs/outputs in grammar terms (cosmetic + the Spell Page requirement on experimentation).
- [src/main/java/com/arcanecodex/listeners/GrindstoneListener.java](src/main/java/com/arcanecodex/listeners/GrindstoneListener.java) — add Amethyst-Shard-to-Dust branch.
- [src/main/java/com/arcanecodex/listeners/SmithingTableListener.java](src/main/java/com/arcanecodex/listeners/SmithingTableListener.java) — replace `catalyst` references with `tier_gem`.
- [src/main/java/com/arcanecodex/codex/CodexGUI.java](src/main/java/com/arcanecodex/codex/CodexGUI.java) — same rename.
- [src/main/java/com/arcanecodex/enchanting/EnchantmentRegistry.java](src/main/java/com/arcanecodex/enchanting/EnchantmentRegistry.java) — same rename if `Catalyst` is referenced in metadata.
- [src/main/java/com/arcanecodex/gui/KnowledgeAltarGUI.java](src/main/java/com/arcanecodex/gui/KnowledgeAltarGUI.java) — slot labels + Spell Page wiring.
- [src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java](src/main/java/com/arcanecodex/listeners/KnowledgeAltarListener.java) — EXPERIMENT requires Spell Page + XP Bottle.
- [src/main/java/com/arcanecodex/codex/SacrificeManager.java](src/main/java/com/arcanecodex/codex/SacrificeManager.java) — no change; stays compatible.
- [src/main/java/com/arcanecodex/commands/CodexCommand.java](src/main/java/com/arcanecodex/commands/CodexCommand.java) — add `anchors` subcommand; update `give` to support new economy/teleport items.
- [src/main/resources/plugin.yml](src/main/resources/plugin.yml) — add permissions `arcanecodex.teleport.*`.

Reusable utilities to lean on (avoid re-creating):

- [MaterialLadder.java](src/main/java/com/arcanecodex/transmutation/MaterialLadder.java) — pattern for tier ordering; mirror for Catalyst yield tiers.
- [MenuFactory.java](src/main/java/com/arcanecodex/ui/MenuFactory.java) + [MenuItems.java](src/main/java/com/arcanecodex/ui/MenuItems.java) + [ArcaneMenuHolder.java](src/main/java/com/arcanecodex/ui/ArcaneMenuHolder.java) — every new GUI uses these, never raw `Bukkit.createInventory`.
- [UiSession.java](src/main/java/com/arcanecodex/ui/UiSession.java) / [UiSessionStore.java](src/main/java/com/arcanecodex/ui/UiSessionStore.java) — multi-step interactions (Warpstone target pick, Coordinate Rift coord input).
- `EnchantmentLearnedEvent` and sibling events (in `api/events/`) — model new teleport events on this pattern (`WaystoneDiscoveredEvent`, `TeleportPerformedEvent`, `SoulLinkedEvent`).
- [AdvancementManager.java](src/main/java/com/arcanecodex/advancements/AdvancementManager.java) — add advancements for "first waystone", "soul-linked", "rift coordinate teleport", etc., as JSON in `data/arcanecodex/advancements/`.

---

## 9. New Files to Create

Source (Phase B except where noted):

- `src/main/java/com/arcanecodex/teleport/WaystoneBlockHandler.java`
- `src/main/java/com/arcanecodex/teleport/WaystoneRegistry.java`
- `src/main/java/com/arcanecodex/teleport/WaystoneData.java`
- `src/main/java/com/arcanecodex/teleport/TeleportManager.java`
- `src/main/java/com/arcanecodex/teleport/TeleportItemFactory.java`
- `src/main/java/com/arcanecodex/teleport/SoulLinkManager.java`
- `src/main/java/com/arcanecodex/teleport/CooldownStore.java`
- `src/main/java/com/arcanecodex/listeners/TeleportItemListener.java`
- `src/main/java/com/arcanecodex/listeners/WayfinderTomeListener.java`
- `src/main/java/com/arcanecodex/listeners/WaystoneInteractListener.java`
- `src/main/java/com/arcanecodex/gui/WaystoneSelectGUI.java`
- `src/main/java/com/arcanecodex/gui/CoordinateRiftGUI.java` (anvil-rename-style coordinate input)
- `src/main/java/com/arcanecodex/gui/AnchorReferenceGUI.java` (Phase D)
- `src/main/java/com/arcanecodex/api/events/TeleportPerformedEvent.java`
- `src/main/java/com/arcanecodex/api/events/WaystoneDiscoveredEvent.java`
- `src/main/java/com/arcanecodex/api/events/SoulLinkedEvent.java`

Resources:

- `src/main/resources/recipes_economy.yml` — Catalyst, Soul Catalyst, Amethyst Dust, Fermented Pearl, Spell Page recipes.
- `src/main/resources/recipes_teleport.yml` — the 9 teleport-item recipes.
- `src/main/resources/data/arcanecodex/advancements/waystone_discovered.json`
- `src/main/resources/data/arcanecodex/advancements/soul_linked.json`
- `src/main/resources/data/arcanecodex/advancements/rift_traveler.json` (Coordinate Rift first use)
- `src/main/resources/data/arcanecodex/advancements/anchor_scholar.json` (open Anchor Reference GUI)

---

## 10. Verification

End-to-end smoke tests on the local Paper 1.21.11 server (`server-launch.sh`):

**Phase A:**
- `/codex give @s tier_gem amethyst 1` produces an Amethyst Tier Gem (was Amethyst Block Catalyst); apply Sharpness III template at smithing table — succeeds with new gem.
- Grind one Amethyst Shard at grindstone → 2 Amethyst Dust. Combine 2 Dust + 1 Fermented Pearl → 4 Catalyst. Combine 4 Dust + Pearl + Echo Shard → 8 Soul Catalyst. Verify Soul Catalyst is rejected by non-death recipes.

**Phase B:**
- Craft and place Waystone block; right-click to discover it. Walk away, craft Recall Crystal, right-click to channel for 8 s — return to Waystone.
- Craft Wayfinder Tome, craft 3 pages, bind each to a different Waystone via shift-right-click; right-click tome to teleport — verify page count decrements, tome remains.
- Craft Warpstone, open target picker (chest GUI), select discovered Waystone — channel and teleport.
- Build two Waystones; right-click one to open hop list; pick the other — instant travel. Toggle `waystones.travel_cost: 1` and re-test — verify Catalyst consumed.
- Send Ender Link to second player; second player accepts within 30 s; first player teleports. Test rejection (timeout) — Ender Link preserved.
- Bind Soul Link to Waystone, die in unrelated location, craft Death's Reach, use it — return to deathpoint, both Death's Reach and Soul Link consumed.
- Coordinate Rift: type X/Z, channel 15 s, teleport. Verify cost = 8 + ⌈distance/1000⌉ Catalyst. Try inside-block target — refused.
- Unstable Rift Pearl — verify random landing within configured range, never inside blocks.

**Phase C:**
- Open Knowledge Altar EXPERIMENT mode — verify Spell Page input slot exists. Without Spell Page, attempt fails fast with clear error.
- BOOK_CRAFT consumes Tier Gem (renamed) — verify lore updated.

**Phase D:**
- `/codex anchors` opens 5-column anchor board; second tab shows grammar columns.

**Regression:**
- Existing flow: find Sharpness II template in mineshaft loot → study at Knowledge Altar → craft enchanted book → apply at smithing table. Must still work.
- Transmute iron sword → diamond sword preserves enchantments and durability percent.
- All 28 existing advancements still grant correctly.

---

## 11. Open Questions / Deferred

- **Spell subsystem (Phase E)** — `replan/Untitled-4.txt` ingredient semantics table (Blaze Powder = fire, Copper = lightning, Sculk = vibration, etc.) and basic spell patterns (fire spell, lightning spell, anchored protective field). Out of scope this plan; Spell Page item is the hook.
- **Charged Ender Link** — listed as optional cross-dimensional variant; behind config flag, default off.
- **Public Waystone integration with land-claim plugins** — placeholder no-op until a target plugin is named.
- **Visual identity** — explicitly out of scope per user.
- **Old plans/** — none of the unique survivors (Runeforge, Slotforge, multiblock Essence Altar) are revived. Deliberate.
