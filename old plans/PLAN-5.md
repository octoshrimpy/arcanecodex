# Plan 5: The Essence Altar — Ritual Infrastructure Enchanting

## Philosophy
Enchanting should feel like **building something powerful**, not clicking a UI. Inspired by Thaumcraft's infusion altar and Botania's mana infrastructure, this plan replaces table-based enchanting with a **multiblock ritual system**. Players build physical altar structures in the world, place ingredients on pedestals, and perform enchanting rituals. The "enchanting table" becomes a large, visible, meaningful build — not a single block you spam-click.

---

## Problems Addressed

| Problem | How This Plan Solves It |
|---------|------------------------|
| Enchanting table is pure RNG | Rituals have specific recipes — same setup = same result |
| Enchanting feels like a chore | Rituals are a visual, interactive, spatial experience |
| Villager trading is the real meta | Altar system is more engaging and self-sufficient |
| Rerolling via wooden items | No rerolling — recipes are deterministic |
| "Too Expensive" anvil cap | Anvil replaced by altar for enchanting; prior work penalty gone |
| Mending is mandatory / OP | Mending requires the most elaborate ritual setup |
| Useless enchantments | Every enchantment has a unique ritual; effort always feels worthwhile |
| Bookshelf setup is tedious/fragile | Altar structure replaces bookshelves; more interesting to build |
| No skill component | Spatial arrangement, timing, and ingredient selection require player knowledge |
| XP grinding | Rituals cost materials and essence, not XP |
| Grindstone is all-or-nothing | Disenchanting ritual extracts specific enchantments |

---

## Core Mechanic: The Enchanting Altar

### The Structure

The Enchanting Altar is a multiblock structure built in the world:

```
Top-down view (minimum setup):

        [P]
    [P]     [P]
  [P]  [A]  [P]
    [P]     [P]
        [P]

A = Altar Core (enchanting table on top of a lodestone)
P = Pedestal (end rod on top of a deepslate brick pillar, 2 blocks tall)
```

- **Altar Core**: An enchanting table placed on top of a lodestone. The lodestone provides the "magnetic anchor" for the enchantment.
- **Pedestals**: End rods on deepslate brick pillars. Items are placed on pedestals by right-clicking.
- **Minimum setup**: 4 pedestals (Tier I-II enchantments)
- **Full setup**: 8 pedestals in an octagonal pattern (Tier V enchantments)
- **Candle stabilizers**: Candles placed between pedestals increase success chance and reduce material waste on failure

### Essence Collection

Enchanting rituals require **Essence** — a new fluid-like resource collected in **Essence Jars** (glass bottle + amethyst shard):

| Essence Type | How to Collect | Used For |
|-------------|----------------|----------|
| **Combat Essence** | Kill hostile mobs with a sword while holding an empty Essence Jar. Rare drop (10% per kill, higher for boss mobs) | Weapon enchantments |
| **Vital Essence** | Breed animals while holding an Essence Jar. 1 per breed. | Mending, Unbreaking, healing enchantments |
| **Earth Essence** | Mine ore blocks (any ore) while holding an Essence Jar. 5% per block. | Mining enchantments, protection |
| **Arcane Essence** | Collect XP orbs while holding an Essence Jar. Converts XP to essence (30 XP = 1 essence) | All enchantments (universal but expensive) |
| **Ender Essence** | Kill Endermen or use ender pearls while holding an Essence Jar. Rare. | High-tier enchantments, teleportation-related |
| **Nether Essence** | Collect from Nether environment: bartering with piglins, killing blazes/wither skeletons | Fire enchantments, soul enchantments |

Essence Jars stack to 16 and are consumed during rituals.

### Performing a Ritual

1. **Build the altar** (one-time structure)
2. **Place the target item** on the Altar Core (right-click the enchanting table)
3. **Place ingredients** on pedestals (right-click each pedestal with the required item)
4. **Place Essence Jars** in the altar's essence slots (right-click the lodestone base)
5. **Activate** by right-clicking the Altar Core with a **Wand of Enchanting** (blaze rod + amethyst shard + lapis lazuli)
6. **The ritual plays out** over 5-15 seconds with particle effects, sounds, and item floating animations
7. Ingredients are consumed, enchantment is applied

