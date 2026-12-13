# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 102. An abandoned free hand cast whose tax can't be paid logs two lines

**Status:** open · **Found:** 2026-12-13, fixing entry 101 (bestowed and face-down taxes): reading
`PayFreeCastCostIncreaseHandler.abandonUnpayable` and `CastCardWithoutPayingManaCostIfAbleEffectHandler.logUnpaidCostIncrease`

**Failing tests:**
- None yet. Add to a free hand cast test (e.g. `KariZevsExpertiseTest` with Shock at Icefall Regent and no mana): exactly one
  log line says the spell isn't cast.

**What the rules require.** Nothing in the rules; the log should say once that the spell isn't cast. `abandonUnpayable` logs
"<card> can't be cast: its cost can't be paid." and then calls `resume(..., false)`, and some origins log their own decline;
for a `HandCast` origin `logUnpaidCostIncrease` adds "can't be cast: its cost increase isn't paid…". Read from the code, not
reproduced.
