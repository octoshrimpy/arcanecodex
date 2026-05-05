# Plan 1: The Scholar's Path — Knowledge-Gated Deterministic Enchanting

## Philosophy
Enchanting should feel like mastering a craft, not pulling a slot machine lever. Players **learn** enchantments through exploration and study, then apply them deterministically. The enchanting table becomes a workshop, not a casino.

---

## Problems Addressed

| Problem | How This Plan Solves It |
|---------|------------------------|
| Enchanting table is pure RNG | Learned enchantments are applied deterministically |
| Villager trading is the real meta | Enchanting table becomes the best method once knowledge is built up |
| Rerolling via wooden items | No rerolling needed — you pick what you want from what you've learned |
| "Too Expensive" anvil cap | Anvil rework: linear scaling replaces exponential prior work penalty |
| Mending is mandatory / OP | Mending split into tiers, gated behind late-game knowledge |
| Useless enchantments (Bane of Arthropods) | Rebalanced or merged into parent enchantments |
| No in-game enchantment catalog | The Codex IS the catalog — it shows everything you've learned and haven't |
| Grindstone is all-or-nothing | Grindstone reworked to allow selective disenchanting |
| Bookshelf placement is fragile | Chiseled bookshelves replace standard ones with more flexible placement |
| Enchantment conflicts are opaque | Codex shows compatibility rules; UI prevents invalid combinations |

---

## Core Mechanic: The Enchanter's Codex

### Discovery
- A new item: **Enchanter's Codex** (craftable: book + lapis block + amethyst shard)
- The Codex is a personal progression tracker — it records which enchantments the player has "mastered"
- Players start knowing only the most basic enchantments: Unbreaking I, Sharpness I, Protection I, Efficiency I

### Learning New Enchantments
Enchantments are learned through multiple methods, all tied to gameplay rather than RNG:

1. **Studying Enchanted Items** — Place an enchanted item (found in loot chests, mob drops, fishing) into a new block: the **Study Table** (crafted from bookshelf + copper block + amethyst). The item is consumed, and the player learns one of its enchantments permanently. Higher-level enchantments require studying multiple items of increasing tier.

2. **Exploration Scrolls** — Enchantment Scrolls generate in structure loot tables (strongholds, ancient cities, trial chambers, end cities). Each scroll teaches a specific enchantment. Rare enchantments only appear in harder structures:
   - **Overworld structures** (villages, mineshafts, temples): Basic enchantments (levels I-II)
   - **Nether structures** (bastions, fortresses): Mid-tier enchantments (levels II-III), fire-related enchantments
   - **End structures** (end cities, end ships): Top-tier enchantments (levels IV-V), Mending
   - **Trial Chambers**: Mace enchantments, combat specializations
   - **Ancient Cities**: Curse knowledge, Soul Speed, Swift Sneak

3. **Experimentation** — The Study Table has a secondary mode where players combine two known enchantments to attempt to "derive" a related one. For example, knowing Sharpness III + Fire Aspect I might unlock Smite III. This gives players who prefer crafting/experimentation a non-exploration path.

### Applying Enchantments

The enchanting table UI is completely overhauled:
- Left panel: list of all enchantments the player has learned (from their Codex)
- Right panel: the item to enchant, with compatible enchantments highlighted
- Players **select** which enchantments to apply
- Cost is XP + lapis, scaling with enchantment power (but always visible before committing)
- Bookshelves still matter: they gate the **maximum level** of enchantment you can apply, not what's available

### Chiseled Bookshelf Integration
- Standard bookshelves are replaced by **chiseled bookshelves** for enchanting power
- Placing enchanted books into chiseled bookshelves grants a **power bonus** for that enchantment's school (combat, utility, protection, etc.)
- This gives players a reason to keep and organize enchanted books
- Placement rules are relaxed: any chiseled bookshelf within 4 blocks of the table counts

---

## Anvil Rework

### Prior Work Penalty Replacement
- The exponential prior work penalty is **removed**
- Replaced with a **flat fee per operation**: each anvil use costs a base amount + a modifier based on the enchantments involved
- No item ever becomes "Too Expensive" — costs scale linearly and are always shown
- Maximum cost per operation capped at 50 levels (high but never impossible)

