# Plan 2: The Runeforge — Composable Enchantment Crafting

## Philosophy
Enchanting should be a **crafting system**, not a gambling system. Just as players combine ingredients at a crafting table to make items, they should combine **rune components** at a Runeforge to craft specific enchantments. The randomness is replaced by recipe knowledge and material gathering.

---

## Problems Addressed

| Problem | How This Plan Solves It |
|---------|------------------------|
| Enchanting table is pure RNG | Rune recipes are deterministic — same inputs always produce same output |
| Villager trading is the real meta | Runeforge is cheaper and faster once you know the recipes |
| Rerolling via wooden items | No rerolling — crafting is deterministic |
| "Too Expensive" anvil cap | Anvil only used for repairs; Runeforge handles all enchanting |
| Mending is mandatory / OP | Mending requires rare rune components, self-balancing |
| Useless enchantments | All enchantments require effort to craft; none are "junk rolls" |
| Grindstone is all-or-nothing | Runeforge can extract individual runes back from items |
| Bookshelf setup is tedious | No bookshelves needed — Runeforge is self-contained |
| XP grinding is tedious | XP is not the primary cost — materials are |
| No enchantment catalog | Recipe book integration shows discovered rune recipes |

---

## Core Mechanic: Runes and the Runeforge

### Rune Components

Three categories of rune materials, each gathered differently:

**1. Rune Shards (Base Material)**
- Crafted by smelting **lapis lazuli ore** in a blast furnace → produces **Raw Rune Shards**
- Raw Rune Shards are then "charged" by exposing them to specific conditions:
  - **Fire Rune Shard**: Throw raw shard into lava (survives, transforms)
  - **Water Rune Shard**: Throw raw shard into water during rain
  - **Earth Rune Shard**: Bury raw shard under farmland with crops above (takes 1 Minecraft day)
  - **Air Rune Shard**: Place raw shard on top of a fully charged End Rod during a thunderstorm
  - **Soul Rune Shard**: Raw shard placed on soul soil in the Nether (takes 1 Minecraft day)
  - **Ender Rune Shard**: Raw shard placed in an End gateway (transforms on teleport)

**2. Essence Dust (Modifier Material)**
- Obtained by grinding enchanted items in the **grindstone** — instead of XP, the grindstone now produces **Essence Dust** matching the enchantments that were on the item
- Different enchantments produce different colored dust
- Higher-level enchantments produce more dust
- This gives enchanted loot from structures a new purpose: it's crafting material

**3. Binding Agents (Tier Gates)**
- **Copper Binding** (Tier I enchantments): Copper ingot + slime ball
- **Iron Binding** (Tier II enchantments): Iron ingot + blaze powder
- **Gold Binding** (Tier III enchantments): Gold ingot + ghast tear
- **Diamond Binding** (Tier IV enchantments): Diamond + echo shard
- **Netherite Binding** (Tier V enchantments): Netherite scrap + nether star fragment

### The Runeforge Block

- Crafted from: 4 deepslate bricks + 2 amethyst blocks + 1 anvil + 1 enchanting table + 1 copper block
- Custom 5-slot crafting interface:
  ```
  [Rune Shard] [Essence Dust] [Rune Shard]
        [Binding Agent]
          [Target Item / Book]
  ```
- Recipes are discovered through experimentation (try combinations) or found as **Rune Recipes** in structure loot
- Discovered recipes appear in a recipe-book-style UI for future reference

### Example Recipes

```
Sharpness I:
  Fire Shard + Combat Essence + Fire Shard + Copper Binding + [Sword/Axe/Book]

Sharpness IV:
  Fire Shard + Combat Essence x4 + Fire Shard + Diamond Binding + [Sword/Axe/Book]

Protection III:
  Earth Shard + Defense Essence x3 + Earth Shard + Gold Binding + [Armor/Book]

Mending I:
  Soul Shard + Ender Essence x2 + Soul Shard + Diamond Binding + [Any/Book]

Efficiency V:
  Air Shard + Mining Essence x5 + Air Shard + Netherite Binding + [Tool/Book]

Silk Touch:
  Earth Shard + Mining Essence x3 + Earth Shard + Gold Binding + [Tool/Book]

Fortune III:
  Earth Shard + Mining Essence x3 + Ender Shard + Diamond Binding + [Tool/Book]

Fire Aspect II:
  Fire Shard + Combat Essence x2 + Fire Shard + Iron Binding + [Sword/Book]

Lunge I (1.21.11):
  Air Shard + Combat Essence + Air Shard + Copper Binding + [Spear/Book]
```

### Recipe Discovery

Players can discover recipes in three ways:
1. **Experimentation**: Try combinations at the Runeforge. Invalid combos return materials. Near-misses give a hint ("The runes resonate but the binding is too weak" = wrong binding tier).
2. **Loot Recipes**: Rune Recipe scrolls found in structure chests, matching the structure's theme:
   - Desert temples: Fire-based enchantments
   - Ocean monuments: Water/Aqua-based enchantments
   - Bastions: Soul-based enchantments
   - End cities: Ender-based enchantments