### Ritual Recipes

Each enchantment has a unique recipe of pedestal ingredients + essence:

```
Sharpness I:
  Pedestals: [Iron Sword] [Flint] [Lapis Lazuli] [Quartz]
  Essence: 2x Combat Essence
  Result: Target item gains Sharpness I

Sharpness V:
  Pedestals: [Diamond Sword] [Flint] [Lapis Block] [Quartz Block] [Blaze Powder] [Glowstone] [Prismarine Shard] [Nether Star Fragment]
  Essence: 8x Combat Essence + 2x Arcane Essence
  Result: Target item gains Sharpness V
  (Requires full 8-pedestal altar)

Protection IV:
  Pedestals: [Diamond Chestplate] [Iron Block] [Obsidian] [Crying Obsidian] [Shield] [Lapis Block]
  Essence: 6x Earth Essence + 2x Combat Essence
  Result: Target armor gains Protection IV
  (Requires 6+ pedestals)

Mending:
  Pedestals: [Golden Apple] [Ghast Tear] [Heart of the Sea] [Totem of Undying] [Echo Shard] [Nether Star Fragment] [Enchanted Golden Apple*] [End Crystal]
  Essence: 4x Vital Essence + 4x Ender Essence + 2x Arcane Essence
  Result: Target item gains Mending
  (Requires full 8-pedestal altar + candle stabilizers)
  * Enchanted golden apple = the "notch apple", intentionally expensive

Efficiency III:
  Pedestals: [Redstone Block] [Gold Ingot] [Sugar] [Blaze Powder]
  Essence: 3x Earth Essence
  Result: Target tool gains Efficiency III

Silk Touch:
  Pedestals: [String] [Slime Block] [Honey Block] [Rabbit Hide]
  Essence: 3x Earth Essence + 1x Arcane Essence
  Result: Target tool gains Silk Touch

Fire Aspect II:
  Pedestals: [Blaze Rod] [Magma Cream] [Fire Charge] [Magma Block] [Blaze Powder] [Lava Bucket]
  Essence: 4x Nether Essence + 2x Combat Essence
  Result: Target weapon gains Fire Aspect II

Lunge I (1.21.11):
  Pedestals: [Feather] [Phantom Membrane] [Sugar] [Firework Rocket]
  Essence: 2x Combat Essence + 1x Arcane Essence
  Result: Target spear gains Lunge I
```

### Ritual Failure

Rituals can fail if:
- Wrong ingredients on pedestals
- Insufficient essence
- Not enough pedestals for the enchantment tier
- Missing candle stabilizers for high-tier enchantments

**Failure consequences** (scaled by tier):
- Tier I-II: Ingredients returned, essence lost. No damage.
- Tier III-IV: 50% of ingredients consumed, essence lost. Altar emits harmful particles (1 heart damage to nearby players).
- Tier V: All ingredients consumed, essence lost. Lightning strikes the altar. Player takes 3 hearts damage. Altar core must be replaced (lodestone shatters).

Candles reduce failure chance: each lit candle within 3 blocks adds +10% stability (max 8 candles = 80% stability bonus). A fully stabilized altar cannot fail due to environmental factors.

---

## Altar Tiers

The altar scales with investment:

| Tier | Pedestals | Candles | Max Enchantment Level | Enchantment Complexity |
|------|-----------|---------|----------------------|----------------------|
| Novice | 4 | 0 | II | Basic enchantments only |
| Adept | 6 | 0-4 | III | Most enchantments |
| Expert | 8 | 0-8 | IV | All enchantments except Mending |
| Master | 8 | 8 (all lit) | V | All enchantments including Mending |

### Altar Upgrades

Optional blocks placed in the structure to modify behavior:

- **Beacon Base** (under the lodestone): Reduces essence cost by 25%
- **Crying Obsidian Ring** (ring around base): Prevents failure damage to the player
- **Amethyst Cluster Crown** (on top of each pedestal): Ingredients have 30% chance to not be consumed
- **Soul Lanterns** (replacing candles): Add +15% stability each instead of +10%

---

## The Enchanting Table's New Role

