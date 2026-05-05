# Plan 4: Enchantment Templates — The Smithing Table Pattern

## Philosophy
Mojang already solved the "how do you get specific upgrades deterministically" problem with **smithing templates** and **armor trims**. This plan applies the exact same pattern to enchantments: physical template items found through exploration, consumed on use, duplicable with materials. No new crafting stations needed — the **smithing table** becomes the enchanting endgame.

---

## Problems Addressed

| Problem | How This Plan Solves It |
|---------|------------------------|
| Enchanting table is pure RNG | Smithing templates are deterministic — you choose exactly what to apply |
| Villager trading is the real meta | Templates found through exploration; no villager dependency |
| Rerolling via wooden items | No rerolling needed — direct application |
| "Too Expensive" anvil cap | Anvil role reduced; smithing table has no work penalty |
| Mending is mandatory / OP | Mending template is the rarest and most expensive to duplicate |
| Useless enchantments | Every enchantment template has equal value — all are exploration rewards |
| XP grinding | Smithing table costs materials, not XP. XP reserved for early-game enchanting table |
| Grindstone is all-or-nothing | New: Chisel tool removes specific enchantments |
| Enchantment conflicts are opaque | Smithing table UI clearly shows conflicts before applying |
| Enchanting feels disconnected from exploration | Templates ARE exploration rewards |

---

## Core Mechanic: Enchantment Templates

### What They Are

**Enchantment Templates** are physical items — like smithing templates — that represent a specific enchantment at a specific level. They look like engraved metal plates with glowing glyphs.

Examples:
- `Enchantment Template: Sharpness IV`
- `Enchantment Template: Mending`
- `Enchantment Template: Protection III`
- `Enchantment Template: Lunge I`

### Where to Find Them

Templates are found as **structure loot**, with each structure type dropping templates that match its theme:

| Structure | Template Pool |
|-----------|--------------|
| Villages / Pillager Outposts | Sharpness I-II, Protection I-II, Efficiency I-II, Unbreaking I |
| Mineshafts / Ruined Portals | Efficiency II-III, Fortune I-II, Silk Touch, Fire Protection I-II |
| Desert Temples / Jungle Temples | Fire Aspect I-II, Blast Protection I-III, Thorns I-II |
| Ocean Monuments | Aqua Affinity, Respiration I-III, Depth Strider I-III, Impaling I-IV |
| Strongholds | Sharpness III-IV, Protection III-IV, Unbreaking II-III |
| Nether Fortresses | Fire Aspect II, Fire Protection III-IV, Soul Speed I-III, Smite III-V |
| Bastions | Protection III-IV, Knockback II, Looting II-III, Piercing IV |
| Trial Chambers | Density I-III, Breach I-IV, Wind Burst I-III, Mace enchantments |
| End Cities | Sharpness V, Protection IV, Efficiency V, Mending, Unbreaking III |
| Ancient Cities | Swift Sneak I-III, Soul Speed III, Curse templates |
| Woodland Mansions | Infinity, Power IV-V, Flame, Punch II |
| Trail Ruins | Fortune III, Luck of the Sea III, Lure III |

### How to Apply Them

Use the **smithing table** — the same block already used for netherite upgrades and armor trims:

```
[Enchantment Template] + [Target Item] + [Catalyst Material]
                              ↓
                    [Enchanted Item]
```

The template is consumed on use (just like smithing templates for trims).

### Catalyst Materials

The catalyst determines the enchantment level cap and acts as a material gate:

| Catalyst | Max Enchantment Level | Availability |
|----------|----------------------|--------------|
| Lapis Lazuli Block | I-II | Easy, early game |
| Amethyst Block | I-III | Mid game |
| Emerald Block | I-IV | Requires trading/mining |
| Diamond Block | I-V | Late game |
| Nether Star Fragment* | Any + Mending | Boss reward |

*Nether Star Fragment: new item. 1 Nether Star crafts into 4 fragments. This means each Wither kill enables 4 high-tier enchantment applications. Mending REQUIRES a Nether Star Fragment as catalyst — always.

### Template Duplication

