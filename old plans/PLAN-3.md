# Plan 3: The Slotforge — Dungeons-Inspired Enchantment Slots

## Philosophy
Take the best idea from Minecraft Dungeons — **enchantment slots with choices** — and adapt it for Java Edition survival. Every item has slots. Every slot offers options. The player always chooses. RNG determines what's *available*, not what you *get*. Combine this with a complete anvil overhaul and enchantment rebalance.

---

## Problems Addressed

| Problem | How This Plan Solves It |
|---------|------------------------|
| Enchanting table is pure RNG | RNG selects options per slot; player always makes the final choice |
| Villager trading is the real meta | Slot system is more engaging and flexible than buying books |
| Rerolling via wooden items | Built-in reroll mechanic using lapis, no throwaway items |
| "Too Expensive" anvil cap | Prior work penalty completely removed |
| Mending is mandatory / OP | Mending is a passive enchantment, not a slot enchantment — competes with other passives |
| Useless enchantments | Enchantments grouped by slot type; Bane of Arthropods competes only with other damage types |
| Grindstone is all-or-nothing | Grindstone clears individual slots |
| Bookshelf setup is tedious | Bookshelves increase number of choices per slot, not power level |
| Partial information / hidden enchantments | All options fully visible before committing |
| No skill component | Slot allocation is a meaningful strategic decision |

---

## Core Mechanic: Enchantment Slots

### How Slots Work

Every enchantable item has **2-4 enchantment slots** based on material tier:

| Material | Slots | Notes |
|----------|-------|-------|
| Leather / Wood / Stone | 2 | Basic gear, quick to enchant |
| Iron / Chain | 3 | Standard gear |
| Diamond | 3 | Same as iron but higher-tier enchantments available |
| Netherite | 4 | Best gear, most customization |
| Gold | 3 + 1 passive | Gold's niche: bonus passive slot |
| Turtle Shell | 3 | Matches diamond tier |
| Spear (wood) | 2 | New 1.21.11 weapon |
| Spear (iron+) | 3 | Tiered spear slots |

### Slot Types

Each slot has a **type** that determines which enchantments can go in it:

1. **Core Slot** (always slot 1): The item's primary enchantment category
   - Swords/Axes/Maces/Spears: Damage enchantments (Sharpness, Smite, Bane of Arthropods, Density, Breach)
   - Pickaxes/Shovels/Hoes: Efficiency/Fortune/Silk Touch
   - Armor: Protection variants
   - Bows: Power/Flame/Punch
   - Crossbows: Quick Charge/Multishot/Piercing

2. **Utility Slot** (slots 2-3): Secondary enchantments
   - Weapons: Fire Aspect, Knockback, Looting, Sweeping Edge, Lunge
   - Tools: Unbreaking, Fortune (if not in core), Silk Touch (if not in core)
   - Armor: Unbreaking, Thorns, Depth Strider/Frost Walker, Feather Falling, Soul Speed, Swift Sneak
   - Bows: Infinity, Unbreaking

3. **Passive Slot** (slot 4, Netherite/Gold only): Meta enchantments
   - Mending, Unbreaking III, Curse of Vanishing (risk/reward in PvP contexts)

### The Enchanting Table Experience

When a player places an item in the enchanting table:

1. Each slot displays **2-3 enchantment options** (based on bookshelves: 0 shelves = 2 options, 8+ shelves = 3 options)
2. All options are **fully visible** with their levels — no hidden enchantments
3. The player selects ONE enchantment per slot
4. Cost is shown per-slot: each slot costs XP + lapis independently
5. Players can fill some slots now and return later for others
6. **Reroll button**: Spend 1 lapis to reroll ONE slot's options (not the whole table)

Example enchanting a Diamond Sword with 15 bookshelves:

```
Slot 1 (Core - pick one):
  [A] Sharpness IV     — 15 XP, 2 lapis
  [B] Smite V          — 15 XP, 2 lapis
  [C] Bane of Arthropods V — 12 XP, 2 lapis

Slot 2 (Utility - pick one):
  [A] Fire Aspect II   — 10 XP, 1 lapis
  [B] Looting III      — 12 XP, 2 lapis
  [C] Sweeping Edge III — 10 XP, 1 lapis

Slot 3 (Utility - pick one):
  [A] Knockback II     — 8 XP, 1 lapis
  [B] Unbreaking III   — 10 XP, 1 lapis
  [C] Fire Aspect I    — 5 XP, 1 lapis

[Reroll Slot 1: 1 lapis] [Reroll Slot 2: 1 lapis] [Reroll Slot 3: 1 lapis]
[Enchant Selected]       [Total: 35 XP, 5 lapis]
```

### Bookshelves Matter Differently

Bookshelves no longer gate enchantment *level* — they gate **choice breadth**:

| Bookshelves | Options per slot | Max enchantment level |
|-------------|------------------|-----------------------|
| 0 | 2 | II |
| 1-7 | 2 | III |
| 8-14 | 3 | IV |
| 15 | 3 | V |

More bookshelves = more options to choose from = better odds of seeing what you want.

---

## Anvil Overhaul

### No More Prior Work Penalty

The entire prior work penalty system is removed. Anvil costs are calculated purely from:
- The **enchantments being combined** (each enchantment has a fixed anvil cost)
- The **repair materials used** (fixed cost per material)

### Flat Cost Table

| Operation | Cost |
|-----------|------|
| Repair with materials | 3-8 levels (based on material tier) |
| Apply enchanted book | Book's enchantment level x 2 |
| Combine two items | Sum of enchantment levels being merged |
| Rename | 1 level |

### Maximum Operation Cost: 60 levels
High but never impossible. No exponential scaling. No hidden penalties.