### Selective Repair
- Anvil gains a new mode: **Disenchant Slot**
- Place an enchanted item + grindstone dust (new item from grinding cobblestone) to remove a single chosen enchantment
- Returns a fraction of the XP invested

---

## Grindstone Rework

- Grindstone UI now shows each enchantment on the item individually
- Players can select which enchantments to remove and which to keep
- Removing enchantments returns 50% of XP cost as experience orbs
- Removing all enchantments returns 75% (bonus for full strip)
- Grindstone also **resets the anvil work counter** on the item

---

## Enchantment Rebalancing

### Bane of Arthropods
- Merged into Smite as a secondary effect: Smite now deals bonus damage to all non-player hostile mobs (undead get the most, arthropods get a slowness debuff)
- Bane of Arthropods removed as a separate enchantment

### Protection Variants
- Protection, Fire Protection, Blast Protection, Projectile Protection are **no longer mutually exclusive**
- Instead, each armor piece has a **protection budget** of 5 points
- Protection IV costs 4 points; specialized protections cost 2 points each
- Players can mix and match within the budget (e.g., Protection II + Fire Protection II = 4 points)

### Mending
- Split into two tiers:
  - **Mending I**: Repairs 1 durability per 4 XP (slower than current). Learned from overworld exploration.
  - **Mending II**: Repairs 1 durability per 2 XP (current rate). Requires End exploration to learn.
- Mending and Infinity remain incompatible (bows force a meaningful choice)

### Thorns
- No longer damages the wearer's armor durability
- Instead, Thorns has a durability cost only when it activates (not on every hit received)
- Thorns damage scales better: I=1, II=2, III=4 (currently random 1-4)

### Knockback
- Reworked: instead of always pushing enemies away, Knockback now pushes enemies in the **direction the player is moving**
- Sprinting forward = push away (current behavior)
- Standing still = short stagger (no knockback)
- Moving backward = pull toward player
- This makes Knockback a skill-based enchantment

---

## Progression Flow

```
Early Game (Overworld)
├── Craft Study Table + Codex
├── Study found enchanted items → learn basics
├── Explore villages, mineshafts → find Scrolls for Tier I-II
└── Enchanting table with 0-8 bookshelves → apply learned enchants

Mid Game (Nether)
├── Explore bastions, fortresses → find Tier II-III Scrolls
├── Fire-related enchantments unlocked
├── Experiment at Study Table → derive new enchantments
└── Enchanting table with 8-15 bookshelves → apply mid-tier enchants

Late Game (End + Ancient Cities)
├── End cities → Tier IV-V Scrolls, Mending II
├── Ancient Cities → Soul Speed, Swift Sneak, Curses
├── Full bookshelf setup → apply any learned enchantment
└── Codex nearly complete → mastery over the system
```

---

## Technical Implementation (Paper 1.21.11)

### Data Storage
- Player Codex data stored via PersistentDataContainer on the player
- Each learned enchantment stored as a namespaced key with the max learned level

### Custom Blocks/Items
- **Study Table**: Custom block using note block + item frame display entity trick, or furniture via interaction entities
- **Enchanter's Codex**: Custom item with persistent data
- **Enchantment Scrolls**: Custom items added to vanilla loot tables via LootTable API

### Events Used
- `PrepareItemEnchantEvent` — override the enchanting table UI offers based on player's Codex
- `EnchantItemEvent` — apply the player-selected enchantments at the calculated cost
- `PrepareAnvilEvent` — implement linear cost scaling, remove "Too Expensive"
- `PrepareGrindstoneEvent` — implement selective disenchanting
- `PlayerInteractEvent` — Study Table interactions
- Paper's Registry API — modify enchantment weights, exclusivity tags, supported items

### Custom UI
- Enchanting table replaced with a custom inventory GUI (chest-based menu)
- Study Table uses a custom GUI for the experimentation system
- Codex opens as a book-style GUI showing all enchantments and their learned/unlearned status

---

## Compatibility & Vanilla Feel

- No new ores, dimensions, or mobs required
- Uses existing vanilla structures for scroll placement
- Progression mirrors vanilla's overworld → nether → end flow
- Enchantment names and effects stay familiar
- Players who join mid-game can catch up by studying items others have discarded
- Server admins can configure: which enchantments are learnable, scroll rarity, XP costs