3. **Villager Scholar**: A new villager profession (uses the Runeforge as workstation). Sells recipe scrolls for emeralds. Cannot sell the enchantments themselves — only the knowledge.

---

## The Enchanting Table's New Role

The enchanting table is NOT removed. Instead, it becomes the **"quick and dirty"** option:
- Still works as vanilla with RNG
- But now only offers Tier I-II enchantments (basic stuff)
- Useful for early game when you haven't built a Runeforge yet
- Useful for quickly enchanting disposable gear
- Bookshelves increase the ODDS of getting good rolls but still cap at Tier II

This preserves the enchanting table as a stepping stone without it competing with the Runeforge.

---

## Rune Extraction (Reverse Enchanting)

The Runeforge has a secondary mode: **Extraction**
- Place an enchanted item in the bottom slot with an empty book
- The Runeforge separates one enchantment from the item onto the book
- Costs 1 Binding Agent of the appropriate tier
- The item keeps all other enchantments
- This replaces the grindstone's all-or-nothing approach for targeted disenchanting

The grindstone retains its role but now produces **Essence Dust** instead of XP, making it the material recycling station.

---

## Anvil Rework

The anvil's role is simplified:
- **Repairs only**: Anvil is used for repairing items with materials (diamond sword + diamonds)
- **Renaming**: Still works as before
- **No enchantment combining**: The Runeforge handles all enchantment application
- **Prior work penalty removed**: Since the anvil no longer handles enchantments, the penalty is unnecessary. Repair costs are flat based on item material.
- **Anvil durability increased**: Anvils last ~100 uses instead of ~25

---

## Material Economy

### Why This Self-Balances

- **Mending is expensive** because it requires Soul Shards (Nether time-gated) + Ender Essence (End grindstone items) + Diamond Binding. You earn it through progression, not luck.
- **Basic enchantments are cheap**: Sharpness I requires overworld materials only. New players can enchant gear quickly.
- **Enchanted loot from structures has value**: Every enchanted item you find is worth grinding into Essence Dust. Finding a Sharpness V sword in an End city is exciting because it yields 5x Combat Essence.
- **No XP grinding**: The primary costs are materials, not levels. XP is still used for the enchanting table's early-game role and for anvil repairs.
- **Gold finally has a use**: Gold Binding is required for Tier III enchantments, giving gold a meaningful mid-game purpose beyond powered rails and bartering.

---

## Progression Flow

```
Early Game
├── Mine lapis → smelt into Raw Rune Shards
├── Charge shards using available elements (fire, water, earth)
├── Use enchanting table for quick Tier I-II enchants
├── Grind found enchanted items → Essence Dust stockpile
└── Experiment at Runeforge → discover basic recipes

Mid Game
├── Explore structures → find Rune Recipe scrolls
├── Access Soul Shards (Nether) and Gold Binding
├── Craft Tier III enchantments at Runeforge
├── Extract unwanted enchantments from loot → targeted recycling
└── Enchanting table becomes obsolete (by design)

Late Game
├── Access Ender Shards (End) and Diamond/Netherite Binding
├── Craft Tier IV-V enchantments
├── Mending, Fortune III, max-level enchantments available
├── Full recipe book unlocked through exploration + experimentation
└── Rune extraction lets you freely rearrange enchantments
```

---

## Technical Implementation (Paper 1.21.11)

### Custom Items
- Rune Shards (6 types): Custom items via custom model data on amethyst shards
- Essence Dust (categorized): Custom items via custom model data on glowstone dust
- Binding Agents (5 tiers): Custom items via custom model data on blaze powder
- Rune Recipe scrolls: Custom items via custom model data on paper

### Custom Block
- Runeforge: Interaction entity + armor stand display on top of a lodestone or similar unused block
- Custom crafting GUI using chest-based inventory with click handlers

### Events Used
- `PrepareItemEnchantEvent` — limit enchanting table to Tier I-II
- `PrepareGrindstoneEvent` — produce Essence Dust items instead of XP
- `InventoryClickEvent` — Runeforge crafting logic
- `PlayerInteractEvent` — Rune Shard charging (throwing into lava, placing on soul soil, etc.)
- Loot table modification via API — add Rune Recipes to structure loot
- Paper Registry API — modify enchantment table weights to limit to Tier I-II

### Recipe Storage
- Discovered recipes stored per-player in PersistentDataContainer
- Recipe definitions loaded from config YAML files (server admins can add/modify recipes)
- Recipe book integration via custom GUI that mirrors vanilla recipe book UX

### Rune Shard Charging
- `BlockPlaceEvent` / `PlayerDropItemEvent` — detect when shards are placed in valid charging conditions
- Scheduled tasks for time-gated charging (earth, soul)
- `EntityDamageEvent` — detect shard entity entering lava
- Custom entity tracking for environmental transformation

---

## Configuration Options

Server admins can configure:
- Recipe ingredients and costs
- Which structures contain which recipes
- Enchanting table tier cap (default: II)
- Extraction binding cost
- Charging times for time-gated shards
- Whether to enable/disable the experimentation discovery system
- Custom recipes for modded or custom enchantments