### Anvil Durability
Anvils now last 50 uses (up from ~25). Visual degradation is purely cosmetic until breaking.

---

## Grindstone Rework

The grindstone becomes a **slot management tool**:

- Place an enchanted item in the grindstone
- UI shows each filled slot with its enchantment
- Click a specific slot to clear it (removes that enchantment, returns 40% of its XP cost)
- Click "Clear All" to strip everything (returns 60% total — bonus for bulk)
- Cleared slots can be re-enchanted at the enchanting table
- **Clearing a slot does NOT affect other slots**

---

## Enchantment Rebalancing

### The Bane of Arthropods Problem
In the slot system, Bane of Arthropods only competes with Sharpness and Smite in the **Core slot**. It's no longer a wasted random roll — it's a deliberate choice. To make it a viable choice:
- Bane of Arthropods now also grants **+1 Looting against arthropods** per level (spiders drop more string/eyes, silverfish drop iron nuggets)
- This makes BoA the "farming" choice: less raw damage, more drops

### Protection Variants
Since armor has a Core slot that offers Protection choices:
- Each protection variant now has a **secondary passive effect**:
  - Fire Protection: Reduces fire tick duration by 15% per level
  - Blast Protection: Reduces explosion knockback by 25% per level (existing) + 5% blast damage to nearby mobs reflected
  - Projectile Protection: 5% chance per level to deflect projectiles entirely
- These passives make specialized protection a genuine strategic choice, not a strictly worse option

### Mending
- Mending is a **Passive Slot enchantment** — only Netherite and Gold items have passive slots
- This means diamond gear CANNOT have Mending (it's strong but mortal)
- Netherite gear can have Mending but it uses the passive slot, competing with Unbreaking III
- Gold gear's bonus passive slot makes it the only material that can have both Mending AND another passive
- This creates a genuine material choice: Diamond (3 strong slots, no Mending) vs Netherite (4 slots with Mending but sacrificing a passive) vs Gold (3 slots + Mending + passive, but low durability)

### Knockback
- Knockback reworked: Level I is a short stagger (minimal knockback), Level II is current knockback distance
- Players who want the stagger without the distance now have an option

### Thorns
- Moved to a Utility slot so it competes with other defensive options
- No longer damages the wearer's armor (the slot cost IS the trade-off)
- Damage: flat 2/3/4 per level (not random)

---

## Enchanted Books in the New System

Enchanted books still exist and work with the anvil, but their role changes:
- Books apply their enchantment to a **specific slot** (the first compatible empty slot)
- If all compatible slots are full, the book cannot be applied
- Books can override a filled slot if the player confirms (replacing the existing enchantment)
- Villager librarians still sell books, but the slot system makes the enchanting table competitive:
  - Table: multiple options, one cost, immediate
  - Villager: specific enchantment, emerald cost, requires finding the right villager
  - Both are viable depending on what you need

---

## Progression Flow

```
Early Game
├── Craft enchanting table (no bookshelves)
├── 2 options per slot, max level II
├── Iron gear with 3 slots → decent enchantments quickly
├── Grindstone to recycle unwanted choices
└── Gold armor as "Mending candidate" if found

Mid Game
├── Build bookshelf collection (8+)
├── 3 options per slot, max level IV
├── Diamond gear with 3 fully customized slots
├── Anvil for applying specific books from exploration
└── Strategic slot choices become meaningful

Late Game
├── Full 15 bookshelves → max level V, 3 options
├── Netherite gear with 4 slots including Passive
├── Mending vs Unbreaking III decision in passive slot
├── Gold items for niche builds (Mending + Unbreaking combo)
└── Reroll individual slots cheaply to min-max
```

---

## Technical Implementation (Paper 1.21.11)

### Data Model
- Each item stores slot data in PersistentDataContainer:
  - `slots: [{type: "core", enchantment: "sharpness:4"}, {type: "utility", enchantment: "fire_aspect:2"}, ...]`
  - `max_slots: 3`
- Actual vanilla enchantments are applied to the item normally (for compatibility with vanilla mechanics)
- Slot metadata is used for UI and rule enforcement only

### Custom Enchanting Table UI
- `PrepareItemEnchantEvent` — cancel vanilla behavior
- Open custom chest-based GUI showing slots and options
- `InventoryClickEvent` — handle slot selection, rerolling, confirmation
- `EnchantItemEvent` — apply selected enchantments via API

### Slot Option Generation
- Options generated using weighted random from enchantment pool for that slot type
- Weights pulled from Paper's Registry API (respects data-driven enchantment definitions)
- Player seed used for consistency until a reroll is performed

### Grindstone UI
- `PrepareGrindstoneEvent` — cancel vanilla, open custom GUI
- Show per-slot enchantments with individual remove buttons
- Calculate and display XP return per slot

### Anvil
- `PrepareAnvilEvent` — override cost calculation with flat table
- Remove "Too Expensive" check entirely
- Implement slot-aware book application

### Compatibility
- Vanilla enchantments are still applied to items normally under the hood
- Other plugins that check for enchantments via Bukkit API will still work
- The slot system is an overlay that enforces rules at enchantment time, not a replacement for the enchantment data format

---

## Configuration Options

```yaml
slots:
  leather: 2
  iron: 3
  diamond: 3
  netherite: 4
  gold: 3    # + 1 passive (hardcoded)

bookshelves:
  options_breakpoints: [0, 8, 15]  # 2, 3, 3 options
  level_breakpoints: [0, 1, 8, 15] # II, III, IV, V max

reroll:
  cost_lapis: 1
  cost_xp: 0

anvil:
  max_cost: 60
  durability: 50

grindstone:
  xp_return_single: 0.4
  xp_return_all: 0.6

mending:
  require_passive_slot: true  # false = any slot (vanilla behavior)
```
