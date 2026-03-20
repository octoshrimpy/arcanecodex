# ArcaneCodex

**Unified Enchanting & Material Overhaul for Paper 1.21+**

ArcaneCodex replaces Minecraft's RNG enchanting with a knowledge-based system. Players discover enchantment templates through exploration, study them to learn permanently, then apply them deterministically at the smithing table. No more gambling at the enchanting table.

On top of this, a material transmutation system lets players upgrade and downgrade gear freely while preserving all enchantments. You enchant your gear once and evolve it as you progress.

## Features

### Knowledge-Based Enchanting
- **Enchanter's Codex** — craftable personal encyclopedia tracking all known enchantments
- **Enchantment Templates** — physical items found in structure loot chests, consumed to learn enchantments permanently
- **Study Table** — new workstation for studying templates, experimenting with essences, and studying enchanted items
- **Deterministic Application** — apply any known enchantment at the smithing table using Essence Dust + a catalyst

### Material Transmutation
- **Upgrade/downgrade** any tool, weapon, or armor between material tiers
- **Preserves everything** — enchantments, durability %, custom names, lore, trim patterns
- **Material traits** — each tier has a unique passive bonus (Gold: +1 enchantment slot, Diamond: +10% XP, etc.)
- **Copper gear** — new equipment tier between stone and iron with the Conductive trait

### Reworked Vanilla Blocks
- **Enchanting Table** — capped at Tier I-II, early-game quick option
- **Grindstone** — returns Essence Dust instead of XP when stripping enchantments
- **Anvil** — flat costs, no "Too Expensive", no prior work penalty
- **Enchantment Chisel** — new tool for targeted single-enchantment removal

### Enchantment Rebalancing
- **Bane of Arthropods** → "Bane" with Silk Touch on arthropod blocks + bonus Looting
- **Protection variants** — no longer mutually exclusive, uses a 5-point budget system
- **Mending** — tiered (I at half rate, II at current rate), gated behind bosses and exploration
- **Thorns** — no longer damages wearer's armor, flat damage values
- **Knockback** — directional based on player movement

## Requirements

- **Java 21**
- **Paper 1.21.4+** (or compatible fork)

## Building

```bash
./gradlew build
```

The compiled jar will be in `build/libs/`.

## Installation

1. Drop the jar into your server's `plugins/` folder
2. Start/restart the server
3. Edit `plugins/ArcaneCodex/config.yml` to customize
4. Optionally edit `loot_tables.yml` and `derivations.yml`
5. `/codex reload` to apply changes

## Commands

| Command | Permission | Description |
|---------|-----------|-------------|
| `/codex` | `arcanecodex.use` | Open your Codex |
| `/codex help` | `arcanecodex.use` | Show command help |
| `/codex reload` | `arcanecodex.admin.reload` | Reload configuration |
| `/codex give <player> template <enchant> <level>` | `arcanecodex.admin.give` | Give template items |
| `/codex give <player> essence <type> [amount]` | `arcanecodex.admin.give` | Give essence dust |
| `/codex learn <player> <enchantment> <level>` | `arcanecodex.admin.resetcodex` | Force-learn enchantment |
| `/codex reset <player>` | `arcanecodex.admin.resetcodex` | Reset player's Codex |
| `/codex inspect <player>` | `arcanecodex.admin.inspectcodex` | View player's knowledge |

## Permissions

| Permission | Default | Description |
|-----------|---------|-------------|
| `arcanecodex.use` | true | Use Codex, Study Table, and enchanting |
| `arcanecodex.transmute` | true | Use material transmutation |
| `arcanecodex.chisel` | true | Use the Enchantment Chisel |
| `arcanecodex.admin` | op | All admin commands |
| `arcanecodex.bypass.studycost` | false | Study without consuming templates |

## Configuration

All values are configurable in `config.yml`. Key settings:

- **Starting knowledge** — which enchantments players know from the start
- **Experimentation chance** — base success rate for Study Table experiments
- **Catalyst tiers** — which materials unlock which enchantment levels
- **Anvil costs** — flat rates for repair, rename, book application
- **Material traits** — enable/disable, customize per-tier effects
- **Mob drops** — toggle and configure essence drop rates

See `config.yml` comments for full documentation.

## Project Structure

```
src/main/java/com/arcanecodex/
  ArcaneCodex.java            # Plugin main class
  commands/                    # /codex command handler
  config/                      # ConfigManager, LootConfig, RecipeConfig
  codex/                       # PlayerCodex, CodexManager, CodexGUI
  enchanting/                  # EnchantmentRegistry, EssenceDust, TemplateItem
  transmutation/               # MaterialLadder, TransmuteHandler, MaterialTrait, CopperGear
  gui/                         # GUIManager, StudyTableGUI, ChiselGUI
  listeners/                   # All event listeners (8 files)

src/main/resources/
  plugin.yml                   # Plugin metadata
  config.yml                   # Main configuration
  loot_tables.yml              # Structure template pools
  derivations.yml              # Experimentation paths
  pack/                        # Resource pack assets
```

## Status

This plugin is in **active development**. Core systems are scaffolded with documented architecture. Implementation priorities are tracked in `QUESTIONS.md`.

## License

TBD