The enchanting table alone (without the altar structure) still functions as vanilla for **Tier I enchantments only**:
- Maximum level I of any enchantment
- Still RNG-based
- Cheap and fast for disposable gear
- Bookshelves have no effect (they're not part of this system)
- This gives new players immediate access to basic enchanting without building an altar

When the enchanting table is placed on a lodestone with pedestals around it, it transforms into the Altar Core — a visual and mechanical upgrade.

---

## Disenchanting Ritual

A special ritual to remove a specific enchantment:

1. Place the enchanted item on the Altar Core
2. Place an **empty book** on one pedestal
3. Place a **grindstone** on another pedestal (yes, the block itself — it's consumed)
4. Add 2x Arcane Essence
5. Activate → choose which enchantment to extract
6. The enchantment moves to the book; the item keeps all other enchantments
7. Grindstone is consumed (they're cheap to craft)

The vanilla grindstone block retains its normal function when placed normally — it only becomes a ritual ingredient when placed on a pedestal.

---

## Anvil Rework

### Simplified Role
The anvil handles:
- **Repairs** with materials (flat cost: 5 levels)
- **Renaming** (flat cost: 1 level)
- **Combining identical items** to merge enchantments (flat cost: 3 levels per enchantment)
- **Applying enchanted books** extracted from the disenchanting ritual (flat cost: 2 levels per enchantment level)

### No Prior Work Penalty
Removed entirely. Costs are always flat and predictable.

### No "Too Expensive"
Maximum cost per operation: 50 levels. Always possible if you have the levels.

---

## Enchantment Rebalancing

### Mending
The most expensive ritual in the system:
- Requires 8 pedestals, all candle stabilizers, and the rarest ingredients (Enchanted Golden Apple, Totem of Undying, Heart of the Sea, Nether Star Fragment, End Crystal)
- 10 essence total (4 Vital + 4 Ender + 2 Arcane)
- This makes Mending a genuine achievement — you BUILT something to earn it
- No luck involved — just resource gathering and progression

### Bane of Arthropods
- Ritual uses spider-themed ingredients (spider eye, string, fermented spider eye, cobweb)
- Reworked effect: Bane now deals bonus damage to arthropods AND **makes arthropods drop their spawn egg** at a 0.5% chance per level (up to 2.5% at Bane V)
- This makes Bane uniquely valuable: it's the only way to farm spider/silverfish/bee spawn eggs in survival

### Protection Variants
- No longer mutually exclusive
- Each protection type has its own ritual with thematic ingredients:
  - Fire Protection: magma cream, blaze powder, fire charge, fire resistance potion
  - Blast Protection: TNT, gunpowder, firework star, obsidian
  - Projectile Protection: shield, arrow, spectral arrow, tipped arrow
- Budget system: each armor piece holds max 8 "protection points" (Protection IV = 4 points, specialized = 2 points each)

### Thorns
- Ritual uses cactus, sweet berries, pointed dripstone, pufferfish
- No longer damages wearer's armor
- Fixed damage: 2 per level (not random)

### Knockback
- Ritual uses piston, slime block, honey block, wind charge
- Now has directional control: pushes in the direction the player faces, not away from the player

---

## Progression Flow

```
Early Game
├── Enchanting table alone → Tier I enchantments (RNG, basic)
├── Gather materials for altar construction
├── Collect essence from normal gameplay (killing mobs, mining, breeding)
├── Build Novice Altar (4 pedestals) → Tier I-II enchantments
└── Learn basic ritual recipes from a craftable "Ritual Compendium" book

Mid Game
├── Expand to Adept Altar (6 pedestals) → Tier III
├── Add candle stabilizers for reliability
├── Nether exploration for Nether Essence and fire-themed ingredients
├── Ritual ingredient farming becomes a gameplay loop
└── Disenchanting rituals to reconfigure gear

Late Game
├── Full Master Altar (8 pedestals, 8 candles)
├── End exploration for Ender Essence
├── Boss materials for Mending ritual (Nether Star, Heart of the Sea)
├── Altar upgrades (beacon base, amethyst crowns) for efficiency
└── Fully customized gear through deterministic ritual system

Endgame
├── Optimized altar with all upgrades → reduced costs
├── Stockpiled essence → rapid enchanting of new gear
├── Disenchant → re-enchant freely
└── The altar itself becomes a proud centerpiece build
```

---

## Technical Implementation (Paper 1.21.11)

### Multiblock Detection
- `PlayerInteractEvent` on the enchanting table — scan surrounding blocks for valid altar pattern
- Check for: lodestone below, end rods on deepslate pillars in cardinal/diagonal positions
- Cache valid altar structures per-chunk to avoid rescanning every interaction
- `BlockBreakEvent` / `BlockPlaceEvent` — invalidate cache when altar blocks change

### Pedestal Items
- Items placed on pedestals via `PlayerInteractEvent` on end rods
- Visually displayed using `ItemDisplay` entities (1.19.4+ display entities)
- Tracked in a HashMap keyed by pedestal location

### Ritual Execution
- On activation (right-click altar core with Wand):
  1. Read pedestal contents
  2. Read essence jar count from lodestone interaction
  3. Match against recipe database
  4. If match: play animation (particles, sounds, item floating), apply enchantment after delay
  5. If no match: play failure effect, apply failure consequences

### Particle and Sound Effects
- Use Paper's `World.spawnParticle()` for ritual animations
- Enchantment glint particles spiral from pedestals to altar core
- Lightning effect on failure (visual only for low tiers, real lightning for Tier V failure)
- Custom sound sequences using `Player.playSound()` with note block sounds

### Essence System
- Essence Jars: custom items via custom model data on glass bottles
- Collection triggers:
  - `EntityDeathEvent` (Combat Essence)
  - `EntityBreedEvent` (Vital Essence)
  - `BlockBreakEvent` on ores (Earth Essence)
  - `PlayerExpChangeEvent` (Arcane Essence — intercept XP, convert to essence)
  - `EntityDeathEvent` for endermen / `ProjectileLaunchEvent` for ender pearls (Ender Essence)
  - Various Nether events (Nether Essence)

### Recipe Database
- Loaded from YAML config files
- Each recipe defines: pedestal ingredients (unordered set), essence cost, required altar tier, result enchantment
- Server admins can add/modify/remove recipes

### Anvil
- `PrepareAnvilEvent` — flat cost override, remove "Too Expensive"

### Enchanting Table (Solo Mode)
- `PrepareItemEnchantEvent` — if no altar structure detected, limit to Tier I
- If altar structure detected, cancel vanilla enchanting and open ritual mode

### Display Entities
- `ItemDisplay` entities on pedestals for visual item placement
- Removed when items are consumed or ritual completes
- Periodic animation task for floating/rotating effect during rituals

---

## Configuration

```yaml
altar:
  tiers:
    novice:
      pedestals: 4
      max_level: 2
    adept:
      pedestals: 6
      max_level: 3
    expert:
      pedestals: 8
      max_level: 4
    master:
      pedestals: 8
      candles_required: 8
      max_level: 5

  upgrades:
    beacon_base_discount: 0.25
    crying_obsidian_prevents_damage: true
    amethyst_crown_save_chance: 0.30
    soul_lantern_stability: 0.15

  failure:
    tier_1_2: "return_ingredients"
    tier_3_4: "consume_half"
    tier_5: "consume_all_lightning"

essence:
  combat_drop_chance: 0.10
  vital_per_breed: 1
  earth_drop_chance: 0.05
  arcane_xp_cost: 30
  ender_drop_chance: 0.08
  nether_drop_chance: 0.10

enchanting_table_solo:
  max_level: 1
  enabled: true

anvil:
  max_cost: 50
  prior_work_penalty: false
  repair_cost: 5
  rename_cost: 1
```

---

## Why This Plan is Different

This is the only plan that makes enchanting a **spatial, visual, building experience**. Instead of clicking through GUIs, players:
- Build a physical structure they can be proud of
- Place items on pedestals in the world
- Watch a ritual animation play out
- Feel the weight of high-tier enchanting through rare ingredient gathering

The altar becomes a centerpiece of a player's base — like a beacon but for enchanting. It transforms enchanting from a forgettable UI interaction into a memorable gameplay moment every time.
