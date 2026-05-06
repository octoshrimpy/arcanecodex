# ArcaneCodex Wiki

ArcaneCodex replaces random enchanting with a knowledge-based progression loop, adds deterministic enchant application, material transmutation, Waystone travel, teleport items, and several ritual tools.

## Table Of Contents

- [Quick Start](#quick-start)
- [Core Concepts](#core-concepts)
- [Commands](#commands)
- [Permissions](#permissions)
- [Enchanter's Codex](#enchanters-codex)
- [Knowledge Altar](#knowledge-altar)
- [Enchantment Templates](#enchantment-templates)
- [Essence Dust](#essence-dust)
- [Applying Enchantments](#applying-enchantments)
- [Protection Budget](#protection-budget)
- [Crafting Enchanted Books](#crafting-enchanted-books)
- [Enchantment Chisel](#enchantment-chisel)
- [Material Transmutation](#material-transmutation)
- [Waystones](#waystones)
- [Teleport Items](#teleport-items)
- [Wayfinder Pages](#wayfinder-pages)
- [Wayfinder Tome](#wayfinder-tome)
- [Signals And Feedback](#signals-and-feedback)
- [Admin Tools](#admin-tools)
- [Item Reference](#item-reference)
- [Known Limitations](#known-limitations)

## Quick Start

1. Craft or obtain an Enchanter's Codex.
2. Find Enchantment Templates through loot or admin commands.
3. Place the Codex on a Lectern to make a Knowledge Altar.
4. Study templates at the Knowledge Altar to permanently learn enchantments.
5. Gather Essence Dust and tier materials.
6. Use the Smithing Table flow to apply known enchantments to gear.
7. Place Waystones and craft travel items for teleportation.

## Core Concepts

ArcaneCodex has three main loops:

- Knowledge: discover enchantments, study templates, and track what each player knows.
- Crafting: use Essence Dust, catalysts, tier gems, and ritual tools to apply or move magic.
- Travel: discover Waystones, bind pages, store routes in tomes, and teleport through channeling.

Most temporary player feedback appears above the hotbar in the action bar. Chat is kept mainly for commands, help pages, and admin output.

## Commands

Player commands:

- `/codex`: open your Enchanter's Codex.
- `/codex help [page|title]`: open the paginated in-game tutorial. Page titles are tab-completable, such as `waystones`.
- `/codex anchors`: open the anchor reference for ritual grammar.
- `/codex tome <page>`: used by clickable Wayfinder Tome book text to teleport from a stored page.
- `/codex tome unstitch <page>`: used by clickable Wayfinder Tome book text to remove a depleted waxed page.

Admin commands:

- `/codex reload`: reload plugin configuration.
- `/codex kit`: give yourself a broad testing kit.
- `/codex give <player> * [amount]`: give all give-command items. Overflow drops at the player's feet.
- `/codex give <player> item <id|*> [amount]`: give one custom item or all custom items.
- `/codex give <player> essence <type|*> [amount]`: give one essence type or all essence types.
- `/codex give <player> template <enchantment|*> <level|*> [amount]`: give one template or templates in bulk.
- `/codex learn <player> <enchantment|*> <level|*>`: force-learn knowledge.
- `/codex unlearn <player> <enchantment|*>`: remove knowledge.
- `/codex reset <player>`: clear a player's Codex knowledge.
- `/codex inspect <player>`: inspect known enchantments.

## Permissions

- `arcanecodex.use`: use the Codex, Knowledge Altar, and enchanting flow.
- `arcanecodex.transmute`: use material transmutation.
- `arcanecodex.chisel`: use the Enchantment Chisel.
- `arcanecodex.teleport`: use teleport items and Waystones.
- `arcanecodex.teleport.waystone`: use Waystone travel.
- `arcanecodex.admin`: parent permission for admin commands.
- `arcanecodex.admin.reload`: reload config.
- `arcanecodex.admin.give`: give plugin items, essence, and templates.
- `arcanecodex.admin.learn`: learn and unlearn commands.
- `arcanecodex.admin.resetcodex`: reset player knowledge.
- `arcanecodex.admin.inspectcodex`: inspect player knowledge.
- `arcanecodex.bypass.studycost`: study without normal study costs.

## Enchanter's Codex

The Enchanter's Codex is the player's knowledge book.

Use it to view:

- Known enchantments and levels.
- Unknown enchantments as rune-like symbols.
- Applicable item categories.
- Hints for where knowledge comes from.
- Conflicts. If a conflict is not discovered yet, it is shown with the same rune style as other unknown enchantments.

Right-click the Codex in hand to open it. Place it on a Lectern to create a Knowledge Altar.

## Knowledge Altar

A Knowledge Altar is a Lectern holding an Enchanter's Codex.

Right-click the Lectern to open the altar UI. The altar supports several modes:

- Study: consume Enchantment Templates to learn enchantments.
- Experiment: combine Essence Dust types, fuel, and a Spell Page to discover derived enchantments.
- Item Study: consume an enchanted item or enchanted book to learn from it.
- Craft Book: craft an enchanted book for a known enchantment using Essence Dust and optional tier catalyst rules.

Study and experimentation can cost XP levels and temporary max hearts unless bypassed by permission. Lost hearts recover over time.

## Enchantment Templates

Enchantment Templates are learnable spell records. Studying a template at the Knowledge Altar can permanently add that enchantment to the player's Codex.

Templates include:

- A target enchantment.
- A level.
- Lore describing how to use it.
- ArcaneCodex metadata so plugin systems can identify it.

Duplicate templates and some enchanted items can be converted into Essence Dust through plugin workflows.

## Essence Dust

Essence Dust is the main enchanting material. Each type maps to an enchantment school.

Current essence types:

- `combat`: Combat Essence.
- `defense`: Defense Essence.
- `mining`: Mining Essence.
- `arcane`: Arcane Essence.
- `aquatic`: Aquatic Essence.
- `nether`: Nether Essence.
- `ender`: Ender Essence.
- `ranged`: Ranged Essence.
- `movement`: Movement Essence.

Arcane Essence is consumable and triggers a random magical effect. Its result appears in the action bar.

## Applying Enchantments

Use the Smithing Table flow to apply known enchantments.

General flow:

1. Choose a target item.
2. Choose a known enchantment applicable to the item.
3. Provide the required Essence Dust.
4. Provide the required tier material or special catalyst.
5. Confirm the application.

The plugin checks knowledge, applicable item type, existing enchantment level, conflicts, protection budget, essence cost, and catalyst requirements before applying.

## Protection Budget

Protection-style enchantments use a shared budget instead of freely stacking. This prevents stacking several full-strength protection variants on the same item.

The Codex and Smithing Table flows account for this budget when presenting or applying enchantments.

## Crafting Enchanted Books

Known enchantments can be crafted into enchanted books through the Knowledge Altar's book crafting mode.

The flow uses:

- Known Codex knowledge.
- Essence Dust.
- Tier gems or configured catalyst requirements.
- Ritual sacrifice costs unless bypassed.

If the player's inventory is full, the output drops at the player's location.

## Enchantment Chisel

The Enchantment Chisel removes one selected enchantment from an enchanted off-hand item.

To use it:

1. Place a writable book on a Lectern.
2. Hold the Enchantment Chisel in your main hand.
3. Hold an enchanted item in your off-hand.
4. Right-click the Lectern.
5. Choose the enchantment to extract in the Chisel UI.

Outcomes:

- Success: removes the enchantment and produces an enchanted book.
- Partial success: removes the enchantment and produces a lower-level enchanted book.
- Failure: removes the enchantment and salvages Essence Dust.

The writable book on the Lectern is consumed when extraction is attempted, so the Chisel does not create books from nothing. The Chisel has durability and loses durability equal to the removed enchantment's level.

## Material Transmutation

Material transmutation uses Upgrade Templates and Downgrade Templates in the Smithing Table flow.

It can change gear material while preserving relevant item data such as:

- Enchantments.
- Durability ratio.
- Display name.
- Lore, excluding template bookkeeping.
- Compatible custom metadata.

Tier gems gate stronger enchantment levels. Nether-Star Tier Gems come from Nether Stars and are used for high-end requirements such as Mending II.

## Waystones

Waystones are fixed travel anchors.

Use them like this:

1. Craft or obtain a Waystone.
2. Optionally rename it in an Anvil before placing it.
3. Place the Waystone.
4. Right-click it to discover it.
5. Right-click a discovered Waystone to open the Waystone travel menu.

The currently clicked Waystone is labeled in the menu and cannot be selected as a destination, because the player is already there.

Only the owner or an admin can break a placed Waystone.

## Teleport Items

Teleporting usually channels before moving the player. Moving or taking damage cancels channeling.

Items:

- Recall Crystal: returns to the player's last discovered Waystone after channeling.
- Warpstone: opens a horizontal Waystone destination menu.
- Unstable Rift Pearl: teleports to a random safe nearby location and then goes on cooldown.
- Soul Link: records one death location for death travel systems.
- Death's Reach: travels to the linked death location and consumes the link.
- Ender Link: item exists, but is not functional yet.

Teleport sounds play at both departure and arrival. Arrival also creates a small particle burst.

## Wayfinder Pages

Wayfinder Pages bind to specific Waystones.

Use them like this:

1. Hold a Wayfinder Page.
2. Sneak-right-click a Waystone to bind the page.
3. Bound pages gain an enchanted glint and show bound coordinates in lore.
4. Right-click a bound page to channel to that destination.

Plain Wayfinder Pages are one-use and burn after teleporting.

To create a Waxed Wayfinder Page, craft a bound Wayfinder Page with Honeycomb. Waxed pages have 3 charges. When depleted inside a Tome, they remain as a 0-charge page and show an Unstitch Page action.

## Wayfinder Tome

The Wayfinder Tome stores bound Wayfinder Pages and Catalyst.

To add pages:

1. Place the Wayfinder Tome on a Lectern.
2. Hold a bound Wayfinder Page and String, with one of them in the off-hand.
3. Right-click the Lectern.
4. The page is stitched into the Tome and the String is consumed.

To add Catalyst:

1. Place the Wayfinder Tome on a Lectern.
2. Hold Catalyst.
3. Right-click the Lectern.
4. The held Catalyst stack is stored in the Tome.

To travel:

1. Hold the Tome and right-click to open it.
2. The index page shows stored Catalyst and page count.
3. Each route page shows destination, charge state, and whether enough Catalyst is stored.
4. Click Burn Page Teleport or Waxed Page Teleport.

Tome rules:

- A Tome can store up to 8 pages.
- Each Tome teleport consumes 1 Catalyst.
- Plain pages are removed after use.
- Waxed pages consume charges. At 0 charges, they stay in the Tome and can be unstiched.
- Unstitching returns a depleted Waxed Wayfinder Page to the player.

## Signals And Feedback

ArcaneCodex uses several feedback channels:

- Action bar: most temporary success, failure, and progress messages.
- Channeling bar: a loading bar above the hotbar during teleports.
- Particles: swirl during channeling and burst at arrival.
- Sounds: teleport sounds at departure and arrival, plus ritual and crafting sounds where appropriate.
- Chat: help, commands, and admin records.

## Admin Tools

Useful testing flow:

1. Run `/codex kit` to receive a broad test kit.
2. Run `/codex give <player> *` to give all give-command items.
3. Run `/codex learn <player> * *` to teach all enchantments at max level.
4. Run `/codex inspect <player>` to verify known enchantments.
5. Run `/codex unlearn <player> *` or `/codex reset <player>` to clear knowledge.

Give command examples:

- `/codex give Steve item waystone 8`
- `/codex give Steve item *`
- `/codex give Steve essence arcane 32`
- `/codex give Steve essence * 16`
- `/codex give Steve template sharpness * 1`
- `/codex give Steve template * * 1`

## Item Reference

Core knowledge and enchanting:

- Enchanter's Codex: player knowledge book and Knowledge Altar core.
- Enchantment Template: learnable enchantment record.
- Essence Dust: enchanting material by school.
- Spell Page: instruction ingredient for experimentation.
- Enchantment Chisel: extracts enchantments using a Lectern and writable book.
- Upgrade Template: upgrades gear material.
- Downgrade Template: downgrades gear material.
- Nether-Star Tier Gem: high-tier catalyst.

Crafting and teleport materials:

- Amethyst Dust: memory ingredient.
- Fermented Pearl: movement reagent.
- Catalyst: universal magic fuel.
- Soul Catalyst: death-linked fuel.

Travel:

- Waystone: fixed travel anchor.
- Recall Crystal: return to last discovered Waystone.
- Warpstone: choose a discovered Waystone.
- Wayfinder Page: bindable one-use route page.
- Waxed Wayfinder Page: bindable route page with 3 charges.
- Wayfinder Tome: stores pages and Catalyst.
- Soul Link: deathpoint link item.
- Death's Reach: deathpoint travel item.
- Unstable Rift Pearl: random safe teleport item.
- Ender Link: placeholder item, not functional yet.

Every plugin item includes an `Arcane Codex` lore footer so it can be searched in the crafting book.

## Known Limitations

- Ender Link currently reports that it is not functional yet.
- Travel depends on safe destination checks. If a destination is unsafe or unavailable, teleporting is blocked.
- Tome page storage is limited to 8 pages.
- Waxed pages only become unstitchable after reaching 0 charges inside a Tome.
