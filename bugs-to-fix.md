# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 101. A bestowed spell's tax is judged from its creature card, and face-down casts report no paid tax

**Status:** open · **Found:** 2026-12-13, fixing entry 100 (free casts paying targeting taxes): reading
`SpellCastingService.payBestowCastingCost` and the face-down cast payment

**Failing tests:**
- None yet. Add to a bestow card test (e.g. `BoonSatyrTest` or another bestow card): cast bestowed under Thalia, Guardian of
  Thraben it costs {1} more, and an opponent's Tax Taker makes a Treasure; cast as a creature it costs no more. Add a face-down
  (morph) cast under Grand Arbiter Augustin IV or another tax that applies to it: Tax Taker makes a Treasure.

**What the rules require.** CR 702.103b: as a spell cast bestowed is put on the stack it becomes an Aura enchantment spell, so
"noncreature spells cost {1} more" taxes it. `payBestowCastingCost` works out the tax from the creature card, and the bestowed
cast reports no tax to Tax Taker. Face-down casts (CR 708) report no paid tax either. Also, when a free cast's tax becomes
unpayable after its targets, the log reads "<card> can't be cast: its cost can't be paid." rather than that the player doesn't
pay it. Read from the code, not reproduced.
