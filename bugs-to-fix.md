# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 88. A paid graveyard cast pays its mana before its card targets, and a paused graveyard cast's record can go stale

**Status:** open · **Found:** 2026-12-13, fixing entry 86 (the paused graveyard cast's finishing path): reading
`PermanentChoiceSpellHandlerService.completeGraveyardCast` and `GameData.pausedGraveyardCasts`

**Failing tests:**
- None yet. Add to `HelmutZemoMastermindTest`: Memory's Journey cast for its mana cost keeps the mana in the pool while its card
  targets are chosen.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid. A paid graveyard cast (Helmut Zemo,
Mastermind casting Memory's Journey) pays its mana in `completeGraveyardCast` before the card-target choice; the candidates and
the outcome don't change, only the pool is already spent during the choice. Also: a paused additional-cost choice abandoned
without reaching the stack leaves its `pausedGraveyardCasts` record (it matters only if the same card id later reaches
`putPausedCastOnStack` from a graveyard), and a declined deferred tax on a queued copy (QueueCast origin) leaves the copy in
exile, as the targeted branch already does (a copy of a card outside the stack and the battlefield ceases to exist, CR 707.10a). Read from the code.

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