Like smithing templates, enchantment templates can be duplicated:

```
[Template] + [7 Matching Material] + [1 Diamond]
                    ↓
         [2x Template] (shaped recipe)
```

The "matching material" depends on the enchantment's school:

| School | Duplication Material |
|--------|---------------------|
| Combat (Sharpness, Smite, etc.) | Iron Ingot |
| Protection (all variants) | Copper Ingot |
| Mining (Efficiency, Fortune, Silk Touch) | Redstone |
| Aquatic (Respiration, Depth Strider, etc.) | Prismarine Shard |
| Movement (Soul Speed, Swift Sneak, etc.) | Phantom Membrane |
| Bow/Crossbow (Power, Infinity, etc.) | String |
| Utility (Unbreaking, Looting, Lure, etc.) | Gold Ingot |
| Meta (Mending) | Echo Shard + Nether Star Fragment (expensive!) |

This means:
- Common enchantments are cheap to duplicate (iron + diamond)
- Mending is expensive to duplicate (echo shard + nether star fragment + diamond)
- You still need to FIND the template first through exploration

---

## The Enchanting Table's New Role

The enchanting table is NOT replaced — it becomes the **early game** enchanting method:

- Works exactly as vanilla for **Tier I-II enchantments only**
- Still uses RNG, bookshelves, lapis, XP
- Max possible enchantment from table: Level II of any enchantment
- This means the table is useful for: Unbreaking I-II, Sharpness I-II, Protection I-II, etc.
- Once players start finding templates, the table naturally falls off
- The table remains useful for quickly enchanting throwaway/temporary gear

This mirrors how the crafting table doesn't become obsolete when you get a smithing table — they serve different tiers of the same purpose.

---

## Selective Disenchanting: The Chisel

A new tool: the **Enchantment Chisel**

- Crafted: 2 amethyst shards + 1 copper ingot (cheap, accessible)
- Has 64 durability
- Right-click an enchanted item while holding the Chisel → opens a GUI showing all enchantments on the item
- Select one enchantment to remove
- The enchantment is removed from the item and an **Enchanted Book** with that enchantment drops
- The Chisel loses 1 durability
- This is the upgrade over the grindstone: targeted removal, and you get the enchantment back as a book

The grindstone retains its vanilla role as the "bulk strip + XP refund" option.

---

## Anvil Simplification

### What the Anvil Does Now
1. **Repairs** items with materials (no change)
2. **Renames** items (no change)
3. **Combines** two identical items to merge durability + enchantments (simplified)
4. **Applies enchanted books** (from Chisel extraction or loot)

### Prior Work Penalty
- **Removed entirely**
- Anvil costs are now flat:
  - Repair: 5 levels per operation
  - Rename: 1 level
  - Combine items: 3 levels per enchantment being merged
  - Apply book: 2 levels per enchantment level on the book
- "Too Expensive" is gone. Maximum single operation cost: 50 levels.

---

## Enchantment Rebalancing

### Mending
- Mending template only found in **End Cities** (guaranteed 1 per city, but cities are limited)
- Duplication requires Echo Shard + Nether Star Fragment + Diamond (very expensive)
- Application requires Nether Star Fragment as catalyst
- This makes Mending genuinely late-game and expensive, but not RNG-gated
- Players know exactly what they need to do to get it: beat the dragon, raid End cities, kill Withers

### Bane of Arthropods
- Reworked: now called **"Bane"** and affects all arthropods + grants **Silk Touch behavior on arthropod-related blocks** (cobwebs drop as cobwebs, infested blocks drop the stone variant)
- This makes Bane a utility choice: less damage than Sharpness, but unique functionality

### Infinity vs Mending on Bows
- Restriction removed. Both can coexist.
- Balance maintained by: Infinity template found in Woodland Mansions (rare structure), Mending requires End + Wither materials
- Having both is possible but requires significant investment

### Thorns
- No longer damages wearer's armor
- Flat damage: 1/2/3 per level
- Thorns template found in desert/jungle temples (easy to find, encouraging its use)

