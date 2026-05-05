# ArcaneCodex — Open Questions

Questions that need human decisions before full implementation. Marked with priority.

> **Status:** All questions answered 2026-03-17. PLAN.md updated accordingly.

---

## High Priority (blocks implementation)

### Q1: Minecraft Version Confirmation ✅
**Answer:** 1.21.11 is live. Target Paper 1.21.11.

### Q2: Gold Lustrous Trait — "+1 Enchantment Slot" ✅
**Answer:** Option C — the smithing table allows applying one extra enchantment to gold items beyond what it normally permits for that item type.

### Q3: Resource Pack Distribution ✅
**Answer:** No required resource pack for v1.0. Use vanilla textures only. Custom textures deferred to a future update.

### Q4: Copper Gear — Custom Item or Vanilla-Backed? ✅
**Answer:** Deferred alongside resource pack. Copper gear transmutation is still implemented but no custom texture for now.

---

## Medium Priority (affects design but has reasonable defaults)

### Q5: Experimentation Failure — Partial or Total Loss? ✅
**Answer:** Dust only on failure. No critical failure mechanic.

### Q6: Smithing Table Enchantment Selection — Shift-Click Cycling ✅
**Answer:** Chest GUI when essence + item are placed. More discoverable.

### Q7: Study Table — Barrel or Lectern? ✅
**Answer:** Lectern. Thematically fitting. Plugin intercepts the interaction event and opens a custom GUI instead of default lectern behavior.

### Q8: Codex GUI — Book View or Chest Inventory? ✅
**Answer:** Written book with pages. Read-only, paginated, immersive.

---

## Low Priority (polish decisions)

### Q9: Enchantment Template Appearance ✅
**Answer:** School-specific textures planned, but deferred with resource pack. For now: universal vanilla base item (iron nugget) with colored lore text matching school color.

### Q10: Copper Oxidation Rate ✅
**Answer:** 4 real hours per oxidation stage (cosmetic only).

### Q11: Admin Command Scope ✅
**Answer:** Standard set only: `give`, `reset`, `learn`, `inspect`, `reload`.

### Q12: Multiplayer Economy Balance ✅
**Answer:** No limits by default, configurable by admins. Plus: new **"Sacrifices Made"** mechanic — high-tier rituals can optionally cost the player half their max hearts + damage for half current HP (recovers after ~5 min). Doubles success chance as reward. See Part 7 in PLAN.md.

### Q13: Integration with Other Plugins ✅
**Answer:** Expose API in v1.0. `ArcaneCodexAPI` interface + custom events (`EnchantmentLearnedEvent`, `TemplateStudiedEvent`, `ExperimentationEvent`, `MaterialTransmutedEvent`, `CodexResetEvent`). See Part 8 in PLAN.md.
