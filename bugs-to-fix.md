# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 89. A hand cast's cost-sacrifice stop leaves its convoke creatures tapped, and paid resolution casts still pay first

**Status:** open · **Found:** 2026-12-13, fixing entry 87 (hand casts choose graveyard targets before paying): reading
`SpellCastingService.askCastCostSacrificesFirst` and `castExileReplay`

**Failing tests:**
- None yet. Add a convoke spell with a sacrifice cost (or conspire) cast from hand: the convoke creatures are untapped while the
  sacrifice choice is open, and stay untapped if the cast is cancelled. Add a Word of Command hand cast with a sacrifice cost: it
  isn't stopped and replayed.

**What the rules require.** CR 601.2c and 601.2h: targets and choices are made before any cost is paid. Suspected, not
reproduced: the hand path's `askCastCostSacrificesFirst` runs after the convoke/conspire creatures are tapped and its stop
doesn't untap them; it treats Word of Command hand casts (made during a resolution) as replayable; if paying a cost adds new
candidates after the early graveyard-target check found none (a sacrificed creature card), the after-payment branch can still
offer them; a payment-derived X that differs from the announced X is used for the spell only when the choice carried X itself.
Paid resolution casts (Chandra, Torch of Defiance, miracle, madness, Word of Command) still pay before their graveyard targets:
`castExileReplay` hardcodes `resolutionCast=false`, so parking them needs a replay that resumes the parked resolution.

## 90. A paid graveyard cast pays its alternative cost before its card targets and has no mana-ability window at payment

**Status:** open · **Found:** 2026-12-13, fixing entry 88 (a paid graveyard cast's mana after its card targets): reading
`PermanentChoiceSpellHandlerService.completeGraveyardCast` and `ExileFreeCastQueueSupport.payCostsAfterTargets`

**Failing tests:**
- None yet. Add a graveyard cast for an alternative cost with graveyard-card targets: the alternative cost is paid after the
  targets. Add to `HelmutZemoMastermindTest`: Memory's Journey with an untapped Island and an empty pool can tap it for mana
  after its card targets.

**What the rules require.** CR 601.2c, 601.2g and 601.2h: targets are chosen, then mana abilities may be activated, then the
total cost is paid. `alternativeCostPaymentSupport.pay` in `completeGraveyardCast` still runs before the card targets. A paid
graveyard cast pays only from its pool, now after its card targets, with no mana-ability window then (its only window is the
earlier "may cast" prompt). An additional cost that fails after the mana is paid keeps that mana spent instead of rewinding the
cast. Read from the code.