### Curses
- Curse templates exist but serve a PvP/adventure map purpose
- Curse of Binding template + Curse of Vanishing template found in Ancient Cities
- Can be applied to enemy gear in PvP via a **Cursed Smithing Table** variant (crafted with soul sand)

---

## Progression Flow

```
Early Game (Overworld Surface)
├── Enchanting table + bookshelves → Tier I-II enchantments (RNG, but low-level)
├── Explore villages, outposts → find basic templates (Sharpness I-II, Protection I-II)
├── Craft Enchantment Chisel for selective disenchanting
├── Smithing table + lapis block catalyst → apply templates
└── Duplicate common templates cheaply (iron + diamond)

Mid Game (Underground + Nether)
├── Explore mineshafts, temples, monuments → mid-tier templates
├── Nether structures → fire enchantments, Smite, Looting
├── Amethyst/Emerald catalysts → apply up to Tier III-IV
├── Enchanting table mostly retired except for disposable gear
└── Template collection grows; duplicates stockpiled

Late Game (End + Bosses)
├── End Cities → Sharpness V, Protection IV, Mending, Unbreaking III
├── Wither kills → Nether Star Fragments for Mending catalyst
├── Diamond block catalysts → apply Tier V enchantments
├── Full gear customization: find → duplicate → apply → swap freely
└── Chisel allows rearranging enchantments between items via books
```

---

## Technical Implementation (Paper 1.21.11)

### Enchantment Templates
- Custom items using custom model data on iron nugget or similar base
- Each template stores its enchantment type and level in PersistentDataContainer
- Added to structure loot tables via LootTable API / data pack integration

### Smithing Table Override
- `PrepareSmithingEvent` or `SmithItemEvent` — detect when template + item + catalyst are placed
- Apply the enchantment to the result item
- Validate compatibility (correct item type, catalyst tier, no conflicts)
- Show conflict warnings in the result slot tooltip

### Enchanting Table Limitation
- Paper Registry API — modify enchantment weights so only Tier I-II enchantments appear
- Or `PrepareItemEnchantEvent` — filter offers to cap at level II

### Enchantment Chisel
- Custom item with durability tracking
- `PlayerInteractEvent` — right-click enchanted item to open selection GUI
- `InventoryClickEvent` — handle enchantment selection
- Create enchanted book item, remove enchantment from source item

### Template Duplication
- Custom crafting recipes registered via Bukkit recipe API
- ShapedRecipe: template + 7 materials + 1 diamond → 2 templates

### Anvil
- `PrepareAnvilEvent` — override cost calculation, remove "Too Expensive"
- Flat cost table loaded from config

### Nether Star Fragments
- Custom item from Nether Star via shapeless recipe (1 star → 4 fragments)
- Used as catalyst validation in smithing table logic

---

## Why This Plan Works

1. **Familiar pattern**: Players already understand smithing templates. Zero learning curve.
2. **Exploration-driven**: Every enchantment requires finding a template first. Exploration IS the progression.
3. **Deterministic**: No gambling. Find template → gather materials → apply. Done.
4. **Self-balancing**: Rare enchantments require rare catalysts and expensive duplication. Common enchantments are cheap.
5. **No new blocks**: Uses existing smithing table, enchanting table, grindstone. Only new items (templates, chisel, fragments).
6. **Vanilla-compatible feel**: Looks and feels like a natural Mojang addition.
7. **Multiplayer-friendly**: Templates are tradeable items. Players can specialize in exploring specific structures and trade templates.

---

## Configuration

```yaml
enchanting_table:
  max_level: 2            # Cap enchanting table output
  enabled: true           # Set false to disable entirely

templates:
  duplication_diamond_cost: 1
  duplication_material_count: 7
  mending_requires_nether_star: true

catalysts:
  lapis_block_max_level: 2
  amethyst_block_max_level: 3
  emerald_block_max_level: 4
  diamond_block_max_level: 5

chisel:
  durability: 64
  returns_book: true      # false = enchantment is destroyed

anvil:
  max_cost: 50
  repair_cost: 5
  rename_cost: 1
  per_enchantment_cost: 3
  per_book_level_cost: 2
```
